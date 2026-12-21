package uk.co.zac_h.spacex.feature.launch.container

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.paging.compose.LazyPagingItems
import uk.co.zac_h.spacex.core.model.Article
import uk.co.zac_h.spacex.core.ui.component.PagerItem
import uk.co.zac_h.spacex.core.ui.component.SpaceXAppBar
import uk.co.zac_h.spacex.core.ui.component.SpaceXTabLayout
import uk.co.zac_h.spacex.core.ui.component.toTabs
import uk.co.zac_h.spacex.feature.launch.LaunchItem
import uk.co.zac_h.spacex.feature.launch.R
import uk.co.zac_h.spacex.feature.launch.container.cores.LaunchCoresScreen
import uk.co.zac_h.spacex.feature.launch.container.crew.LaunchCrewScreen
import uk.co.zac_h.spacex.feature.launch.container.details.LaunchDetailsScreen
import uk.co.zac_h.spacex.feature.launch.container.news.LaunchNewsScreen
import uk.co.zac_h.spacex.feature.launch.container.timeline.LaunchTimelineScreen
import uk.co.zac_h.spacex.feature.launch.shareLaunch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LaunchContainerScreen(
    modifier: Modifier = Modifier,
    launch: LaunchItem,
    articles: LazyPagingItems<Article>,
    isFullscreen: Boolean = true,
    navigateUp: () -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    var expanded by rememberSaveable { mutableIntStateOf(-1) }

    val screens = listOfNotNull(
        PagerItem(stringResource(R.string.launch_tab_details)) {
            LaunchDetailsScreen(launch = launch, isFullscreen = isFullscreen)
        },
        PagerItem(stringResource(R.string.launch_tab_first_stage)) {
            LaunchCoresScreen(cores = launch.cores)
        },
        if (!launch.crew.isNullOrEmpty()) {
            PagerItem(stringResource(R.string.launch_tab_crew)) {
                LaunchCrewScreen(
                    crew = launch.crew,
                    expandedPosition = expanded,
                    setExpandedPosition = { expanded = it },
                )
            }
        } else {
            null
        },
        if (launch.timeline.isNotEmpty()) {
            PagerItem(stringResource(R.string.launch_tab_timeline)) {
                LaunchTimelineScreen(timeline = launch.timeline)
            }
        } else {
            null
        },
        PagerItem(stringResource(R.string.launch_tab_news)) {
            LaunchNewsScreen(articles = articles)
        },
    )

    val pagerState = rememberPagerState(pageCount = { screens.size })

    val context = LocalContext.current
    // Null when there is nothing to share, which hides the button.
    val shareButton: (@Composable () -> Unit)? = launch.shareText?.let { text ->
        {
            IconButton(onClick = { shareLaunch(context, launch.missionName, text) }) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = stringResource(R.string.launches_share_description),
                )
            }
        }
    }

    Scaffold(
        topBar = {
            Column {
                if (isFullscreen) {
                    SpaceXAppBar(
                        label = launch.missionName,
                        navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
                        navigationIconAction = { navigateUp() },
                        scrollBehavior = scrollBehavior,
                        actions = { shareButton?.invoke() },
                    )
                }
                SpaceXTabLayout(
                    pagerState = pagerState,
                    tabs = screens.toTabs(),
                    scrollBehavior = scrollBehavior,
                    // Beside the list there is no app bar, so the share button joins the tabs.
                    trailing = shareButton.takeUnless { isFullscreen },
                )
            }
        },
        contentWindowInsets = WindowInsets.ime,
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            verticalAlignment = Alignment.Top,
            key = { screens[it].label },
            modifier = Modifier
                .padding(padding)
                .fillMaxHeight(),
        ) { page ->
            screens[page].screen(page)
        }
    }
}
