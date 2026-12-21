package uk.co.zac_h.spacex.feature.tv

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.testing.PlayStoreSamples
import uk.co.zac_h.spacex.screenshot.PlayStoreDevice
import java.time.Instant

/**
 * The remote scrolls a description that is too long to fit, and can always leave it again.
 *
 * The SDK in `@Config` is the one the convention plugin renders the preview screenshots with.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PlayStoreDevice.TV_QUALIFIERS)
class TvDescriptionScrollTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val now = Instant.parse("2026-11-28T14:58:48Z")
    private val launch = PlayStoreSamples(now).upcoming.first()

    @Test
    fun `a long description takes focus and scrolls with up and down`() {
        show(launch.withDescription(LONG))
        press(Key.DirectionRight)
        description(LONG).assertIsFocused()
        assertEquals(0f, scrollOffset(LONG))

        press(Key.DirectionDown)
        val scrolled = scrollOffset(LONG)
        assertTrue("Down should scroll the description", scrolled > 0f)
        description(LONG).assertIsFocused()

        press(Key.DirectionUp)
        assertTrue("Up should scroll the description back", scrollOffset(LONG) < scrolled)
    }

    @Test
    fun `left moves focus from the description back to the refresh button`() {
        show(launch.withDescription(LONG))
        press(Key.DirectionRight)
        press(Key.DirectionDown)

        press(Key.DirectionLeft)

        description(LONG).assertIsNotFocused()
        composeRule.onNodeWithText("Refresh").assertIsFocused()
    }

    @Test
    fun `a description that fits never takes focus`() {
        show(launch.withDescription(SHORT))

        press(Key.DirectionRight)

        // The description has no focus state at all, so focus has nowhere to go.
        composeRule.onNodeWithText("Refresh").assertIsFocused()
    }

    private fun show(launch: Launch) {
        composeRule.setContent {
            TvTheme {
                TvLaunchContent(
                    state = TvLaunchUiState.Loaded(launch, isRefreshing = false),
                    onRefresh = {},
                    // A fixed time, so the countdown draws once rather than ticking.
                    now = now,
                )
            }
        }
        composeRule.onNodeWithText("Refresh").assertIsFocused()
    }

    private fun press(key: Key) {
        composeRule.onRoot().performKeyInput { pressKey(key) }
        composeRule.waitForIdle()
    }

    private fun description(text: String) = composeRule.onNodeWithText(text)

    private fun scrollOffset(text: String): Float = description(text)
        .fetchSemanticsNode()
        .config[SemanticsProperties.VerticalScrollAxisRange]
        .value()

    private fun Launch.withDescription(text: String) =
        copy(mission = mission?.copy(description = text))

    private companion object {
        const val SHORT = "A batch of Starlink satellites."
        val LONG = List(200) { "A batch of Starlink satellites." }.joinToString(" ")
    }
}
