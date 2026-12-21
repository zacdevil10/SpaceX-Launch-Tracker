package uk.co.zac_h.spacex.feature.launch.container.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import uk.co.zac_h.spacex.core.ui.ComponentPreviews
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.launch.LaunchItem
import uk.co.zac_h.spacex.feature.launch.TimelineItem
import uk.co.zac_h.spacex.feature.launch.currentTimelineIndex
import uk.co.zac_h.spacex.feature.launch.preview.TimelineLaunchPreviewParameterProvider
import java.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * A launch's countdown and flight events in order, such as "T-38:00  GO for Prop Load". Going by
 * [launchTime] in epoch millis, events already behind the launch get a tick, the one it should
 * have reached a solid dot and those to come a ring. With no [launchTime] they are all still to
 * come, and when the launch is [finished] they are all ticked.
 */
@Composable
fun LaunchTimelineScreen(
    modifier: Modifier = Modifier,
    timeline: List<TimelineItem>,
    launchTime: Long? = null,
    finished: Boolean = false,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val isPreview = LocalInspectionMode.current

    LaunchedEffect(launchTime, finished) {
        // A finished launch or one without a launch time doesn't change with the clock. Previews
        // and screenshot tests draw one frame, and a clock that never stops would keep a test
        // from going idle.
        while (launchTime != null && !finished && !isPreview) {
            delay(1.seconds)
            now = System.currentTimeMillis()
        }
    }

    LaunchTimeline(
        timeline = timeline,
        // An index past the end puts every event behind a finished launch.
        currentIndex = if (finished) {
            timeline.size
        } else {
            currentTimelineIndex(timeline, launchTime, now)
        },
        modifier = modifier,
    )
}

@Composable
private fun LaunchTimeline(
    timeline: List<TimelineItem>,
    currentIndex: Int?,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = modifier,
    ) {
        itemsIndexed(timeline) { index, event ->
            TimelineRow(
                event = event,
                stage = when {
                    currentIndex == null || index > currentIndex -> TimelineStage.FUTURE
                    index == currentIndex -> TimelineStage.CURRENT
                    else -> TimelineStage.PAST
                },
                first = index == 0,
                last = index == timeline.lastIndex,
            )
        }
    }
}

/**
 * One event with its dot, which sits level with the event's time however tall the rest of its
 * text is. Only the current event shows its description. The line to the rows above and below is
 * drawn behind the row rather than laid out, so it can stop at the dot or, for the current event,
 * at the box around it.
 */
@Composable
private fun TimelineRow(
    event: TimelineItem,
    stage: TimelineStage,
    first: Boolean,
    last: Boolean,
    modifier: Modifier = Modifier,
) {
    val current = stage == TimelineStage.CURRENT
    val timeStyle = MaterialTheme.typography.bodyMedium
    // The dot is centred in a slot as tall as the line of text holding the time.
    val slotHeight = with(LocalDensity.current) { timeStyle.lineHeight.toDp() }
        .coerceAtLeast(DotSize)
    val boxMargin = if (current) CurrentBoxMargin else 0.dp
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val boxShape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val x = (RowInset + BoxInset + IndicatorWidth / 2).toPx()
                val stroke = LineWidth.toPx()
                // The current event's line ends on its box. Any other ends on its dot.
                val dotCentre = (TextPadding + slotHeight / 2).toPx()
                val upperEnd = if (current) boxMargin.toPx() else dotCentre - DotSize.toPx() / 2
                val lowerStart = if (current) {
                    size.height - boxMargin.toPx()
                } else {
                    dotCentre + DotSize.toPx() / 2
                }
                if (!first) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, upperEnd), stroke)
                }
                if (!last) {
                    drawLine(lineColor, Offset(x, lowerStart), Offset(x, size.height), stroke)
                }
            }
            .padding(horizontal = RowInset, vertical = boxMargin)
            .then(
                if (current) {
                    Modifier.border(LineWidth, lineColor, boxShape)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = BoxInset),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = TextPadding)
                .size(width = IndicatorWidth, height = slotHeight),
        ) {
            TimelineDot(stage = stage)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = TextPadding),
        ) {
            Text(
                text = event.time,
                style = timeStyle.copy(
                    color = MaterialTheme.colorScheme.secondary,
                    fontFamily = FontFamily.Monospace,
                ),
            )
            Text(text = event.name, fontWeight = FontWeight.Bold)
            // Only the event the launch has reached says more than its name.
            event.description?.takeIf { current }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val DotSize = 20.dp
private val IndicatorWidth = 32.dp
private val LineWidth = 1.dp
private val TextPadding = 12.dp

/** The space left of a row's box, and of where the box would be on a row without one. */
private val RowInset = 8.dp

/** The space between the box's edge and the dot's column. */
private val BoxInset = 8.dp

/** The gap above and below the current event's box, which the line crosses to reach it. */
private val CurrentBoxMargin = 4.dp

/** Where an event sits against the launch's progress through its timeline. */
private enum class TimelineStage { PAST, CURRENT, FUTURE }

@Composable
private fun TimelineDot(
    stage: TimelineStage,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = when (stage) {
        TimelineStage.PAST -> Modifier.background(colors.primary, CircleShape)
        TimelineStage.CURRENT -> Modifier.background(colors.tertiary, CircleShape)
        TimelineStage.FUTURE -> Modifier.border(2.dp, colors.outline, CircleShape)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(20.dp)
            .then(shape),
    ) {
        if (stage == TimelineStage.PAST) {
            Icon(
                imageVector = Icons.Filled.Check,
                // The tick only repeats what the event's time already says.
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@DevicePreviews
@Composable
fun LaunchTimelineScreenPreview(
    @PreviewParameter(TimelineLaunchPreviewParameterProvider::class) launch: LaunchItem,
) {
    SpaceXTheme {
        Surface {
            LaunchTimeline(timeline = launch.timeline, currentIndex = 1)
        }
    }
}

@ComponentPreviews
@Composable
private fun LaunchTimelineFirstCurrentPreview() {
    SpaceXTheme {
        Surface {
            LaunchTimeline(timeline = previewTimeline, currentIndex = 0)
        }
    }
}

@ComponentPreviews
@Composable
private fun LaunchTimelineLongCurrentPreview() {
    SpaceXTheme {
        Surface {
            LaunchTimeline(timeline = previewTimeline, currentIndex = 2)
        }
    }
}

@ComponentPreviews
@Composable
private fun LaunchTimelineLastCurrentPreview() {
    SpaceXTheme {
        // The whole list is taller than a preview, which would cut the last event off.
        val timeline = previewTimeline.takeLast(3)
        Surface {
            LaunchTimeline(timeline = timeline, currentIndex = timeline.lastIndex)
        }
    }
}

private val previewTimeline = listOf(
    TimelineItem("GO for Prop Load", null, "T-38:00", Duration.ofMinutes(-38)),
    TimelineItem(
        name = "Startup",
        description = "The flight computer commands the final checks before launch.",
        time = "T-1:00",
        relativeTime = Duration.ofMinutes(-1),
    ),
    TimelineItem(
        name = "Liftoff",
        description = "The nine first stage engines ignite and the vehicle is held down until " +
            "they reach full thrust, then released to climb away from the pad and begin its " +
            "pitch over towards the ocean.",
        time = "T+0:00",
        relativeTime = Duration.ZERO,
    ),
    TimelineItem("MECO", "Main engine cut off.", "T+2:28", Duration.ofSeconds(148)),
    TimelineItem("Stage separation", null, "T+2:32", Duration.ofSeconds(152)),
)
