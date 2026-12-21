package uk.co.zac_h.spacex.core.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabIndicatorScope
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.ui.ComponentPreviews
import uk.co.zac_h.spacex.core.ui.R
import uk.co.zac_h.spacex.core.ui.SpaceXTheme

/**
 * The tab row above a pager.
 *
 * @param trailing an action shown at the end of the row, for a screen with no app bar to hold it.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SpaceXTabLayout(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    tabs: List<Tab>,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    var scrollableTabs by remember { mutableStateOf(false) }

    val heightOffsetLimit = with(LocalDensity.current) { -48.dp.toPx() }
    SideEffect {
        if (scrollBehavior?.state?.heightOffsetLimit != heightOffsetLimit) {
            scrollBehavior?.state?.heightOffsetLimit = heightOffsetLimit
        }
    }

    val tabRowContainerColor by animateColorAsState(
        targetValue = scrollBehavior.containerColor(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "",
    )

    val tabRow: @Composable (Modifier) -> Unit = { tabRowModifier ->
        SpaceXAutoAdjustTabLayout(
            scrollableTabs = scrollableTabs,
            selectedTabIndex = pagerState.currentPage,
            containerColor = tabRowContainerColor,
            tabs = {
                tabs.mapIndexed { index, tab ->
                    SpaceXAutoAdjustTab(
                        pagerState = pagerState,
                        tabPosition = index,
                        tab = tab,
                        setScrollableTab = { scrollableTabs = true },
                    )
                }
            },
            modifier = tabRowModifier,
        )
    }

    if (trailing == null) {
        tabRow(modifier)
    } else {
        // The action sits on the same surface as the tabs and carries their divider on, so the
        // row still reads as one bar.
        Row(
            modifier = modifier
                .height(IntrinsicSize.Min)
                .background(tabRowContainerColor),
        ) {
            tabRow(Modifier.weight(1f))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxHeight(),
            ) {
                trailing()
                HorizontalDivider(modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun SpaceXAutoAdjustTabLayout(
    modifier: Modifier = Modifier,
    scrollableTabs: Boolean = false,
    selectedTabIndex: Int,
    containerColor: Color,
    tabs: @Composable () -> Unit,
) {
    if (scrollableTabs) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = containerColor,
            edgePadding = 0.dp,
            indicator = { CentredTabIndicator(selectedTabIndex) },
            tabs = tabs,
            modifier = modifier,
        )
    } else {
        PrimaryTabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = containerColor,
            indicator = { CentredTabIndicator(selectedTabIndex) },
            tabs = tabs,
            modifier = modifier,
        )
    }
}

/**
 * The default M3 primary indicator, matched to the tab's content width and centred under it.
 *
 * [TabIndicatorScope.tabIndicatorOffset] with `matchContentSize = true` relies on the tab row
 * re-centring an undersized indicator, which leaves it offset to the right of the tab content in a
 * fixed [PrimaryTabRow]. This sizes the indicator layout to the incoming constraints and places the
 * indicator explicitly instead.
 */
@Composable
private fun TabIndicatorScope.CentredTabIndicator(selectedTabIndex: Int) {
    val position by animateFloatAsState(
        targetValue = selectedTabIndex.toFloat(),
        animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow),
        label = "tab_indicator_position",
    )

    TabRowDefaults.PrimaryIndicator(
        width = Dp.Unspecified,
        modifier = Modifier.tabIndicatorLayout { measurable, constraints, tabPositions ->
            if (tabPositions.isEmpty()) return@tabIndicatorLayout layout(0, 0) {}

            val lower = position.toInt().coerceIn(0, tabPositions.lastIndex)
            val upper = (lower + 1).coerceAtMost(tabPositions.lastIndex)
            val fraction = (position - lower).coerceIn(0f, 1f)
            val lowerTab = tabPositions[lower]
            val upperTab = tabPositions[upper]

            val contentWidth: Dp = lerp(lowerTab.contentWidth, upperTab.contentWidth, fraction)
            val tabLeft: Dp = lerp(lowerTab.left, upperTab.left, fraction)
            val tabWidth: Dp = lerp(lowerTab.width, upperTab.width, fraction)

            val indicatorWidth = contentWidth.roundToPx()
            val placeable = measurable.measure(
                constraints.copy(minWidth = indicatorWidth, maxWidth = indicatorWidth),
            )
            // A fixed tab row hands the indicator the selected tab's full width and places it at
            // the row's start; a scrollable row hands it the content width and centres it under
            // the first tab. Matching the incoming width keeps both cases free of re-centring.
            val layoutWidth = constraints.constrainWidth(indicatorWidth)
            val centringOffset = if (layoutWidth > indicatorWidth) {
                (tabWidth.roundToPx() - indicatorWidth) / 2
            } else {
                0
            }
            layout(layoutWidth, placeable.height) {
                placeable.placeRelative(tabLeft.roundToPx() + centringOffset, 0)
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpaceXAutoAdjustTab(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    tabPosition: Int,
    tab: Tab,
    setScrollableTab: () -> Unit,
) {
    tab.icon?.let {
        SpaceXLeadingIconTab(
            pagerState = pagerState,
            tabPosition = tabPosition,
            tab = tab,
            modifier = modifier,
        )
    } ?: SpaceXTab(
        pagerState = pagerState,
        tabPosition = tabPosition,
        tab = tab,
        setScrollableTab = setScrollableTab,
        modifier = modifier,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpaceXTab(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    tabPosition: Int,
    tab: Tab,
    setScrollableTab: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()

    Tab(
        selected = pagerState.currentPage == tabPosition,
        onClick = {
            coroutineScope.launch {
                pagerState.animateScrollToPage(tabPosition)
            }
        },
        selectedContentColor = MaterialTheme.colorScheme.primary,
        unselectedContentColor = MaterialTheme.colorScheme.inverseSurface,
        text = {
            Text(
                text = tab.label,
                onTextLayout = { textLayoutResult ->
                    if (textLayoutResult.hasVisualOverflow) setScrollableTab()
                },
                maxLines = 1,
            )
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpaceXLeadingIconTab(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    tabPosition: Int,
    tab: Tab,
) {
    val coroutineScope = rememberCoroutineScope()

    LeadingIconTab(
        selected = pagerState.currentPage == tabPosition,
        onClick = {
            coroutineScope.launch {
                pagerState.animateScrollToPage(tabPosition)
            }
        },
        selectedContentColor = MaterialTheme.colorScheme.primary,
        unselectedContentColor = MaterialTheme.colorScheme.inverseSurface,
        icon = {
            tab.icon?.let {
                Icon(
                    painter = painterResource(id = it),
                    contentDescription = "",
                )
            }
        },
        text = {
            Text(text = tab.label)
        },
        modifier = modifier,
    )
}

data class PagerItem(
    val label: String,
    @DrawableRes val icon: Int? = null,
    val screen: @Composable (Int) -> Unit,
)

fun List<PagerItem>.toTabs() = map { Tab(label = it.label, icon = it.icon) }

data class Tab(
    val label: String,
    @DrawableRes val icon: Int? = null,
)

object SpaceXTabRowDefaults {

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun pinnedScrollBehavior(
        state: TopAppBarState = rememberTopAppBarState(),
        canScroll: () -> Boolean = { true },
    ): TopAppBarScrollBehavior = PinnedScrollBehavior(state = state, canScroll = canScroll)
}

@OptIn(ExperimentalMaterial3Api::class)
private class PinnedScrollBehavior(
    override val state: TopAppBarState,
    val canScroll: () -> Boolean = { true },
) : TopAppBarScrollBehavior {
    override val isPinned: Boolean = true
    override val snapAnimationSpec: AnimationSpec<Float>? = null
    override val flingAnimationSpec: DecayAnimationSpec<Float>? = null
    override var nestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (!canScroll()) return Offset.Zero
            if (consumed.y == 0f && available.y > 0f) {
                state.contentOffset = 0f
            } else {
                state.contentOffset += consumed.y
            }
            return Offset.Zero
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@ComponentPreviews
@Composable
private fun SpaceXTabLayoutPreview() {
    SpaceXTheme {
        SpaceXTabLayout(
            pagerState = rememberPagerState(pageCount = { 2 }),
            tabs = listOf(
                Tab(label = "Page 1"),
                Tab(label = "Page 2"),
            ),
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@ComponentPreviews
@Composable
private fun SpaceXTabLayoutWithIconPreview() {
    SpaceXTheme {
        SpaceXTabLayout(
            pagerState = rememberPagerState(pageCount = { 2 }),
            tabs = listOf(
                Tab(label = "Page 1", icon = R.drawable.ic_history_black_24dp),
                Tab(label = "Page 2", icon = R.drawable.ic_history_black_24dp),
            ),
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@ComponentPreviews
@Composable
private fun SpaceXScrollableTabLayoutPreview() {
    SpaceXTheme {
        SpaceXTabLayout(
            pagerState = rememberPagerState(pageCount = { 6 }),
            tabs = listOf(
                Tab(label = "Page 1"),
                Tab(label = "Page 2"),
                Tab(label = "Page 3"),
                Tab(label = "Page 4"),
                Tab(label = "Page 5"),
                Tab(label = "Page 6"),
            ),
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        )
    }
}
