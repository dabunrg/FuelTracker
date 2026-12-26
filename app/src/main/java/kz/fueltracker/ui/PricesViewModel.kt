package kz.fueltracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.fueltracker.AppContainer
import kz.fueltracker.data.local.FuelPrice
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.repository.CarRepository
import kz.fueltracker.data.repository.PriceRepository
import kz.fueltracker.data.repository.RefreshResult

data class PricesUiState(
    val prices: List<FuelPrice> = emptyList(),
    /** Графигі көрсетіліп тұрған жанармай. Әдепкіде - таңдалған көліктікі. */
    val selected: FuelType = FuelType.AI_95,
    val history: List<ChartPoint> = emptyList(),
    /** Таңдалған көліктің құюларындағы 1 литр бағасы. */
    val paid: List<ChartPoint> = emptyList(),
    val refreshing: Boolean = false,
    val error: RefreshResult? = null,
)

class PricesViewModel(
    private val repository: PriceRepository,
    carRepository: CarRepository,
) : ViewModel() {
    private val refreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<RefreshResult?>(null)

    private val picked = MutableStateFlow<FuelType?>(null)
    private val status = combine(refreshing, error, picked) { isRefreshing, lastError, fuel ->
        Triple(isRefreshing, lastError, fuel)
    }

    /** Баға Room-нан, жүктелу мен қате желіден келеді; бәрі бір күйге біріктіріледі. */
    val state: StateFlow<PricesUiState> = combine(
        repository.prices,
        repository.history,
        carRepository.current,
        status,
    ) { prices, history, overview, (isRefreshing, lastError, fuel) ->
        val selected = fuel ?: overview.car.fuelType
        PricesUiState(
            prices = prices.sortedBy { it.fuelType },
            selected = selected,
            history = history.filter { it.fuelType == selected }.map { ChartPoint(it.epochDay, it.price) },
            paid = overview.fuel.map { ChartPoint(it.epochDay, it.pricePerLiter) }.sortedBy { it.day },
            refreshing = isRefreshing,
            error = lastError,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PricesUiState(refreshing = true))

    fun pick(fuel: FuelType) {
        picked.value = fuel
    }

    init {
        viewModelScope.launch { if (repository.isStale()) refresh() }
    }

    fun refresh() {
        if (!refreshing.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                error.value = null
                error.value = repository.refresh().takeIf { it != RefreshResult.SUCCESS }
            } finally {
                refreshing.value = false
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { PricesViewModel(container.priceRepository, container.carRepository) }
        }
    }
}
