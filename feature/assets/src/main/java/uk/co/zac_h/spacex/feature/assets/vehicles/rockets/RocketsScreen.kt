package uk.co.zac_h.spacex.feature.assets.vehicles.rockets

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import uk.co.zac_h.spacex.core.model.Order
import uk.co.zac_h.spacex.core.model.RocketFamily
import uk.co.zac_h.spacex.core.model.RocketType
import uk.co.zac_h.spacex.core.ui.FilterRow
import uk.co.zac_h.spacex.feature.assets.vehicles.FilterableVehiclesScreen
import uk.co.zac_h.spacex.feature.assets.vehicles.OrderFilterRow
import uk.co.zac_h.spacex.feature.assets.vehicles.VehicleItem

@Composable
fun RocketsScreen(
    viewModel: RocketViewModel = hiltViewModel(),
    selectedId: String?,
    state: LazyListState,
    onItemClick: (VehicleItem) -> Unit
) {
    FilterableVehiclesScreen(
        viewModel = viewModel,
        selectedId = selectedId,
        state = state,
        onItemClick = onItemClick
    ) { filter ->
        RocketsFilterRows(
            filter = filter,
            setFamily = viewModel::filterByRocketFamily,
            setRocketType = viewModel::filterByRocketType,
            setOrder = viewModel::updateOrder
        )
    }
}

@Composable
fun RocketsFilterRows(
    filter: RocketsFilterState,
    setFamily: (RocketFamily) -> Unit,
    setRocketType: (RocketType) -> Unit,
    setOrder: (Order) -> Unit
) {
    FilterRow(label = "Family:") {
        FilterChip(
            selected = filter.family.value == RocketFamily.FALCON,
            onClick = { setFamily(RocketFamily.FALCON) },
            label = { Text(text = "Falcon") }
        )
        FilterChip(
            selected = filter.family.value == RocketFamily.STARSHIP,
            onClick = { setFamily(RocketFamily.STARSHIP) },
            label = { Text(text = "Starship") }
        )
    }
    FilterRow(label = "Type:") {
        FilterChip(
            selected = RocketType.FALCON_ONE in filter.type.value,
            enabled = filter.family.value == RocketFamily.FALCON,
            onClick = { setRocketType(RocketType.FALCON_ONE) },
            label = { Text(text = "Falcon 1") }
        )
        FilterChip(
            selected = RocketType.FALCON_NINE in filter.type.value,
            enabled = filter.family.value == RocketFamily.FALCON,
            onClick = { setRocketType(RocketType.FALCON_NINE) },
            label = { Text(text = "Falcon 9") }
        )
        FilterChip(
            selected = RocketType.FALCON_HEAVY in filter.type.value,
            enabled = filter.family.value == RocketFamily.FALCON,
            onClick = { setRocketType(RocketType.FALCON_HEAVY) },
            label = { Text(text = "Falcon Heavy") }
        )
    }
    OrderFilterRow(order = filter.order.value, setOrder = setOrder)
}
