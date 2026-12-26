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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.fueltracker.AppContainer
import kz.fueltracker.data.local.Car
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.local.ServiceType
import kz.fueltracker.data.repository.CarOverview
import kz.fueltracker.data.repository.CarRepository
import kz.fueltracker.data.repository.MaintenanceItem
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
    val errors: Set<InputError> = emptySet(),
)

class DashboardViewModel(
    private val repository: CarRepository,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    /** Room-дағы кез келген өзгеріс осы ағын арқылы экранға өзі жетеді. */
    val state: StateFlow<DashboardUiState> = combine(repository.cars, repository.current) { cars, overview ->
        DashboardUiState(
            loading = false,
            cars = cars,
            overview = overview,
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

    fun editCar() {
        val overview = state.value.overview
        _form.value = CarForm(
            id = overview.car.id,
            name = overview.car.name,
            fuelType = overview.car.fuelType,
            odometer = if (overview.odometerKm > 0) overview.odometerKm.toString() else "",
        )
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

    fun saveForm() {
        val form = _form.value ?: return
        // Бос қалдырса 0 деп аламыз: кейін бірінші құюдан белгілі болады
        val odometer = if (form.odometer.isBlank()) 0 else InputValidator.parseOdometer(form.odometer)
        if (odometer == null) {
            _form.update { it?.copy(errors = setOf(InputError.ODOMETER)) }
            return
        }
        _form.value = null
        viewModelScope.launch {
            repository.saveCar(Car(form.id, form.name.trim(), form.fuelType, odometer))
            scheduler.checkNow()
        }
    }

    fun selectCar(id: Long) {
        viewModelScope.launch { repository.selectCar(id) }
    }

    fun deleteCar(id: Long) {
        _form.value = null
        viewModelScope.launch { repository.deleteCar(id) }
    }

    fun addDemoCar(name: String) {
        viewModelScope.launch {
            repository.addDemoCar(name)
            scheduler.checkNow()
        }
    }

    fun checkReminders() = scheduler.checkNow()

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { DashboardViewModel(container.carRepository, container.scheduler) }
        }
    }
}
