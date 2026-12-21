package uk.co.zac_h.spacex.feature.launch

import androidx.activity.compose.BackHandler
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import uk.co.zac_h.spacex.core.common.rememberTrackedLazyListState
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.ui.component.SpaceXTabLayout
import uk.co.zac_h.spacex.core.ui.component.SpaceXTabRowDefaults
import uk.co.zac_h.spacex.core.ui.component.Tab
import uk.co.zac_h.spacex.core.ui.R as CoreUiR

/**
 * The upcoming and past launch lists.
 *
 * @param detailPaneVisible true when launch details show beside the list, so the next launch's
 * card leaves out the launch site and description.
 * @param selectedLaunchId the launch open in the detail pane, highlighted in the list.
 * @param onLaunchClick opens a launch's details.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LaunchesScreen(
    detailPaneVisible: Boolean,
    selectedLaunchId: String?,
    onLaunchClick: (launchId: String) -> Unit,
    viewModel: LaunchesViewModel = hiltViewModel(),
) {
    val upcoming by viewModel.upcomingLaunches.collectAsStateWithLifecycle(ApiResult.Pending)
    val nextLaunchUpdate by viewModel.nextLaunchUpdate
        .collectAsStateWithLifecycle(NextLaunchUpdate())
    val previous = viewModel.previousLaunches.collectAsLazyPagingItems()
    val searchActive by viewModel.searchActive.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults = viewModel.searchResults.collectAsLazyPagingItems()
    val searchCoverage by viewModel.searchCoverage.collectAsStateWithLifecycle(null)

    val upcomingLazyListState = rememberTrackedLazyListState(viewModel.upcomingPosition) {
        viewModel.upcomingPosition = it
    }
    val previousLazyListState = rememberTrackedLazyListState(viewModel.previousPosition) {
        viewModel.previousPosition = it
    }

    // Tells the system the app is ready to use once the upcoming launches are showing, which is
    // what "time to full display" measures in the startup benchmark and in Play's vitals.
    ReportDrawnWhen { upcoming is ApiResult.Success }

    val scrollBehavior = SpaceXTabRowDefaults.pinnedScrollBehavior()

    // Keep the next launch current only while this screen is on screen.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.keepNextLaunchFresh()
        }
    }

    // Back leaves search before it leaves the screen.
    BackHandler(enabled = searchActive) { viewModel.closeSearch() }

    val launchListPagerState = rememberPagerState(
        initialPage = viewModel.selectedPage,
        pageCount = { 2 },
    )

    // Keep the tab in the ViewModel, so it carries over when the list moves between the
    // single-pane and two-pane layouts.
    LaunchedEffect(launchListPagerState) {
        snapshotFlow { launchListPagerState.currentPage }.collect { viewModel.selectedPage = it }
    }

    LaunchListScreen(
        pagerState = launchListPagerState,
        detailPaneVisible = detailPaneVisible,
        upcoming = upcoming,
        previous = previous,
        upcomingLazyListState = upcomingLazyListState,
        previousLazyListState = previousLazyListState,
        selectedLaunchId = selectedLaunchId,
        retry = { viewModel.getUpcoming(force = true) },
        onLaunchClick = { onLaunchClick(it.id) },
        scrollBehavior = scrollBehavior,
        nextLaunchUpdate = nextLaunchUpdate,
        onRefreshNextLaunch = { viewModel.refreshNextLaunch() },
        search = LaunchSearchState(
            active = searchActive,
            query = searchQuery,
            results = searchResults,
            coverage = searchCoverage,
            onOpen = viewModel::openSearch,
            onClose = viewModel::closeSearch,
            onQueryChange = viewModel::onSearchQueryChange,
        ),
        modifier = Modifier.fillMaxSize(),
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LaunchListScreen(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    detailPaneVisible: Boolean,
    upcoming: ApiResult<List<LaunchItem>>,
    previous: LazyPagingItems<LaunchItem>,
    upcomingLazyListState: LazyListState,
    previousLazyListState: LazyListState,
    selectedLaunchId: String?,
    retry: () -> Unit,
    onLaunchClick: (LaunchItem) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    nextLaunchUpdate: NextLaunchUpdate = NextLaunchUpdate(),
    onRefreshNextLaunch: () -> Unit = {},
    search: LaunchSearchState? = null,
) {
    val tabs = listOf(
        Tab(
            label = stringResource(R.string.launches_tab_upcoming),
            icon = CoreUiR.drawable.ic_baseline_schedule_24,
        ),
        Tab(
            label = stringResource(R.string.launches_tab_past),
            icon = CoreUiR.drawable.ic_history_black_24dp,
        ),
    )

    Scaffold(
        topBar = {
            if (search?.active == true) {
                LaunchSearchBar(
                    query = search.query,
                    onQueryChange = search.onQueryChange,
                    onClose = search.onClose,
                )
            } else {
                SpaceXTabLayout(
                    pagerState = pagerState,
                    tabs = tabs,
                    scrollBehavior = scrollBehavior,
                    trailing = search?.let {
                        {
                            IconButton(onClick = it.onOpen) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = stringResource(
                                        R.string.launches_search_description,
                                    ),
                                )
                            }
                        }
                    },
                )
            }
        },
        contentWindowInsets = WindowInsets.ime,
        modifier = modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { padding ->
        // Results take the place of the pager. Its page and both lists' positions are held by the
        // caller, so they are as they were when search closes.
        if (search?.active == true) {
            LaunchSearchResults(
                query = search.query,
                results = search.results,
                coverage = search.coverage,
                selectedLaunchId = selectedLaunchId,
                onItemClick = onLaunchClick,
                modifier = Modifier.padding(padding),
            )
            return@Scaffold
        }
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            verticalAlignment = Alignment.Top,
            key = { tabs[it].label },
            modifier = Modifier
                .padding(padding)
                .fillMaxHeight(),
        ) { page ->
            when (page) {
                0 -> UpcomingLaunchesScreen(
                    upcoming = upcoming,
                    detailPaneVisible = detailPaneVisible,
                    listState = upcomingLazyListState,
                    selectedLaunchId = selectedLaunchId,
                    retry = retry,
                    onItemClick = onLaunchClick,
                    nextLaunchUpdate = nextLaunchUpdate,
                    onRefreshNextLaunch = onRefreshNextLaunch,
                )

                1 -> PreviousLaunchesScreen(
                    previous = previous,
                    listState = previousLazyListState,
                    selectedLaunchId = selectedLaunchId,
                    onItemClick = onLaunchClick,
                )
            }
        }
    }
}

/** What the launch list needs to show search: its state and what the search field does. */
class LaunchSearchState(
    val active: Boolean,
    val query: String,
    val results: LazyPagingItems<LaunchItem>,
    val coverage: String?,
    val onOpen: () -> Unit,
    val onClose: () -> Unit,
    val onQueryChange: (String) -> Unit,
)
