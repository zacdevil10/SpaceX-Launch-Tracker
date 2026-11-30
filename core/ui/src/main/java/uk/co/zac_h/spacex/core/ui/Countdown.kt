package uk.co.zac_h.spacex.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import kotlinx.coroutines.delay
import uk.co.zac_h.spacex.core.model.LaunchCountdown

@Composable
fun Countdown(
    modifier: Modifier = Modifier,
    future: Long?,
    onFinishLabel: String
) {
    // Read the clock on every tick, rather than counting seconds down, so the label can't drift
    // from the real time and follows [future] when a launch moves.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val isPreview = LocalInspectionMode.current

    LaunchedEffect(Unit) {
        // Previews and screenshot tests draw one frame, and a clock that never stops would keep
        // a screenshot test from ever going idle.
        while (!isPreview) {
            // Wake just after the next whole second.
            delay(1000L - System.currentTimeMillis() % 1000L)
            now = System.currentTimeMillis()
        }
    }

    val label = countdownLabel(future, now, onFinishLabel)

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        for (i in label.indices) {
            AnimatedContent(
                targetState = label[i],
                transitionSpec = {
                    (slideInVertically { it } + fadeIn())
                        .togetherWith(slideOutVertically { -it } + fadeOut())
                        .using(SizeTransform(clip = false))
                },
                label = ""
            ) {
                Text(
                    text = it.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    letterSpacing = TextUnit(3f, TextUnitType.Sp),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

/**
 * The phone's countdown text: "T-01:02:13:04" as days, hours, minutes and seconds, or [onFinishLabel]
 * from T-0 onwards or when there is no launch time.
 */
internal fun countdownLabel(future: Long?, now: Long, onFinishLabel: String): String {
    val countdown = future?.let { LaunchCountdown.between(it, now) }
    if (countdown == null || countdown.reached) return onFinishLabel
    return String.format(
        "T-%02d:%02d:%02d:%02d",
        countdown.days,
        countdown.hours,
        countdown.minutes,
        countdown.seconds
    )
}

@DynamicThemePreviews
@ComponentPreviews
@Composable
fun CountdownPreview() {
    SpaceXTheme {
        Countdown(
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
            0,
            "Countdown"
        )
    }
}