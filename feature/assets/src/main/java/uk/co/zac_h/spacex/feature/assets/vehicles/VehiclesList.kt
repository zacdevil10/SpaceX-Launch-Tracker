package uk.co.zac_h.spacex.feature.assets.vehicles

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import uk.co.zac_h.spacex.core.common.NetworkContent
import uk.co.zac_h.spacex.core.common.NetworkVerticalListContent
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.ui.Vehicle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VehiclesList(
    modifier: Modifier = Modifier,
    vehicles: ApiResult<List<VehicleItem>>,
    state: LazyListState,
    selectedId: String?,
    retry: () -> Unit,
    navigate: (VehicleItem) -> Unit,
    filter: @Composable () -> Unit = {},
) {
    NetworkContent(
        result = vehicles,
        retry = { retry() },
        modifier = modifier,
    ) { list ->
        LazyColumn(
            state = state,
            modifier = modifier,
        ) {
            items(
                items = list,
                key = { it.id },
            ) { vehicle ->
                VehicleCard(
                    vehicle = vehicle,
                    isSelected = selectedId == vehicle.id.toString(),
                    navigate = navigate,
                    modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null),
                )
            }
        }
        filter()
    }
}

@Composable
fun <T : VehicleItem> VehiclePaginatedList(
    modifier: Modifier = Modifier,
    vehicles: LazyPagingItems<T>,
    state: LazyListState,
    selectedId: String?,
    navigate: (VehicleItem) -> Unit,
) {
    NetworkVerticalListContent(
        result = vehicles,
        state = state,
        modifier = modifier,
    ) {
        items(
            count = vehicles.itemCount,
            key = vehicles.itemKey { it.id },
        ) { index ->
            val vehicle = vehicles[index]

            vehicle?.let {
                VehicleCard(
                    vehicle = vehicle,
                    isSelected = selectedId == vehicle.id.toString(),
                    navigate = navigate,
                )
            }
        }
    }
}

@Composable
private fun VehicleCard(
    modifier: Modifier = Modifier,
    vehicle: VehicleItem,
    isSelected: Boolean,
    navigate: (VehicleItem) -> Unit,
) {
    Vehicle(
        image = vehicle.imageUrl,
        title = vehicle.title,
        isSelected = isSelected,
        navigate = {
            navigate(vehicle)
        },
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        vehicle.description?.let {
            // A short summary: tapping the card opens the full description and specs.
            Text(
                text = it,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 24.dp),
            )
        }
    }
}
