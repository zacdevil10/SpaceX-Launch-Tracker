package uk.co.zac_h.spacex.feature.assets.vehicles.dragon

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import uk.co.zac_h.spacex.feature.assets.vehicles.FilterableVehiclesScreen
import uk.co.zac_h.spacex.feature.assets.vehicles.OrderFilterRow
import uk.co.zac_h.spacex.feature.assets.vehicles.VehicleItem

@Composable
fun DragonScreen(
    viewModel: DragonViewModel = hiltViewModel(),
    selectedId: String?,
    state: LazyListState,
    onItemClick: (VehicleItem) -> Unit,
) {
    FilterableVehiclesScreen(
        viewModel = viewModel,
        selectedId = selectedId,
        state = state,
        onItemClick = onItemClick,
    ) { filter ->
        OrderFilterRow(order = filter.order.value, setOrder = viewModel::updateOrder)
    }
}
