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
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.datasource.LoremIpsum
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.ui.ComponentPreviews
import uk.co.zac_h.spacex.core.ui.LabelValue
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.launch.R

@Composable
fun LaunchDetailsMission(
    modifier: Modifier = Modifier,
    description: String? = null,
    type: String? = null,
    orbit: String? = null,
) {
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = stringResource(id = R.string.mission_label),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            description?.let {
                Text(text = it, modifier = Modifier.padding(bottom = 8.dp))
            }
            type?.let {
                LabelValue(
                    label = stringResource(R.string.launch_mission_type_label),
                    value = it,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            orbit?.let {
                LabelValue(label = stringResource(R.string.launch_mission_orbit_label), value = it)
            }
        }
    }
}

@ComponentPreviews
@Composable
fun LaunchDetailsMissionPreview(@PreviewParameter(LoremIpsum::class) text: String) {
    SpaceXTheme {
        LaunchDetailsMission(
            description = text.split("\n\n").first(),
            type = "Government",
            orbit = "Elliptical Orbit",
        )
    }
}
