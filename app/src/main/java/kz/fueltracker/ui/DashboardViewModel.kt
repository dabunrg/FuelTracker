package kz.fueltracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.fueltracker.AppContainer
import kz.fueltracker.data.local.Car
import kz.fueltracker.data.local.CarSpec
import kz.fueltracker.data.local.CarSpecDao
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.local.ServiceType
import kz.fueltracker.data.repository.CarOverview
import kz.fueltracker.data.repository.CarRepository
import kz.fueltracker.data.repository.MaintenanceItem
import kz.fueltracker.domain.CarModel
import kz.fueltracker.domain.ConsumptionCalculator
import kz.fueltracker.domain.ConsumptionStats
import kz.fueltracker.domain.DueState
import kz.fueltracker.domain.InputError
import kz.fueltracker.domain.InputValidator
import kz.fueltracker.domain.MonthExpense
import kz.fueltracker.domain.MonthlyExpenses
import kz.fueltracker.work.WorkScheduler

data class DashboardUiState(
    val loading: Boolean = true,
    val cars: List<Car> = emptyList(),
    val overview: CarOverview = CarOverview(),
    val spec: CarSpec? = null,
    val stats: ConsumptionStats = ConsumptionStats(),
    val months: List<MonthExpense> = emptyList(),
    /** Мерзімі ең жақын екі жұмыс. */
    val nextWorks: List<MaintenanceItem> = emptyList(),
) {
    val hasCar get() = overview.car.name.isNotBlank()
    val hasFuel get() = overview.fuel.isNotEmpty()
    val hasOil get() = overview.service.any { it.type == ServiceType.OIL }
    val showStart get() = !hasCar || !hasFuel || !hasOil
}

data class CarForm(
    val id: Long = 0,
    val name: String = "",
    val fuelType: FuelType = FuelType.AI_95,
    val odometer: String = "",
    val engine: String = "",
    val oil: String = "",
    /** Тек жаңа көлікке: ойдан алынған құюлар мен сервисті қосу. */
    val withExample: Boolean = false,
    val errors: Set<InputError> = emptySet(),
)

class DashboardViewModel(
    private val repository: CarRepository,
    private val specDao: CarSpecDao,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    /** Room-дағы кез келген өзгеріс осы ағын арқылы экранға өзі жетеді. */
    val state: StateFlow<DashboardUiState> = combine(
        repository.cars,
        repository.current,
        specDao.observeAll(),
    ) { cars, overview, specs ->
        DashboardUiState(
            loading = false,
            cars = cars,
            overview = overview,
            spec = specs.find { it.carId == overview.car.id },
            stats = ConsumptionCalculator.calculate(overview.fuel),
            months = MonthlyExpenses.calculate(overview.fuel, overview.service, YearMonth.now()),
            nextWorks = overview.maintenance
                .filter { it.plan.enabled && it.status.state != DueState.NO_DATA }
                .sortedWith(compareByDescending<MaintenanceItem> { it.status.state }.thenByDescending { it.status.usedFraction })
                .take(2),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    private val _form = MutableStateFlow<CarForm?>(null)
    val form: StateFlow<CarForm?> = _form.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = repository.cars.first()
            if (existing.isEmpty()) {
                repository.addDemoFleet().forEach { (id, preset) ->
                    specDao.upsert(CarSpec(id, preset.engineLiters, preset.oilLiters))
                }
                scheduler.checkNow()
            } else {
                val seen = mutableSetOf<String>()
                existing.forEach { car ->
                    val key = car.name.trim()
                    if (key.isNotEmpty() && !seen.add(key)) {
                        repository.deleteCar(car.id)
                        specDao.delete(car.id)
                    }
                }
            }
        }
    }

    fun editCar() {
        val overview = state.value.overview
        _form.value = CarForm(
            id = overview.car.id,
            name = overview.car.name,
            fuelType = overview.car.fuelType,
            odometer = if (overview.odometerKm > 0) overview.odometerKm.toString() else "",
            engine = state.value.spec?.engineLiters?.takeIf { it > 0 }?.toString().orEmpty(),
            oil = state.value.spec?.oilLiters?.toString().orEmpty(),
        )
    }

    private val _catalogOpen = MutableStateFlow(false)
    val catalogOpen: StateFlow<Boolean> = _catalogOpen.asStateFlow()

    fun openCatalog() {
        _catalogOpen.value = true
    }

    fun closeCatalog() {
        _catalogOpen.value = false
    }

    /** Форма ашық болса, соны толтырады; жабық болса, жаңа көлік формасын мысалмен бірге ашады. */
    fun pickModel(model: CarModel) {
        val form = _form.value ?: CarForm(withExample = true)
        _form.value = form.copy(
            name = model.name,
            fuelType = model.fuelType,
            engine = model.engineLiters.toString(),
            oil = model.oilLiters?.toString().orEmpty(),
            errors = emptySet(),
        )
        _catalogOpen.value = false
    }

    fun addCar() {
        _form.value = CarForm()
    }

    fun updateForm(form: CarForm) {
        _form.value = form.copy(errors = emptySet())
    }

    fun closeForm() {
        _form.value = null
    }

    /** [exampleName] мысал көліктің атын белгілейді, оны нақты көлікпен шатастырмау үшін. */
    fun saveForm(exampleName: (String) -> String) {
        val form = _form.value ?: return
        // Бос қалдырса 0 деп аламыз: кейін бірінші құюдан белгілі болады
        val odometer = if (form.odometer.isBlank()) 0 else InputValidator.parseOdometer(form.odometer)
        val engine = if (form.engine.isBlank()) 0.0 else InputValidator.parseDecimal(form.engine)?.takeIf { it in 0.5..8.0 }
        val oil = InputValidator.parseDecimal(form.oil)?.takeIf { it in 1.0..15.0 }
        val oilWrong = form.oil.isNotBlank() && oil == null
        if (odometer == null || engine == null || oilWrong) {
            val errors = buildSet {
                if (odometer == null) add(InputError.ODOMETER)
                if (engine == null) add(InputError.ENGINE)
                if (oilWrong) add(InputError.OIL)
            }
            _form.update { it?.copy(errors = errors) }
            return
        }
        _form.value = null
        viewModelScope.launch {
            val id = if (form.id == 0L && form.withExample) {
                repository.addDemoCar(exampleName(form.name.trim()), form.fuelType, if (engine > 0) engine else 1.6)
            } else {
                repository.saveCar(Car(form.id, form.name.trim(), form.fuelType, odometer))
            }
            specDao.upsert(CarSpec(id, engine, oil))
            scheduler.checkNow()
        }
    }

    fun selectCar(id: Long) {
        viewModelScope.launch { repository.selectCar(id) }
    }

    fun deleteCar(id: Long) {
        _form.value = null
        viewModelScope.launch {
            repository.deleteCar(id)
            specDao.delete(id)
        }
    }

    fun checkReminders() = scheduler.checkNow()

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { DashboardViewModel(container.carRepository, container.carSpecDao, container.scheduler) }
        }
    }
}
