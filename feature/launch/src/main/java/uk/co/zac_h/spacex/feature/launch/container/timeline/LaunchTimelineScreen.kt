package uk.co.zac_h.spacex.feature.launch.container.timeline

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
            if (index > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = event.time,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.width(96.dp),
                )
                Column {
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

@DevicePreviews
@Composable
fun LaunchTimelineScreenPreview(
    @PreviewParameter(TimelineLaunchPreviewParameterProvider::class) launch: LaunchItem,
) {
    SpaceXTheme {
        LaunchTimelineScreen(timeline = launch.timeline)
    }
}
