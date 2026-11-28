package uk.co.zac_h.spacex.feature.launch.container.details

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.ui.ComponentPreviews
import uk.co.zac_h.spacex.core.ui.LabelValue
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.launch.R
import uk.co.zac_h.spacex.feature.launch.TimelineItem

/** The countdown and flight events in order, such as "T-38:00  GO for Prop Load". */
@Composable
fun LaunchDetailsTimeline(
    modifier: Modifier = Modifier,
    timeline: List<TimelineItem>
) {
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                modifier = Modifier.padding(bottom = 8.dp),
                text = stringResource(id = R.string.launch_timeline_label),
                fontWeight = FontWeight.Bold
            )
            timeline.forEachIndexed { index, event ->
                LabelValue(
                    modifier = Modifier.padding(top = if (index > 0) 4.dp else 0.dp),
                    label = event.time,
                    value = event.name
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
fun LaunchDetailsTimelinePreview() {
    SpaceXTheme {
        LaunchDetailsTimeline(
            timeline = listOf(
                TimelineItem("GO for Prop Load", null, "T-38:00"),
                TimelineItem("Liftoff", null, "T+0:00"),
                TimelineItem("MECO", null, "T+2:28")
            )
        )
    }
}
