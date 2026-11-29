package uk.co.zac_h.spacex.feature.launch.container.cores

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.common.Header
import uk.co.zac_h.spacex.core.common.recyclerview.RecyclerViewItem
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.LabelValue
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.launch.FirstStageItem
import uk.co.zac_h.spacex.feature.launch.LaunchItem
import uk.co.zac_h.spacex.feature.launch.R
import uk.co.zac_h.spacex.feature.launch.preview.LaunchPreviewParameterProvider

@Composable
fun LaunchCoresScreen(
    modifier: Modifier = Modifier,
    cores: List<RecyclerViewItem>
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(
            cores,
            key = {
                when (it) {
                    is Header -> it.title
                    is FirstStageItem -> it.id
                    else -> error("Invalid type: $it")
                }
            }
        ) {
            when (it) {
                is Header -> {
                    Text(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        text = it.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is FirstStageItem -> {
                    OutlinedCard(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                        ) {
                            Text(
                                text = it.serial,
                                style = MaterialTheme.typography.headlineMedium
                            )
                            HorizontalDivider(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                            )
                            if (it.launcherDetails != null || it.landingDetails != null) {
                                Text(
                                    modifier = Modifier
                                        .padding(top = 8.dp),
                                    text = buildAnnotatedString {
                                        it.launcherDetails?.let { details -> append(details) }
                                        if (it.launcherDetails != null && it.landingDetails != null) {
                                            append(" ")
                                        }
                                        it.landingDetails?.let { details -> append(details) }
                                    },
                                )
                            }
                            if (it.landingAttempt) {
                                it.landingLocationFull?.let { location ->
                                    LabelValue(
                                        modifier = Modifier
                                            .padding(top = 8.dp),
                                        label = stringResource(R.string.launch_core_landing_location_label),
                                        value = location
                                    )
                                }
                                if (it.landingType == "ASDS" || it.landingType == "RTLS") {
                                    LabelValue(
                                        modifier = Modifier
                                            .padding(top = 8.dp),
                                        label = stringResource(R.string.launch_core_landing_type_label),
                                        value = it.landingType
                                    )
                                }
                            }
                            it.previousFlight?.let { previousFlight ->
                                LabelValue(
                                    modifier = Modifier
                                        .padding(top = 8.dp),
                                    label = stringResource(R.string.launch_core_previous_flight_label),
                                    value = previousFlight.replace(" | ", "\n")
                                )
                            }
                            it.turnAroundTimeDays?.let { days ->
                                LabelValue(
                                    modifier = Modifier
                                        .padding(top = 8.dp),
                                    label = stringResource(R.string.launch_core_turnaround_label),
                                    value = pluralStringResource(
                                        R.plurals.launch_core_turnaround_days,
                                        days,
                                        days
                                    )
                                )
                            }
                            it.totalFlights?.let { flights ->
                                LabelValue(
                                    modifier = Modifier
                                        .padding(top = 8.dp),
                                    label = stringResource(R.string.launch_core_total_flights_label),
                                    value = flights.toString()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@DevicePreviews
@Composable
fun LaunchCoresScreenPreview(
    @PreviewParameter(LaunchPreviewParameterProvider::class) launch: LaunchItem
) {
    SpaceXTheme {
        LaunchCoresScreen(
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
            cores = launch.firstStage?.let { firstStageList ->
                if (firstStageList.size > 1) {
                    firstStageList.groupBy { firstStageItem ->
                        firstStageItem.type
                    }.flatMap { firstStageItem ->
                        listOf(Header(firstStageItem.key.type)) + firstStageItem.value
                    }
                } else {
                    firstStageList
                }
            } ?: emptyList()
        )
    }
}
