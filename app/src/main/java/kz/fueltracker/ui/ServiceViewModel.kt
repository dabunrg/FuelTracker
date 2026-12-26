package kz.fueltracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.fueltracker.AppContainer
import kz.fueltracker.data.local.CarSpecDao
import kz.fueltracker.data.local.MaintenancePlan
import kz.fueltracker.data.local.ServiceRecord
import kz.fueltracker.data.local.ServiceType
import kz.fueltracker.data.repository.CarOverview
import kz.fueltracker.data.repository.CarRepository
import kz.fueltracker.domain.InputError
import kz.fueltracker.domain.InputValidator
import kz.fueltracker.domain.OilAmount
import kz.fueltracker.domain.OilChangeCost
import kz.fueltracker.domain.OilVolume
import kz.fueltracker.work.WorkScheduler

data class ServiceUiState(
    val loading: Boolean = true,
    val overview: CarOverview = CarOverview(),
    val engineLiters: Double = 0.0,
    /** null - мотор көлемі енгізілмеген. */
    val oil: OilAmount? = null,
)

/** Май ауыстыру құнының есебі. */
data class OilCostForm(
    val liters: String = "",
    val pricePerLiter: String = "",
    val filter: String = "",
    val work: String = "",
) {
    /** Литр мен 1 литр бағасы жазылғанша null. */
    val total: Double?
        get() {
            val litersValue = InputValidator.parseDecimal(liters)?.takeIf { it > 0 && it <= 15 } ?: return null
            val price = InputValidator.parseDecimal(pricePerLiter)?.takeIf { it > 0 } ?: return null
            val filterValue = if (filter.isBlank()) 0.0 else InputValidator.parseDecimal(filter) ?: return null
            val workValue = if (work.isBlank()) 0.0 else InputValidator.parseDecimal(work) ?: return null
            if (filterValue < 0 || workValue < 0) return null
            return OilChangeCost.total(litersValue, price, filterValue, workValue)
        }
}

data class ServiceForm(
    val id: Long = 0,
    val carId: Long = 0,
    val type: ServiceType = ServiceType.OIL,
    val epochDay: Long,
    val odometer: String = "",
    val cost: String = "",
    val note: String = "",
    val errors: Set<InputError> = emptySet(),
)

/** Жоспар терезесі: түрлер тізімі және солардың біреуінің аралығы. */
data class PlanForm(
    val carId: Long,
    val type: ServiceType,
    val enabled: Boolean,
    val km: String,
    val months: String,
    val errors: Set<InputError> = emptySet(),
)

class ServiceViewModel(
    private val repository: CarRepository,
    specDao: CarSpecDao,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    val state: StateFlow<ServiceUiState> = combine(repository.current, specDao.observeAll()) { overview, specs ->
        val spec = specs.find { it.carId == overview.car.id }
        ServiceUiState(
            loading = false,
            overview = overview,
            engineLiters = spec?.engineLiters ?: 0.0,
            oil = spec?.let { OilVolume.resolve(it.engineLiters, it.oilLiters) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ServiceUiState())

    private val _form = MutableStateFlow<ServiceForm?>(null)
    val form: StateFlow<ServiceForm?> = _form.asStateFlow()

    private val _planForm = MutableStateFlow<PlanForm?>(null)
    val planForm: StateFlow<PlanForm?> = _planForm.asStateFlow()

    private val _oilCost = MutableStateFlow<OilCostForm?>(null)
    val oilCost: StateFlow<OilCostForm?> = _oilCost.asStateFlow()

    fun openOilCost() {
        // Сатып алуға ең көбі керек, ал моторға азынан бастап құяды
        _oilCost.value = OilCostForm(liters = state.value.oil?.maxLiters?.toString().orEmpty())
    }

    fun updateOilCost(form: OilCostForm) {
        _oilCost.value = form
    }

    fun closeOilCost() {
        _oilCost.value = null
    }

    /** Есептелген соманы май ауыстыру жазбасына көшіреді. Пайдаланушы оны тексеріп барып сақтайды. */
    fun oilCostToRecord() {
        val total = _oilCost.value?.total ?: return
        _oilCost.value = null
        addWork(ServiceType.OIL)
        _form.update { it?.copy(cost = "%.0f".format(Locale.US, total)) }
    }

    /** «Жасалды» басылғанда түрі, күні және одометр дайын тұрады. */
    fun addWork(type: ServiceType) {
        val overview = state.value.overview
        _form.value = ServiceForm(
            carId = overview.car.id,
            type = type,
            epochDay = LocalDate.now().toEpochDay(),
            odometer = if (overview.odometerKm > 0) overview.odometerKm.toString() else "",
        )
    }

    fun editWork(record: ServiceRecord) {
        _form.value = ServiceForm(
            id = record.id,
            carId = record.carId,
            type = record.type,
            epochDay = record.epochDay,
            odometer = record.odometerKm.toString(),
            cost = if (record.cost > 0) "%.0f".format(Locale.US, record.cost) else "",
            note = record.note,
        )
    }

    fun updateForm(form: ServiceForm) {
        _form.value = form.copy(errors = emptySet())
    }

    fun closeForm() {
        _form.value = null
    }

    fun save() {
        val form = _form.value ?: return
        val odometer = InputValidator.parseOdometer(form.odometer)
        val cost = if (form.cost.isBlank()) 0.0 else InputValidator.parseDecimal(form.cost)?.takeIf { it >= 0 }
        val futureDate = form.epochDay > LocalDate.now().toEpochDay()
        if (odometer == null || cost == null || futureDate) {
            val errors = buildSet {
                if (odometer == null) add(InputError.ODOMETER)
                if (cost == null) add(InputError.COST)
                if (futureDate) add(InputError.FUTURE_DATE)
            }
            _form.update { it?.copy(errors = errors) }
            return
        }
        _form.value = null
        viewModelScope.launch {
            repository.saveService(
                ServiceRecord(form.id, form.carId, form.type, form.epochDay, odometer, cost, form.note.trim()),
            )
            scheduler.checkNow()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.deleteService(id)
            scheduler.checkNow()
        }
    }

    fun openPlan(type: ServiceType = ServiceType.OIL) {
        val item = state.value.overview.maintenance.find { it.plan.type == type } ?: return
        _planForm.value = PlanForm(
            carId = item.plan.carId,
            type = type,
            enabled = item.plan.enabled,
            km = item.plan.intervalKm.toString(),
            months = item.plan.intervalMonths.toString(),
        )
    }

    fun updatePlan(form: PlanForm) {
        _planForm.value = form.copy(errors = emptySet())
    }

    fun closePlan() {
        _planForm.value = null
    }

    fun savePlan() {
        val form = _planForm.value ?: return
        val km = form.km.ifBlank { "0" }.trim().toIntOrNull()?.takeIf { it in 0..200_000 }
        val months = form.months.ifBlank { "0" }.trim().toIntOrNull()?.takeIf { it in 0..120 }
        if (km == null || months == null || km + months == 0) {
            _planForm.update { it?.copy(errors = setOf(InputError.INTERVAL)) }
            return
        }
        _planForm.value = null
        viewModelScope.launch {
            repository.savePlan(MaintenancePlan(form.carId, form.type, form.enabled, km, months))
            scheduler.checkNow()
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { ServiceViewModel(container.carRepository, container.carSpecDao, container.scheduler) }
        }
    }
}
