package uk.co.zac_h.spacex.wear

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.TimeSource
import androidx.wear.compose.material3.TimeText

/**
 * The theme and [AppScaffold] that [WearApp] puts around every screen, for previews.
 *
 * Without the scaffold a preview has no background, and screenshot tests render it on white. The
 * time text shows a fixed time, so the screenshots don't change with the clock.
 */
@Composable
internal fun WearPreviewScaffold(content: @Composable () -> Unit) {
    MaterialTheme {
        AppScaffold(timeText = { TimeText(timeSource = PreviewTimeSource) }) {
            content()
        }
    }
}

private object PreviewTimeSource : TimeSource {
    @Composable
    override fun currentTime(): String = "10:10"
}
