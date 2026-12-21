package uk.co.zac_h.spacex.feature.launch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import kotlinx.coroutines.flow.MutableStateFlow
import uk.co.zac_h.spacex.core.common.NetworkVerticalListContent
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.LaunchContainer
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.launch.preview.LaunchesPreviewParameterProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviousLaunchesScreen(
    modifier: Modifier = Modifier,
    previous: LazyPagingItems<LaunchItem>,
    listState: LazyListState,
    selectedLaunchId: String?,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onItemClick: (LaunchItem) -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
    ) {
        NetworkVerticalListContent(
            result = previous,
            state = listState,
            modifier = Modifier.testTag(LaunchTestTags.PREVIOUS_LIST),
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
            items(
                count = previous.itemCount,
                key = previous.itemKey { it.id },
            ) { index ->
                val launch = previous[index]

                launch?.let {
                    LaunchContainer(
                        patch = launch.missionPatch,
                        missionName = launch.missionName,
                        date = launch.launchDate,
                        vehicle = launch.rocket,
                        reused = launch.rocket == "Falcon 9" &&
                            launch.firstStage?.firstOrNull()?.reused ?: false,
                        landingPad = launch.firstStage?.firstOrNull()?.landingLocation?.let {
                            if (launch.rocket != "Falcon 9" && it == "N/A") null else it
                        },
                        isSelected = selectedLaunchId == launch.id,
                        modifier = Modifier.testTag(LaunchTestTags.LAUNCH_ITEM),
                    ) {
                        onItemClick(launch)
                    }
                }
            }
        }
    }
}

@DevicePreviews
@Composable
fun PreviousLaunchesScreenPreview(
    @PreviewParameter(LaunchesPreviewParameterProvider::class) launchList: List<LaunchItem>,
) {
    SpaceXTheme {
        PreviousLaunchesScreen(
            previous = MutableStateFlow(PagingData.from(launchList)).collectAsLazyPagingItems(),
            listState = rememberLazyListState(),
            selectedLaunchId = null,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .fillMaxSize(),
        ) {}
    }
}

@DevicePreviews
@Composable
fun PreviousLaunchesPendingScreenPreview(
    @PreviewParameter(LaunchesPreviewParameterProvider::class) launchList: List<LaunchItem>,
) {
    SpaceXTheme {
        PreviousLaunchesScreen(
            previous = MutableStateFlow<PagingData<LaunchItem>>(
                PagingData.empty(
                    sourceLoadStates = LoadStates(
                        refresh = LoadState.Loading,
                        prepend = LoadState.Loading,
                        append = LoadState.Loading,
                    ),
                ),
            ).collectAsLazyPagingItems(),
            listState = rememberLazyListState(),
            selectedLaunchId = null,
            modifier = Modifier
                .fillMaxSize(),
        ) {}
    }
}

@DevicePreviews
@Composable
fun PreviousLaunchesErrorScreenPreview(
    @PreviewParameter(LaunchesPreviewParameterProvider::class) launchList: List<LaunchItem>,
) {
    SpaceXTheme {
        PreviousLaunchesScreen(
            previous = MutableStateFlow<PagingData<LaunchItem>>(
                PagingData.empty(
                    sourceLoadStates = LoadStates(
                        refresh = LoadState.Error(Exception("Preview")),
                        prepend = LoadState.Loading,
                        append = LoadState.Loading,
                    ),
                ),
            ).collectAsLazyPagingItems(),
            listState = rememberLazyListState(),
            selectedLaunchId = null,
            modifier = Modifier
                .fillMaxSize(),
        ) {}
    }
}
