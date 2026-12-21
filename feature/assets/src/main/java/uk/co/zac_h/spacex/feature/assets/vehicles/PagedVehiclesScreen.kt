package uk.co.zac_h.spacex.feature.assets.vehicles

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow

/** A list of vehicles loaded a page at a time, such as one of [PagedVehiclesViewModel]'s lists. */
@Composable
fun <T : VehicleItem> PagedVehiclesScreen(
    vehicles: Flow<PagingData<T>>,
    selectedId: String?,
    state: LazyListState,
    onItemClick: (VehicleItem) -> Unit,
) {
    VehiclePaginatedList(
        vehicles = vehicles.collectAsLazyPagingItems(),
        state = state,
        selectedId = selectedId,
        navigate = onItemClick,
    )
}
