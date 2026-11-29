package uk.co.zac_h.spacex.feature.assets.vehicles.rockets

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
import uk.co.zac_h.spacex.core.common.UiState
import uk.co.zac_h.spacex.core.common.asUiState
import uk.co.zac_h.spacex.core.common.filter.FilterOrder
import uk.co.zac_h.spacex.core.common.filter.RocketFamilyFilter
import uk.co.zac_h.spacex.core.common.filter.RocketTypeFilter
import uk.co.zac_h.spacex.core.common.filter.toFilter
import uk.co.zac_h.spacex.core.common.map
import uk.co.zac_h.spacex.core.common.uiStateOf
import uk.co.zac_h.spacex.core.common.utils.filterAll
import uk.co.zac_h.spacex.core.common.utils.sortedBy
import uk.co.zac_h.spacex.core.data.VehicleRepository
import uk.co.zac_h.spacex.core.model.Order
import uk.co.zac_h.spacex.core.model.RocketFamily
import uk.co.zac_h.spacex.core.model.RocketType
import javax.inject.Inject

@HiltViewModel
class RocketViewModel @Inject constructor(
    private val repository: VehicleRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(RocketsFilterState())
    val filter: StateFlow<RocketsFilterState> = _filter

    private val refresh = MutableStateFlow<UiState<Unit>>(UiState.Loading)

    private val _rockets: Flow<UiState<List<RocketItem>>> =
        repository.rockets
            .map { rockets -> rockets?.map(::RocketItem) }
            .asUiState(refresh)
    val rockets: Flow<UiState<List<RocketItem>>> = combine(_rockets, _filter) { result, filter ->
        result.map { rocketList ->
            rocketList.filterAll(
                if (filter.family.isFiltered) { rocket ->
                    rocket.family == filter.family.value
                } else null,
                if (filter.type.isFiltered) { rocket ->
                    rocket.type in filter.type.value
                } else null
            ).sortedBy(filter.order.value) { rocket -> rocket.maidenFlightMillis }
        }
    }

    init {
        getRockets()
    }

    /** Fetches the agency if the stored one is out of date (it holds the rockets). */
    fun getRockets() {
        uiStateOf { repository.refreshAgency() }
            .onEach { refresh.value = it }
            .launchIn(viewModelScope)
    }

    fun filterByRocketFamily(family: RocketFamily) {
        _filter.update {
            it.copy(
                family = if (it.family.value == family) {
                    RocketFamily.NONE.toFilter()
                } else {
                    family.toFilter()
                },
                type = if (family != RocketFamily.FALCON) RocketTypeFilter() else it.type
            )
        }
    }

    fun filterByRocketType(type: RocketType) {
        _filter.update {
            val list = it.type.value.toMutableList()
            if (type in list) list.remove(type) else list.add(type)

            it.copy(type = list.toFilter())
        }
    }

    fun updateOrder(order: Order) {
        _filter.update {
            it.copy(order = order.toFilter())
        }
    }

    fun clearFilter() {
        _filter.value = RocketsFilterState()
    }
}

data class RocketsFilterState(
    val family: RocketFamilyFilter = RocketFamilyFilter(),
    val type: RocketTypeFilter = RocketTypeFilter(),
    val order: FilterOrder = FilterOrder()
)
