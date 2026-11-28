package uk.co.zac_h.spacex.feature.assets.vehicles

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.PaddingValues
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
import uk.co.zac_h.spacex.core.ui.Vehicle
import uk.co.zac_h.spacex.core.model.ApiResult

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VehiclesList(
    modifier: Modifier = Modifier,
    vehicles: ApiResult<List<VehicleItem>>,
    state: LazyListState,
    selectedId: String?,
    retry: () -> Unit,
    navigate: (VehicleItem) -> Unit,
    filter: @Composable () -> Unit = {}
) {
    NetworkContent(
        modifier = modifier,
        result = vehicles,
        retry = { retry() }
    ) { list ->
        LazyColumn(
            modifier = modifier,
            state = state,
            // Room to scroll the last card clear of the filter button.
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            items(
                items = list,
                key = { it.id }
            ) { vehicle ->
                Vehicle(
                    modifier = Modifier
                        .animateItem(fadeInSpec = null, fadeOutSpec = null)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    image = vehicle.imageUrl,
                    title = vehicle.title,
                    isSelected = selectedId == vehicle.id.toString(),
                    navigate = {
                        navigate(vehicle)
                    }
                ) {
                    vehicle.description?.let {
                        // A short summary: tapping the card opens the full description and specs.
                        Text(
                            text = it,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 24.dp),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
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
    navigate: (VehicleItem) -> Unit
) {
    NetworkVerticalListContent(
        modifier = modifier,
        result = vehicles,
        state = state
    ) {
        items(
            count = vehicles.itemCount,
            key = vehicles.itemKey { it.id }
        ) { index ->
            val vehicle = vehicles[index]

            vehicle?.let {
                Vehicle(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    image = vehicle.imageUrl,
                    title = vehicle.title,
                    isSelected = selectedId == vehicle.id.toString(),
                    navigate = {
                        navigate(vehicle)
                    }
                ) {
                    vehicle.description?.let {
                        // A short summary: tapping the card opens the full description and specs.
                        Text(
                            text = it,
                            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 24.dp),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
