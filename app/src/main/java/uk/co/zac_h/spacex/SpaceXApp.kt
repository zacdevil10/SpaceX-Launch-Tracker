package uk.co.zac_h.spacex

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.PaneExpansionAnchor
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.rememberPaneExpansionState
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import uk.co.zac_h.feature.news.NewsScreen
import uk.co.zac_h.spacex.core.ui.component.Pane
import uk.co.zac_h.spacex.core.ui.component.PanePlaceholder
import uk.co.zac_h.spacex.core.xr.SpatialListDetail
import uk.co.zac_h.spacex.core.xr.SpatialListDetailPanels
import uk.co.zac_h.spacex.core.xr.SpatialListDetailPanes
import uk.co.zac_h.spacex.core.xr.isSpatialUiEnabled
import uk.co.zac_h.spacex.core.xr.isXrDevice
import uk.co.zac_h.spacex.debug.DebugTools
import uk.co.zac_h.spacex.feature.assets.AssetsScreen
import uk.co.zac_h.spacex.feature.assets.vehicles.AssetDetailScreen
import uk.co.zac_h.spacex.feature.launch.LaunchDetailScreen
import uk.co.zac_h.spacex.feature.launch.LaunchesScreen
import uk.co.zac_h.spacex.feature.settings.SettingsScreen
import uk.co.zac_h.spacex.feature.settings.company.CompanyScreen

@Composable
fun SpaceXApp(
    widthSize: WindowWidthSizeClass,
    deepLink: DeepLink? = null,
    onDeepLinkOpened: () -> Unit = {},
) {
    val contentType: ContentType
    val navigationType: NavigationType

    when (widthSize) {
        WindowWidthSizeClass.Compact -> {
            contentType = ContentType.SINGLE_PANE
            navigationType = NavigationType.BOTTOM_NAVIGATION
        }

        WindowWidthSizeClass.Medium -> {
            contentType = ContentType.SINGLE_PANE
            navigationType = NavigationType.NAVIGATION_RAIL
        }

        WindowWidthSizeClass.Expanded -> {
            contentType = ContentType.DUAL_PANE
            navigationType = NavigationType.NAVIGATION_RAIL
        }

        else -> {
            contentType = ContentType.SINGLE_PANE
            navigationType = NavigationType.BOTTOM_NAVIGATION
        }
    }

    SpaceXNavigationWrapper(
        navigationType = navigationType,
        contentType = contentType,
        deepLink = deepLink,
        onDeepLinkOpened = onDeepLinkOpened,
    )
}

@Composable
fun SpaceXNavigationWrapper(
    navigationType: NavigationType,
    contentType: ContentType,
    deepLink: DeepLink? = null,
    onDeepLinkOpened: () -> Unit = {},
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val topLevelBackStack = rememberTopLevelBackStack()

    // The destination showing, or Settings when it's open over one.
    val selectedDestination = TopLevelNavigation.selected(
        route = topLevelBackStack.topLevelRoute,
        backStack = topLevelBackStack.backStack,
    )

    var showMoreSheet by rememberSaveable { mutableStateOf(false) }

    // A deep link, such as a tapped launch alert, opens its page on the right destination.
    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        showMoreSheet = false
        topLevelBackStack.navigateTo(link.destination, link.backStack)
        onDeepLinkOpened()
    }

    val navigateToTopLevelDestination: (TopLevelNavigation) -> Unit = { destination ->
        when (destination.placement) {
            TopLevelNavigation.Placement.PRIMARY,
            TopLevelNavigation.Placement.SECONDARY,
            -> topLevelBackStack.selectTopLevel(destination)

            TopLevelNavigation.Placement.MORE -> showMoreSheet = true

            TopLevelNavigation.Placement.OVERLAY ->
                destination.key?.let { topLevelBackStack.add(it) }
        }
    }

    if (showMoreSheet) {
        SpaceXMoreSheet(
            selectedDestination = selectedDestination,
            navigateToTopLevelDestination = navigateToTopLevelDestination,
            onDismiss = { showMoreSheet = false },
        )
    }

    if (navigationType == NavigationType.PERMANENT_NAVIGATION_DRAWER) {
        PermanentNavigationDrawer(
            drawerContent = {
                SpaceXPermanentNavigationDrawerContent(
                    selectedDestination = selectedDestination,
                    navigateToTopLevelDestination = navigateToTopLevelDestination,
                )
            },
        ) {
            SpaceXAppContent(
                navigationType = navigationType,
                contentType = contentType,
                topLevelBackStack = topLevelBackStack,
                selectedDestination = selectedDestination,
                navigateToTopLevelDestination = navigateToTopLevelDestination,
            )
        }
    } else {
        ModalNavigationDrawer(
            drawerContent = {
                SpaceXModalNavigationDrawerContent(
                    selectedDestination = selectedDestination,
                    navigateToTopLevelDestination = navigateToTopLevelDestination,
                    drawerState = drawerState,
                    onDrawerClicked = {
                        scope.launch {
                            drawerState.close()
                        }
                    },
                )
            },
            drawerState = drawerState,
        ) {
            SpaceXAppContent(
                navigationType = navigationType,
                contentType = contentType,
                topLevelBackStack = topLevelBackStack,
                selectedDestination = selectedDestination,
                navigateToTopLevelDestination = navigateToTopLevelDestination,
                onDrawerClicked = {
                    scope.launch {
                        drawerState.open()
                    }
                },
            )
            DrawerBackHandler(drawerState = drawerState)
        }
    }
}

@Composable
fun SpaceXAppContent(
    modifier: Modifier = Modifier,
    navigationType: NavigationType,
    contentType: ContentType,
    topLevelBackStack: TopLevelBackStack<TopLevelNavigation, NavKey>,
    selectedDestination: TopLevelNavigation,
    navigateToTopLevelDestination: (TopLevelNavigation) -> Unit,
    onDrawerClicked: () -> Unit = {},
) {
    // The navigation host places the rail: beside this panel, or beside the list panel when a
    // list and its detail have panels of their own and this one has stepped aside.
    val spatialUi = isSpatialUiEnabled()
    val spatialRail: @Composable () -> Unit = {
        SpaceXSpatialNavigationRail(
            selectedDestination = selectedDestination,
            navigateToTopLevelDestination = navigateToTopLevelDestination,
        )
    }

    SpaceXAppFrame(
        navigationType = navigationType,
        contentType = contentType,
        selectedDestination = selectedDestination,
        bottomBarDestination = topLevelBackStack.topLevelRoute,
        navigateToTopLevelDestination = navigateToTopLevelDestination,
        onDrawerClicked = onDrawerClicked,
        modifier = modifier,
    ) { contentModifier ->
        SpaceXNavHost(
            topLevelBackStack = topLevelBackStack,
            contentType = contentType,
            spatialUi = spatialUi,
            spatialRail = spatialRail,
            modifier = contentModifier,
        )
    }
}

/**
 * The app's navigation rail or bottom bar around [content], which gets a modifier that pads it
 * clear of both and of the system bars.
 *
 * It holds no navigation state, so the Play Store screenshot tests draw screens inside the same
 * frame the app uses.
 *
 * @param selectedDestination the destination the rail highlights, which is Settings while it is
 * open.
 * @param bottomBarDestination the destination the bottom bar highlights. The bar doesn't list
 * Settings, so it keeps the destination underneath.
 */
@Composable
fun SpaceXAppFrame(
    modifier: Modifier = Modifier,
    navigationType: NavigationType,
    contentType: ContentType,
    selectedDestination: TopLevelNavigation,
    bottomBarDestination: TopLevelNavigation,
    navigateToTopLevelDestination: (TopLevelNavigation) -> Unit,
    onDrawerClicked: () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    // In Full Space on a headset the rail floats beside the panel in an orbiter, whatever the
    // panel's width, so the panel shows neither its own rail nor the bottom bar.
    val spatialUi = isSpatialUiEnabled()
    val showNavigationRail = navigationType == NavigationType.NAVIGATION_RAIL && !spatialUi
    val showBottomBar = navigationType == NavigationType.BOTTOM_NAVIGATION && !spatialUi

    Row(
        modifier = modifier
            .fillMaxSize()
            // Lets UI Automator find composables by their test tag, which the baseline profile
            // journeys and benchmarks rely on.
            .semantics { testTagsAsResourceId = true },
    ) {
        AnimatedVisibility(visible = showNavigationRail) {
            Row {
                SpaceXNavigationRail(
                    // The rail lists every destination, so it highlights the one showing.
                    selectedDestination = selectedDestination,
                    navigateToTopLevelDestination = navigateToTopLevelDestination,
                    onDrawerClicked = onDrawerClicked,
                    contentType = contentType,
                    showSpaceToggle = isXrDevice(),
                )
                if (contentType == ContentType.SINGLE_PANE) VerticalDivider()
            }
        }
        Scaffold(
            bottomBar = {
                AnimatedVisibility(visible = showBottomBar) {
                    SpaceXBottomNavigationBar(
                        selectedDestination = bottomBarDestination,
                        navigateToTopLevelDestination = navigateToTopLevelDestination,
                    )
                }
            },
            // The app draws edge-to-edge (enforced from targetSdk 35). The navigation rail pads the
            // start edge itself, so the content only needs the remaining sides. The insets are
            // consumed here so screens and their top app bars don't apply them a second time.
            contentWindowInsets = WindowInsets.safeDrawing.only(
                if (showNavigationRail) {
                    WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
                } else {
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                },
            ),
            modifier = Modifier
                .fillMaxSize(),
        ) {
            content(
                Modifier
                    .padding(it)
                    .consumeWindowInsets(it),
            )
        }
    }
}

/**
 * Remembers one Navigation 3 back stack for each destination that has one: Launches, News, Assets
 * and Company. More only opens a sheet, and Settings opens full screen over whichever destination
 * is showing. The back stacks and the selected destination are saved, so they survive
 * configuration changes and process death.
 */
@Composable
fun rememberTopLevelBackStack(): TopLevelBackStack<TopLevelNavigation, NavKey> {
    val launches = rememberNavBackStack(LaunchesKey)
    val news = rememberNavBackStack(NewsKey)
    val assets = rememberNavBackStack(AssetsKey)
    val company = rememberNavBackStack(CompanyKey)
    val currentRoute = rememberSaveable { mutableStateOf(TopLevelNavigation.Launches) }

    return remember(launches, news, assets, company, currentRoute) {
        TopLevelBackStack(
            startRoute = TopLevelNavigation.Launches,
            stacks = mapOf(
                TopLevelNavigation.Launches to launches,
                TopLevelNavigation.News to news,
                TopLevelNavigation.Assets to assets,
                TopLevelNavigation.Company to company,
            ),
            currentRoute = currentRoute,
            // Settings opens over a destination rather than having a back stack of its own.
            isOverlay = { key ->
                TopLevelNavigation.entries.any {
                    it.placement == TopLevelNavigation.Placement.OVERLAY && it.key == key
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun SpaceXNavHost(
    modifier: Modifier = Modifier,
    topLevelBackStack: TopLevelBackStack<TopLevelNavigation, NavKey>,
    contentType: ContentType,
    spatialUi: Boolean = false,
    spatialRail: @Composable () -> Unit = {},
) {
    // Entries are created once per back stack change, so they read the window's content type
    // through state rather than capturing it. In Full Space on a headset a list and its detail
    // always show together, in panels of their own, whatever the window's width.
    val currentContentType by rememberUpdatedState(contentType)
    val currentSpatialUi by rememberUpdatedState(spatialUi)
    fun isTablet() = currentContentType == ContentType.DUAL_PANE || currentSpatialUi

    // Panes are drawn as cards with their own margins, so the scaffold adds no gap between them.
    // Launches and Assets each have their own scene key, so a list from another destination lower
    // in the back stack never joins their scene.
    // The list and detail panes split the width evenly, as the old two-pane layout did, rather
    // than the scaffold's default of a fixed-width list.
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(
        backNavigationBehavior = BackNavigationBehavior.PopUntilCurrentDestinationChange,
        directive = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())
            .copy(horizontalPartitionSpacerSize = 0.dp),
        paneExpansionState = rememberPaneExpansionState(
            anchors = listOf(PaneExpansionAnchor.Proportion(0.5f)),
            initialAnchoredIndex = 0,
        ),
    )

    val provideEntry = entryProvider {
        entry<LaunchesKey>(
            metadata = ListDetailSceneStrategy.listPane(
                sceneKey = LaunchesKey,
                detailPlaceholder = {
                    Pane(isTablet = true) {
                        PanePlaceholder(label = stringResource(R.string.pane_select_launch))
                    }
                },
            ) + SpatialListDetail.listPane(sceneKey = LaunchesKey) {
                Pane(isTablet = true) {
                    PanePlaceholder(label = stringResource(R.string.pane_select_launch))
                }
            },
        ) {
            Pane(isTablet = isTablet()) {
                LaunchesScreen(
                    detailPaneVisible = isTablet(),
                    selectedLaunchId =
                        (topLevelBackStack.backStack.lastOrNull() as? LaunchDetailKey)?.launchId,
                    onLaunchClick = { launchId ->
                        topLevelBackStack.addOrReplaceTop(LaunchDetailKey(launchId)) {
                            it is LaunchDetailKey
                        }
                    },
                )
            }
        }
        entry<LaunchDetailKey>(
            metadata = ListDetailSceneStrategy.detailPane(sceneKey = LaunchesKey) +
                SpatialListDetail.detailPane(sceneKey = LaunchesKey),
        ) { key ->
            Pane(isTablet = isTablet()) {
                LaunchDetailScreen(
                    launchId = key.launchId,
                    isFullscreen = !isTablet(),
                    navigateUp = { topLevelBackStack.removeLast() },
                )
            }
        }
        entry<NewsKey> {
            Pane(isTablet = isTablet()) {
                NewsScreen()
            }
        }
        entry<AssetsKey>(
            metadata = ListDetailSceneStrategy.listPane(
                sceneKey = AssetsKey,
                detailPlaceholder = {
                    Pane(isTablet = true) {
                        PanePlaceholder(label = stringResource(R.string.pane_select_asset))
                    }
                },
            ) + SpatialListDetail.listPane(sceneKey = AssetsKey) {
                Pane(isTablet = true) {
                    PanePlaceholder(label = stringResource(R.string.pane_select_asset))
                }
            },
        ) {
            val selected = topLevelBackStack.backStack.lastOrNull() as? VehicleDetailKey
            Pane(isTablet = isTablet()) {
                AssetsScreen(
                    selectedType = selected?.type,
                    selectedId = selected?.vehicleId,
                    onVehicleClick = { type, vehicleId ->
                        topLevelBackStack.addOrReplaceTop(VehicleDetailKey(type, vehicleId)) {
                            it is VehicleDetailKey
                        }
                    },
                    onCloseDetail = {
                        if (topLevelBackStack.backStack.lastOrNull() is VehicleDetailKey) {
                            topLevelBackStack.removeLast()
                        }
                    },
                )
            }
        }
        entry<VehicleDetailKey>(
            metadata = ListDetailSceneStrategy.detailPane(sceneKey = AssetsKey) +
                SpatialListDetail.detailPane(sceneKey = AssetsKey),
        ) { key ->
            Pane(isTablet = isTablet()) {
                AssetDetailScreen(
                    type = key.type,
                    vehicleId = key.vehicleId,
                    isFullscreen = !isTablet(),
                    navigateUp = { topLevelBackStack.removeLast() },
                )
            }
        }
        entry<CompanyKey> {
            Pane(isTablet = isTablet()) {
                CompanyScreen()
            }
        }
        entry<SettingsKey> {
            Pane(isTablet = isTablet()) {
                SettingsScreen(
                    navigateUp = { topLevelBackStack.removeLast() },
                    onOpenDebugTools = if (DebugTools.IS_AVAILABLE) {
                        { topLevelBackStack.add(DebugToolsKey) }
                    } else {
                        null
                    },
                )
            }
        }
        if (DebugTools.IS_AVAILABLE) {
            entry<DebugToolsKey> {
                Pane(isTablet = isTablet()) {
                    DebugTools.Screen(navigateUp = { topLevelBackStack.removeLast() })
                }
            }
        }
    }

    // Each destination's back stack is decorated on its own, so its entries keep their saved
    // state and ViewModels while another destination is showing. They're cleared only when an
    // entry is popped from its own back stack.
    val entriesByRoute = topLevelBackStack.routes.associateWith { route ->
        key(route) {
            rememberDecoratedNavEntries(
                backStack = topLevelBackStack.backStackOf(route),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = provideEntry,
            )
        }
    }
    val startRoute = topLevelBackStack.startRoute
    val currentRoute = topLevelBackStack.topLevelRoute
    val entries = entriesByRoute.getValue(startRoute) +
        if (currentRoute != startRoute) entriesByRoute.getValue(currentRoute) else emptyList()

    // In Full Space on a headset a list, alone or with a detail open, is shown as two floating
    // panels in place of this one. They take the place of the NavDisplay rather than being a
    // scene inside it, because each panel is a composition of its own.
    val spatialPanes = if (spatialUi) SpatialListDetail.panes(entries) else null

    // Beside this panel whenever the list panel isn't there to carry it.
    if (spatialUi && spatialPanes == null) spatialRail()

    SpatialPanelsOrNavDisplay(
        spatialPanes = spatialPanes,
        spatialRail = spatialRail,
        // NavDisplay handles back when it's showing. With the panels, back closes the detail, or
        // returns from another destination's list to the start destination.
        canGoBack = spatialPanes?.detail != null || currentRoute != startRoute,
        onBack = { topLevelBackStack.removeLast() },
    ) {
        NavDisplay(
            entries = entries,
            sceneStrategies = listOf(listDetailStrategy),
            onBack = { topLevelBackStack.removeLast() },
            modifier = modifier,
        )
    }
}

/**
 * Shows [spatialPanes] as floating panels when there are some, and [navDisplay] when there are
 * none.
 *
 * The panels and the NavDisplay can show the same entry, and an entry must have left one before
 * it's set up in the other, or its saved state key is in use twice and the app crashes. Removing
 * one and adding the other in a single pass doesn't guarantee that order, so a switch between
 * them leaves one frame with neither.
 */
@Composable
private fun SpatialPanelsOrNavDisplay(
    spatialPanes: SpatialListDetailPanes<NavKey>?,
    spatialRail: @Composable () -> Unit,
    canGoBack: Boolean,
    onBack: () -> Unit,
    navDisplay: @Composable () -> Unit,
) {
    val wantPanels = spatialPanes != null
    var showingPanels by remember { mutableStateOf<Boolean?>(wantPanels) }
    LaunchedEffect(wantPanels) {
        if (showingPanels != wantPanels) {
            showingPanels = null
            withFrameNanos {}
            showingPanels = wantPanels
        }
    }

    if (showingPanels == true && spatialPanes != null) {
        SpatialListDetailPanels(panes = spatialPanes, chrome = spatialRail)
        BackHandler(enabled = canGoBack, onBack = onBack)
    } else if (showingPanels == false && spatialPanes == null) {
        navDisplay()
    }
}
