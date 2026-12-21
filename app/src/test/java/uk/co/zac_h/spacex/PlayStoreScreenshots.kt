package uk.co.zac_h.spacex

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import uk.co.zac_h.spacex.core.model.AlertPreferences
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.model.QuietHours
import uk.co.zac_h.spacex.core.testing.PlayStoreSamples
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.core.ui.component.Pane
import uk.co.zac_h.spacex.core.ui.component.SpaceXTabRowDefaults
import uk.co.zac_h.spacex.feature.launch.LaunchItem
import uk.co.zac_h.spacex.feature.launch.LaunchListScreen
import uk.co.zac_h.spacex.feature.launch.NextLaunchUpdate
import uk.co.zac_h.spacex.feature.launch.container.LaunchContainerScreen
import uk.co.zac_h.spacex.feature.settings.SettingsScreen
import uk.co.zac_h.spacex.feature.settings.SettingsUiState
import uk.co.zac_h.spacex.screenshot.PlayStoreDevice
import uk.co.zac_h.spacex.screenshot.savePlayStoreScreenshot
import kotlin.time.Duration.Companion.minutes

/**
 * The phone and tablet screenshots for the Play Store listing, saved by
 * `./gradlew :app:testProdDebugUnitTest -PplayStoreScreenshots`. See docs/RELEASING.md.
 *
 * Screens are drawn with sample launches inside the app's own navigation frame, since the real
 * screens would need Hilt, Room and the network.
 *
 * The SDK in `@Config` is the one the convention plugin renders the preview screenshots with.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PlayStoreScreenshots {

    @get:Rule
    val composeRule = createComposeRule()

    private val samples = PlayStoreSamples()
    private val upcoming = samples.upcoming.map(::LaunchItem)
    private val previous = samples.previous.map(::LaunchItem)
    private val nextLaunch = upcoming.first()

    @Test
    @Config(qualifiers = PlayStoreDevice.PHONE_QUALIFIERS)
    fun phone() = shoot(
        PlayStoreDevice.PHONE,
        NavigationType.BOTTOM_NAVIGATION,
        ContentType.SINGLE_PANE,
        Screen.entries,
    )

    @Test
    @Config(qualifiers = PlayStoreDevice.TABLET_7_INCH_QUALIFIERS)
    fun tablet7Inch() = shoot(
        PlayStoreDevice.TABLET_7_INCH,
        // A medium width, so the app shows the rail and one pane.
        NavigationType.NAVIGATION_RAIL,
        ContentType.SINGLE_PANE,
        Screen.entries,
    )

    @Test
    @Config(qualifiers = PlayStoreDevice.TABLET_10_INCH_QUALIFIERS)
    fun tablet10Inch() = shoot(
        PlayStoreDevice.TABLET_10_INCH,
        NavigationType.NAVIGATION_RAIL,
        ContentType.DUAL_PANE,
        // The launch details open beside the list, so they need no screenshot of their own.
        listOf(Screen.UPCOMING, Screen.PREVIOUS, Screen.ALERTS),
    )

    /** Draws each of [screens] in turn and saves it, numbered in the order Play will show them. */
    private fun shoot(
        device: PlayStoreDevice,
        navigationType: NavigationType,
        contentType: ContentType,
        screens: List<Screen>,
    ) {
        var screen by mutableStateOf(screens.first())
        composeRule.setContent {
            // As in Android Studio previews: images show their placeholder rather than loading,
            // and countdowns draw one frame rather than ticking.
            CompositionLocalProvider(LocalInspectionMode provides true) {
                SpaceXTheme {
                    // A fresh composition for each screen, so the launch list opens on its tab.
                    key(screen) {
                        Frame(screen, navigationType, contentType)
                    }
                }
            }
        }
        screens.forEachIndexed { index, next ->
            screen = next
            composeRule.savePlayStoreScreenshot(device, "%02d-%s".format(index + 1, next.fileName))
        }
    }

    @Composable
    private fun Frame(
        screen: Screen,
        navigationType: NavigationType,
        contentType: ContentType,
    ) {
        SpaceXAppFrame(
            navigationType = navigationType,
            contentType = contentType,
            // Settings opens over Launches. The rail lists Settings, but the bottom bar doesn't.
            selectedDestination = if (screen == Screen.ALERTS) {
                TopLevelNavigation.Settings
            } else {
                TopLevelNavigation.Launches
            },
            bottomBarDestination = TopLevelNavigation.Launches,
            navigateToTopLevelDestination = {},
        ) { modifier ->
            val isTablet = contentType == ContentType.DUAL_PANE
            when (screen) {
                Screen.UPCOMING, Screen.PREVIOUS -> if (isTablet) {
                    // As the list-detail scene lays them out: two equal panes.
                    Row(modifier) {
                        Pane(isTablet = true, modifier = Modifier.weight(1f)) {
                            Launches(screen, detailPaneVisible = true)
                        }
                        Pane(isTablet = true, modifier = Modifier.weight(1f)) {
                            LaunchDetails(openLaunch(screen), isFullscreen = false)
                        }
                    }
                } else {
                    Pane(isTablet = false, modifier = modifier) {
                        Launches(screen, detailPaneVisible = false)
                    }
                }

                Screen.DETAILS -> Pane(isTablet = isTablet, modifier = modifier) {
                    LaunchDetails(nextLaunch, isFullscreen = !isTablet)
                }

                Screen.ALERTS -> Pane(isTablet = isTablet, modifier = modifier) {
                    Settings()
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Launches(
        screen: Screen,
        detailPaneVisible: Boolean,
    ) {
        val previousItems = remember { MutableStateFlow(PagingData.from(previous)) }
        LaunchListScreen(
            pagerState = rememberPagerState(
                initialPage = if (screen == Screen.PREVIOUS) 1 else 0,
                pageCount = { 2 },
            ),
            detailPaneVisible = detailPaneVisible,
            upcoming = ApiResult.Success(upcoming),
            previous = previousItems.collectAsLazyPagingItems(),
            upcomingLazyListState = rememberLazyListState(),
            previousLazyListState = rememberLazyListState(),
            // The open launch is highlighted only when it shows beside the list.
            selectedLaunchId = openLaunch(screen).id.takeIf { detailPaneVisible },
            retry = {},
            onLaunchClick = {},
            scrollBehavior = SpaceXTabRowDefaults.pinnedScrollBehavior(),
            nextLaunchUpdate = NextLaunchUpdate(
                fetchedAt = System.currentTimeMillis() - 2.minutes.inWholeMilliseconds,
            ),
        )
    }

    @Composable
    private fun LaunchDetails(
        launch: LaunchItem,
        isFullscreen: Boolean,
    ) {
        val articles = remember { MutableStateFlow(PagingData.from(samples.articles)) }
        LaunchContainerScreen(
            launch = launch,
            articles = articles.collectAsLazyPagingItems(),
            isFullscreen = isFullscreen,
        )
    }

    /** The launch whose details show beside the list, which is highlighted in it. */
    private fun openLaunch(screen: Screen) =
        if (screen == Screen.PREVIOUS) previous.first() else nextLaunch

    @Composable
    private fun Settings() {
        SettingsScreen(
            settings = SettingsUiState(
                useDynamicColor = false,
                alerts = AlertPreferences(reminders = true, changes = true),
                quietHours = QuietHours(enabled = true),
            ),
            navigateUp = {},
            onChangeDynamicColorPreference = {},
            onChangeDarkThemeConfig = {},
            is24Hour = true,
            supportDynamicColor = true,
        )
    }

    private enum class Screen(
        val fileName: String,
    ) {
        UPCOMING("upcoming-launches"),
        DETAILS("launch-details"),
        PREVIOUS("past-launches"),
        ALERTS("launch-alerts"),
    }
}
