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
import uk.co.zac_h.spacex.feature.launch.formatWindow

/**
 * The launch window and weather forecast for an upcoming launch. Shows only what Launch Library
 * has: a window without a forecast, or a forecast without a window.
 */
@Composable
fun LaunchDetailsWindow(
    modifier: Modifier = Modifier,
    windowStart: Long? = null,
    windowEnd: Long? = null,
    weatherProbability: Int? = null,
    weatherConcerns: String? = null,
) {
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = stringResource(id = R.string.launch_window_label),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            if (windowStart != null && windowEnd != null) {
                LabelValue(
                    label = stringResource(id = R.string.launch_window_time_label),
                    value = formatWindow(windowStart, windowEnd)
                        ?: stringResource(id = R.string.launch_window_instantaneous),
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            weatherProbability?.let {
                LabelValue(
                    label = stringResource(id = R.string.launch_weather_label),
                    value = stringResource(id = R.string.launch_weather_probability, it),
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            weatherConcerns?.let {
                LabelValue(
                    label = stringResource(id = R.string.launch_weather_concerns_label),
                    value = it,
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
fun LaunchDetailsWindowPreview() {
    SpaceXTheme {
        LaunchDetailsWindow(
            windowStart = 1_795_927_140_000,
            windowEnd = 1_795_941_540_000,
            weatherProbability = 70,
            weatherConcerns = "Cumulus Clouds, Flight Through Precipitation",
        )
    }
}
