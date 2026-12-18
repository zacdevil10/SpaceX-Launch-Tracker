package uk.co.zac_h.spacex.wear

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import uk.co.zac_h.spacex.screenshot.PlayStoreDevice
import uk.co.zac_h.spacex.screenshot.savePlayStoreScreenshot
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * The Wear OS screenshots for the Play Store listing, saved by
 * `./gradlew :wear:testDebugUnitTest -PplayStoreScreenshots`. See docs/RELEASING.md.
 *
 * The launches match the first ones in `PlayStoreSamples` in `:core:testing`, which `:wear` doesn't
 * depend on, so the watch shows what the phone screenshots do.
 *
 * The SDK in `@Config` is the one the convention plugin renders the preview screenshots with.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PlayStoreDevice.WEAR_QUALIFIERS)
class PlayStoreScreenshots {

    @get:Rule
    val composeRule = createComposeRule()

    private val now = Instant.now().truncatedTo(ChronoUnit.MINUTES)

    private val launches = listOf(
        WearLaunch(
            id = "1",
            name = "Starlink Group 12-7",
            netEpochMillis = (now + Duration.ofHours(30).plusMinutes(42)).toEpochMilli(),
            status = "Go",
            rocket = "Falcon 9",
            pad = "Space Launch Complex 40",
        ),
        WearLaunch(
            id = "2",
            name = "Transporter-16",
            netEpochMillis = (now + Duration.ofDays(4).plusHours(5)).toEpochMilli(),
            status = "Go",
            rocket = "Falcon 9",
            pad = "Space Launch Complex 4E",
        ),
        WearLaunch(
            id = "3",
            name = "Starlink Group 11-20",
            netEpochMillis = (now + Duration.ofDays(6).plusHours(14)).toEpochMilli(),
            status = "TBC",
            rocket = "Falcon 9",
            pad = "Space Launch Complex 4E",
        ),
    )

    @Test
    fun wear() {
        var showDetail by mutableStateOf(false)
        composeRule.setContent {
            WearPreviewScaffold {
                if (showDetail) {
                    LaunchDetailScreen(
                        launch = launches.first(),
                        nowEpochMillis = now.toEpochMilli(),
                    )
                } else {
                    LaunchListScreen(
                        uiState = WearLaunchesUiState.Loaded(launches),
                        nowEpochMillis = now.toEpochMilli(),
                        onLaunchClick = {},
                    )
                }
            }
        }
        composeRule.savePlayStoreScreenshot(PlayStoreDevice.WEAR, "01-upcoming-launches")
        showDetail = true
        composeRule.savePlayStoreScreenshot(PlayStoreDevice.WEAR, "02-launch-details")
    }
}
