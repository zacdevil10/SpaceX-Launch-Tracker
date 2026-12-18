package uk.co.zac_h.spacex.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.tooling.preview.devices.WearDevices
import uk.co.zac_h.spacex.core.wearsync.WearLaunch

@Composable
fun LaunchListScreen(
    uiState: WearLaunchesUiState,
    nowEpochMillis: Long,
    onLaunchClick: (WearLaunch) -> Unit,
) {
    when (uiState) {
        WearLaunchesUiState.Loading -> ScreenScaffold {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize(),
            ) {
                CircularProgressIndicator()
            }
        }

        WearLaunchesUiState.WaitingForPhone ->
            MessageScreen(stringResource(R.string.waiting_for_phone))

        is WearLaunchesUiState.Loaded -> if (uiState.launches.isEmpty()) {
            MessageScreen(stringResource(R.string.no_upcoming_launches))
        } else {
            LaunchList(uiState.launches, nowEpochMillis, onLaunchClick)
        }
    }
}

@Composable
private fun LaunchList(
    launches: List<WearLaunch>,
    nowEpochMillis: Long,
    onLaunchClick: (WearLaunch) -> Unit,
) {
    val listState = rememberScalingLazyListState()
    ScreenScaffold(scrollState = listState) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                ListHeader {
                    Text(text = stringResource(R.string.upcoming_label))
                }
            }
            items(launches, key = { it.id }) { launch ->
                LaunchCard(launch, nowEpochMillis, onClick = { onLaunchClick(launch) })
            }
        }
    }
}

@Composable
private fun LaunchCard(
    launch: WearLaunch,
    nowEpochMillis: Long,
    onClick: () -> Unit,
) {
    val net = launch.netEpochMillis
    val time: (@Composable () -> Unit)? = if (net != null) {
        { Text(text = countdown(net, nowEpochMillis)) }
    } else {
        null
    }
    TitleCard(
        onClick = onClick,
        title = {
            Text(text = launch.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
        },
        time = time,
        subtitle = {
            Text(
                text = listOfNotNull(
                    launch.rocket,
                    net?.let { formatNet(it) } ?: stringResource(R.string.time_tbd),
                ).joinToString(" · "),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun MessageScreen(message: String) {
    ScreenScaffold {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.next_launch_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

internal val previewLaunches = listOf(
    WearLaunch(
        id = "1",
        name = "Starlink Group 10-12",
        netEpochMillis = 1_796_000_000_000,
        status = "Go",
        rocket = "Falcon 9",
        pad = "Space Launch Complex 40",
        webcastLive = false,
    ),
    WearLaunch(
        id = "2",
        name = "Crew-12",
        netEpochMillis = 1_796_300_000_000,
        status = "Go",
        rocket = "Falcon 9",
        pad = "Launch Complex 39A",
        webcastLive = false,
    ),
    WearLaunch(id = "3", name = "Starship Flight 12", status = "TBD", rocket = "Starship"),
)

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
private fun LaunchListPreview() {
    WearPreviewScaffold {
        LaunchListScreen(
            uiState = WearLaunchesUiState.Loaded(previewLaunches),
            nowEpochMillis = 1_795_900_000_000,
            onLaunchClick = {},
        )
    }
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Composable
private fun WaitingPreview() {
    WearPreviewScaffold {
        LaunchListScreen(WearLaunchesUiState.WaitingForPhone, 0, onLaunchClick = {})
    }
}
