package uk.co.zac_h.spacex.feature.assets.vehicles.rockets

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import uk.co.zac_h.spacex.core.model.Order
import uk.co.zac_h.spacex.core.model.RocketFamily
import uk.co.zac_h.spacex.core.model.RocketType
import uk.co.zac_h.spacex.core.ui.FilterRow
import uk.co.zac_h.spacex.feature.assets.R
import uk.co.zac_h.spacex.feature.assets.vehicles.FilterableVehiclesScreen
import uk.co.zac_h.spacex.feature.assets.vehicles.OrderFilterRow
import uk.co.zac_h.spacex.feature.assets.vehicles.VehicleItem

@Composable
fun RocketsScreen(
    viewModel: RocketViewModel = hiltViewModel(),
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
        RocketsFilterRows(
            filter = filter,
            setFamily = viewModel::filterByRocketFamily,
            setRocketType = viewModel::filterByRocketType,
            setOrder = viewModel::updateOrder,
        )
    }
}

@Composable
fun RocketsFilterRows(
    filter: RocketsFilterState,
    setFamily: (RocketFamily) -> Unit,
    setRocketType: (RocketType) -> Unit,
    setOrder: (Order) -> Unit,
) {
    FilterRow(label = stringResource(R.string.rocket_filter_family_label)) {
        FilterChip(
            selected = filter.family.value == RocketFamily.FALCON,
            onClick = { setFamily(RocketFamily.FALCON) },
            label = { Text(text = stringResource(R.string.rocket_filter_falcon_chip_label)) },
        )
        FilterChip(
            selected = filter.family.value == RocketFamily.STARSHIP,
            onClick = { setFamily(RocketFamily.STARSHIP) },
            label = { Text(text = stringResource(R.string.rocket_filter_starship_chip_label)) },
        )
    }
    FilterRow(label = stringResource(R.string.rocket_filter_type_label)) {
        FilterChip(
            selected = RocketType.FALCON_ONE in filter.type.value,
            enabled = filter.family.value == RocketFamily.FALCON,
            onClick = { setRocketType(RocketType.FALCON_ONE) },
            label = { Text(text = stringResource(R.string.rocket_filter_falcon_1_chip_label)) },
        )
        FilterChip(
            selected = RocketType.FALCON_NINE in filter.type.value,
            enabled = filter.family.value == RocketFamily.FALCON,
            onClick = { setRocketType(RocketType.FALCON_NINE) },
            label = { Text(text = stringResource(R.string.rocket_filter_falcon_9_chip_label)) },
        )
        FilterChip(
            selected = RocketType.FALCON_HEAVY in filter.type.value,
            enabled = filter.family.value == RocketFamily.FALCON,
            onClick = { setRocketType(RocketType.FALCON_HEAVY) },
            label = { Text(text = stringResource(R.string.rocket_filter_falcon_heavy_chip_label)) },
        )
    }
    OrderFilterRow(order = filter.order.value, setOrder = setOrder)
}
