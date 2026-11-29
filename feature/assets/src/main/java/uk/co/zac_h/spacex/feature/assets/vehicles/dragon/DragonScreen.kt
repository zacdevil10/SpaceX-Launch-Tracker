package uk.co.zac_h.spacex.feature.assets.vehicles.dragon

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.drop
import uk.co.zac_h.spacex.core.common.isScrollingUp
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.model.Order
import uk.co.zac_h.spacex.core.ui.FilterRow
import uk.co.zac_h.spacex.core.ui.ModalFilterBottomSheet
import uk.co.zac_h.spacex.feature.assets.R
import uk.co.zac_h.spacex.feature.assets.vehicles.VehicleItem
import uk.co.zac_h.spacex.feature.assets.vehicles.VehiclesList
import uk.co.zac_h.spacex.core.ui.R as CoreUiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DragonScreen(
    viewModel: DragonViewModel = hiltViewModel(),
    selectedId: String?,
    state: LazyListState,
    onItemClick: (VehicleItem) -> Unit
) {
    val dragons by viewModel.dragons.collectAsStateWithLifecycle(ApiResult.Pending)
    val filter by viewModel.filter.collectAsStateWithLifecycle(DragonFilterState())

    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    var showBottomSheet by remember { mutableStateOf(false) }

    // Scroll to the top when the filter changes, but not when the list comes back on screen.
    LaunchedEffect(viewModel) {
        viewModel.filter.drop(1).collect { state.animateScrollToItem(index = 0) }
    }

    DragonContent(
        dragons = dragons,
        state = state,
        retry = { viewModel.getDragons() },
        showBottomSheet = showBottomSheet,
        setSheetState = { showBottomSheet = it },
        sheetState = sheetState,
        filter = filter,
        setOrder = viewModel::updateOrder,
        reset = viewModel::resetFilter,
        selectedId = selectedId,
        onItemClick = onItemClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DragonContent(
    modifier: Modifier = Modifier,
    dragons: ApiResult<List<VehicleItem>>,
    state: LazyListState,
    retry: () -> Unit,
    showBottomSheet: Boolean,
    setSheetState: (Boolean) -> Unit,
    sheetState: SheetState,
    filter: DragonFilterState,
    setOrder: (Order) -> Unit,
    reset: () -> Unit,
    selectedId: String?,
    onItemClick: (VehicleItem) -> Unit
) {
    Scaffold(
        floatingActionButton = {
            AnimatedVisibility(
                visible = state.isScrollingUp() && dragons is ApiResult.Success,
                enter = scaleIn(),
                exit = scaleOut(),
            ) {
                FloatingActionButton(
                    content = {
                        Icon(
                            painter = painterResource(id = CoreUiR.drawable.ic_sort_black_24dp),
                            contentDescription = stringResource(R.string.assets_filter_and_sort)
                        )
                    },
                    onClick = {
                        setSheetState(true)
                    }
                )
            }
        },
        contentWindowInsets = WindowInsets.ime
    ) { contentPadding ->
        VehiclesList(
            modifier = modifier
                .padding(contentPadding),
            vehicles = dragons,
            state = state,
            selectedId = selectedId,
            retry = { retry() },
            navigate = {
                onItemClick(it)
            },
            filter = {
                if (showBottomSheet) {
                    DragonFilterModalBottomSheet(
                        setSheetState = setSheetState,
                        sheetState = sheetState,
                        filter = filter,
                        setOrder = setOrder,
                        reset = reset
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DragonFilterModalBottomSheet(
    setSheetState: (Boolean) -> Unit,
    sheetState: SheetState,
    filter: DragonFilterState,
    setOrder: (Order) -> Unit,
    reset: () -> Unit
) {
    ModalFilterBottomSheet(
        setSheetState = setSheetState,
        sheetState = sheetState,
        reset = reset
    ) {
        FilterRow(label = stringResource(R.string.rocket_filter_order_label)) {
            FilterChip(
                selected = filter.order.value == Order.ASCENDING,
                onClick = { setOrder(Order.ASCENDING) },
                label = { Text(text = stringResource(R.string.rocket_filter_ascending_chip_label)) }
            )
            FilterChip(
                selected = filter.order.value == Order.DESCENDING,
                onClick = { setOrder(Order.DESCENDING) },
                label = {
                    Text(text = stringResource(R.string.rocket_filter_descending_chip_label))
                }
            )
        }
    }
}
