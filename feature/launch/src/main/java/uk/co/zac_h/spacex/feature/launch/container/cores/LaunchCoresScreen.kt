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
import uk.co.zac_h.spacex.core.common.ListItem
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
    cores: List<ListItem>,
) {
    LazyColumn(
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = modifier,
    ) {
        items(
            cores,
            key = {
                when (it) {
                    is Header -> it.title
                    is FirstStageItem -> it.id
                    else -> error("Invalid type: $it")
                }
            },
        ) {
            when (it) {
                is Header -> {
                    Text(
                        text = it.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                is FirstStageItem -> FirstStageCard(core = it)
            }
        }
    }
}

@Composable
private fun FirstStageCard(core: FirstStageItem) {
    OutlinedCard(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp),
        ) {
            Text(
                text = core.serial,
                style = MaterialTheme.typography.headlineMedium,
            )
            HorizontalDivider(
                modifier = Modifier
                    .padding(top = 8.dp),
            )
            if (core.launcherDetails != null || core.landingDetails != null) {
                Text(
                    text = buildAnnotatedString {
                        core.launcherDetails?.let { details -> append(details) }
                        if (core.launcherDetails != null && core.landingDetails != null) {
                            append(" ")
                        }
                        core.landingDetails?.let { details -> append(details) }
                    },
                    modifier = Modifier
                        .padding(top = 8.dp),
                )
            }
            if (core.landingAttempt) {
                FirstStageLanding(core = core)
            }
            core.previousFlight?.let { previousFlight ->
                LabelValue(
                    label = stringResource(R.string.core_previous_flight),
                    value = previousFlight.replace(" | ", "\n"),
                    modifier = Modifier
                        .padding(top = 8.dp),
                )
            }
            core.turnAroundTimeDays?.let { days ->
                LabelValue(
                    label = stringResource(R.string.core_turnaround),
                    value = pluralStringResource(
                        R.plurals.core_turnaround_days,
                        days,
                        days,
                    ),
                    modifier = Modifier
                        .padding(top = 8.dp),
                )
            }
            core.totalFlights?.let { flights ->
                LabelValue(
                    label = stringResource(R.string.core_total_flights),
                    value = flights.toString(),
                    modifier = Modifier
                        .padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun FirstStageLanding(core: FirstStageItem) {
    core.landingLocationFull?.let { location ->
        LabelValue(
            label = stringResource(R.string.core_landing_location),
            value = location,
            modifier = Modifier
                .padding(top = 8.dp),
        )
    }
    if (core.landingType == "ASDS" || core.landingType == "RTLS") {
        LabelValue(
            label = stringResource(R.string.core_landing_type),
            value = core.landingType,
            modifier = Modifier
                .padding(top = 8.dp),
        )
    }
}

@DevicePreviews
@Composable
fun LaunchCoresScreenPreview(
    @PreviewParameter(LaunchPreviewParameterProvider::class) launch: LaunchItem,
) {
    SpaceXTheme {
        LaunchCoresScreen(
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
            } ?: emptyList(),
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        )
    }
}
