package uk.co.zac_h.spacex.feature.launch.container.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.launch.LaunchItem
import uk.co.zac_h.spacex.feature.launch.TimelineItem
import uk.co.zac_h.spacex.feature.launch.currentTimelineIndex
import uk.co.zac_h.spacex.feature.launch.preview.TimelineLaunchPreviewParameterProvider
import kotlin.time.Duration.Companion.seconds

/**
 * A launch's countdown and flight events in order, such as "T-38:00  GO for Prop Load". The event
 * the launch should have reached, going by [launchTime] in epoch millis, is marked in another
 * colour. Nothing is marked when [launchTime] is null.
 */
@Composable
fun LaunchTimelineScreen(
    modifier: Modifier = Modifier,
    timeline: List<TimelineItem>,
    launchTime: Long? = null,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val isPreview = LocalInspectionMode.current

    LaunchedEffect(launchTime) {
        // Without a launch time nothing changes with the clock. Previews and screenshot tests
        // draw one frame, and a clock that never stops would keep a test from going idle.
        while (launchTime != null && !isPreview) {
            delay(1.seconds)
            now = System.currentTimeMillis()
        }
    }

    LaunchTimeline(
        timeline = timeline,
        currentIndex = currentTimelineIndex(timeline, launchTime, now),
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(32.dp)
                        .fillMaxHeight(),
                ) {
                    TimelineLine(
                        visible = index > 0,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (index == currentIndex) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                shape = CircleShape,
                            )
                            .size(16.dp),
                    )
                    TimelineLine(
                        visible = index < timeline.lastIndex,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(
                    modifier = Modifier
                        .width(16.dp),
                )
                Column {
                    Column(
                        modifier = Modifier
                            .padding(vertical = 12.dp),
                    ) {
                        Text(
                            text = event.time,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.secondary,
                                fontFamily = FontFamily.Monospace,
                            ),
                        )
                        Text(text = event.name, fontWeight = FontWeight.Bold)
                        event.description?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineLine(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (visible) VerticalDivider(modifier = modifier) else Spacer(modifier = modifier)
}

@DevicePreviews
@Composable
fun LaunchTimelineScreenPreview(
    @PreviewParameter(TimelineLaunchPreviewParameterProvider::class) launch: LaunchItem,
) {
    SpaceXTheme {
        LaunchTimeline(timeline = launch.timeline, currentIndex = 1)
    }
}
