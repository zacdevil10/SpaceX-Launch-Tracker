package uk.co.zac_h.spacex.feature.assets.vehicles.dragon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import uk.co.zac_h.spacex.core.common.filter.FilterOrder
import uk.co.zac_h.spacex.core.common.filter.toFilter
import uk.co.zac_h.spacex.core.model.Order
import uk.co.zac_h.spacex.core.common.utils.sortedBy
import uk.co.zac_h.spacex.core.common.UiState
import uk.co.zac_h.spacex.core.common.asUiState
import uk.co.zac_h.spacex.core.common.map
import uk.co.zac_h.spacex.core.common.uiStateOf
import uk.co.zac_h.spacex.core.data.VehicleRepository
import javax.inject.Inject

@HiltViewModel
class DragonViewModel @Inject constructor(
    private val repository: VehicleRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(DragonFilterState())
    val filter: StateFlow<DragonFilterState> = _filter

    private val refresh = MutableStateFlow<UiState<Unit>>(UiState.Loading)

    private val _dragons: Flow<UiState<List<SecondStageItem>>> = repository.spacecraftConfigurations
        .map { configurations -> configurations?.map(::SecondStageItem) }
        .asUiState(refresh)
    val dragons: Flow<UiState<List<SecondStageItem>>> =
        combine(_dragons, _filter) { result, filter ->
            result.map { dragonList ->
                dragonList.sortedBy(filter.order.value) { item -> item.maidenFlightMillis }
            }
        }

    init {
        getDragons()
    }

    /** Fetches the agency if the stored one is out of date (it holds the Dragon spacecraft). */
    fun getDragons() {
        uiStateOf { repository.refreshAgency() }
            .onEach { refresh.value = it }
            .launchIn(viewModelScope)
    }

    fun updateOrder(order: Order) {
        _filter.update {
            it.copy(order = order.toFilter())
        }
    }

    fun resetFilter() {
        _filter.value = DragonFilterState()
    }
}

data class DragonFilterState(
    val order: FilterOrder = FilterOrder()
)
