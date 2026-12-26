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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.fueltracker.AppContainer
import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.data.repository.CarRepository
import kz.fueltracker.data.repository.PriceRepository
import kz.fueltracker.domain.ConsumptionCalculator
import kz.fueltracker.domain.FuelForm
import kz.fueltracker.domain.InputValidator
import kz.fueltracker.work.WorkScheduler

data class FuelUiState(
    val loading: Boolean = true,
    val carId: Long = 0,
    val odometerKm: Int = 0,
    val entries: List<FuelEntry> = emptyList(),
    /** Құю id-і -> сол құюмен аяқталған аралықтың шығыны. */
    val consumption: Map<Long, Double> = emptyMap(),
    val suggestedPrice: Double? = null,
)

class FuelViewModel(
    private val repository: CarRepository,
    prices: PriceRepository,
    private val scheduler: WorkScheduler,
) : ViewModel() {

    val state: StateFlow<FuelUiState> = combine(
        repository.current,
        prices.prices,
    ) { overview, cachedPrices ->
        val entries = overview.fuel
        FuelUiState(
            loading = false,
            carId = overview.car.id,
            odometerKm = overview.odometerKm,
            entries = entries,
            consumption = ConsumptionCalculator.calculate(entries).segments
                .associate { it.endEntryId to it.litersPer100Km },
            suggestedPrice = cachedPrices.find { it.fuelType == overview.car.fuelType }?.price,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FuelUiState())

    /** Форма ViewModel-де тұр, сондықтан экран бұрылса да енгізілген мәтін жоғалмайды. */
    private val _form = MutableStateFlow<FuelForm?>(null)
    val form: StateFlow<FuelForm?> = _form.asStateFlow()

    fun addNew() {
        val price = state.value.suggestedPrice?.let { "%.1f".format(Locale.US, it) }.orEmpty()
        _form.value = FuelForm(
            carId = state.value.carId,
            epochDay = LocalDate.now().toEpochDay(),
            price = price,
        )
    }

    fun edit(entry: FuelEntry) {
        _form.value = FuelForm(
            id = entry.id,
            carId = entry.carId,
            epochDay = entry.epochDay,
            odometer = entry.odometerKm.toString(),
            liters = entry.liters.toString(),
            price = entry.pricePerLiter.toString(),
            total = "%.0f".format(Locale.US, entry.totalCost),
            fullTank = entry.fullTank,
            station = entry.station,
        )
    }

    fun updateForm(form: FuelForm) {
        _form.value = form.copy(errors = emptySet())
    }

    fun closeForm() {
        _form.value = null
    }

    fun save() {
        val form = _form.value ?: return
        viewModelScope.launch {
            val existing = repository.current.first().fuel
            val errors = InputValidator.validateFuel(form, existing, LocalDate.now().toEpochDay())
            if (errors.isNotEmpty()) {
                _form.update { it?.copy(errors = errors) }
                return@launch
            }
            // Форма бірден жабылады: екі рет басқанда екі жазба пайда болмайды
            if (!_form.compareAndSet(form, null)) return@launch
            repository.saveFuel(InputValidator.toEntry(form))
            scheduler.checkNow()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteFuel(id) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                FuelViewModel(container.carRepository, container.priceRepository, container.scheduler)
            }
        }
    }
}
