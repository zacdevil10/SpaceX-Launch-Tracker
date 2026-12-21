package uk.co.zac_h.spacex.feature.tv

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import uk.co.zac_h.spacex.core.testing.PlayStoreSamples
import uk.co.zac_h.spacex.screenshot.PlayStoreDevice
import uk.co.zac_h.spacex.screenshot.savePlayStoreScreenshot
import java.time.Instant

/**
 * The Android TV screenshot for the Play Store listing, saved by
 * `./gradlew :feature:tv:testDebugUnitTest -PplayStoreScreenshots`. See docs/RELEASING.md.
 *
 * The SDK in `@Config` is the one the convention plugin renders the preview screenshots with.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PlayStoreDevice.TV_QUALIFIERS)
class PlayStoreScreenshots {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tv() {
        val now = Instant.now()
        composeRule.setContent {
            TvTheme {
                TvLaunchContent(
                    state = TvLaunchUiState.Loaded(
                        PlayStoreSamples(now).upcoming.first(),
                        isRefreshing = false,
                    ),
                    onRefresh = {},
                    // A fixed time, so the countdown draws once rather than ticking.
                    now = now,
                )
            }
        }
        composeRule.savePlayStoreScreenshot(PlayStoreDevice.TV, "01-next-launch")
    }
}
