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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.launch.LaunchItem
import uk.co.zac_h.spacex.feature.launch.TimelineItem
import uk.co.zac_h.spacex.feature.launch.preview.TimelineLaunchPreviewParameterProvider

/** A launch's countdown and flight events in order, such as "T-38:00  GO for Prop Load". */
@Composable
fun LaunchTimelineScreen(
    modifier: Modifier = Modifier,
    timeline: List<TimelineItem>,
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
                                color = MaterialTheme.colorScheme.primary,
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
        LaunchTimelineScreen(timeline = launch.timeline)
    }
}
