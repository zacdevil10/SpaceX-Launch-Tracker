package uk.co.zac_h.spacex.feature.assets.vehicles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import uk.co.zac_h.spacex.core.common.UiState
import uk.co.zac_h.spacex.core.common.asUiState
import uk.co.zac_h.spacex.core.common.map
import uk.co.zac_h.spacex.core.common.uiStateOf
import uk.co.zac_h.spacex.core.data.VehicleRepository

/**
 * The shared half of the lists that come from the stored SpaceX agency (rockets and spacecraft
 * designs): the filter state, the agency refresh and its result. A subclass supplies the stored
 * list and how its filter of type [F] applies to it.
 */
abstract class AgencyVehiclesViewModel<F>(
    private val repository: VehicleRepository,
    private val defaultFilter: F,
) : ViewModel() {

    private val _filter = MutableStateFlow(defaultFilter)
    val filter: StateFlow<F> = _filter

    private val refreshResult = MutableStateFlow<UiState<Unit>>(UiState.Loading)

    /** The stored vehicles with the current filter applied. */
    abstract val vehicles: Flow<UiState<List<VehicleItem>>>

    init {
        refresh()
    }

    /** Fetches the agency if the stored one is out of date. */
    fun refresh() {
        uiStateOf { repository.refreshAgency() }
            .onEach { refreshResult.value = it }
            .launchIn(viewModelScope)
    }

    fun resetFilter() {
        _filter.value = defaultFilter
    }

    protected fun updateFilter(transform: (F) -> F) {
        _filter.update(transform)
    }

    /**
     * Turns a stored list, null until the agency has been fetched once, into a view state that
     * follows the refresh, with [applyFilter] run again whenever the list or the filter changes.
     */
    protected fun <T : VehicleItem> Flow<List<T>?>.filtered(
        applyFilter: (vehicles: List<T>, filter: F) -> List<T>,
    ): Flow<UiState<List<VehicleItem>>> =
        combine(asUiState(refreshResult), _filter) { result, filter ->
            result.map { vehicles -> applyFilter(vehicles, filter) }
        }
}
