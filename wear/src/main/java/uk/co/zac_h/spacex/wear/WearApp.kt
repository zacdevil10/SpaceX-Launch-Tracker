package uk.co.zac_h.spacex.wear

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.tooling.preview.devices.WearDevices
import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The watch app: the next launch the phone sent, or a prompt to open the phone app until it has
 * sent one. The upcoming list, tile and complication follow in later PRs.
 */
@Composable
fun WearApp(nextLaunch: WearLaunch?) {
    MaterialTheme {
        AppScaffold {
            ScreenScaffold {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.next_launch_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (nextLaunch == null) {
                        Text(
                            text = stringResource(R.string.waiting_for_phone),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        NextLaunch(nextLaunch)
                    }
                }
            }
        }
    }
}

@Composable
private fun NextLaunch(launch: WearLaunch) {
    Text(
        text = launch.name,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    launch.rocket?.let {
        Text(text = it, style = MaterialTheme.typography.bodyMedium)
    }
    Text(
        text = launch.netEpochMillis?.let(::formatNet) ?: stringResource(R.string.time_tbd),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private val netFormatter = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.getDefault())

private fun formatNet(epochMillis: Long): String =
    netFormatter.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
private fun WaitingPreview() {
    WearApp(nextLaunch = null)
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
private fun NextLaunchPreview() {
    WearApp(
        nextLaunch = WearLaunch(
            id = "preview",
            name = "Starlink Group 10-12",
            netEpochMillis = 1_796_000_000_000,
            status = "Go",
            rocket = "Falcon 9",
            pad = "SLC-40",
            webcastLive = false
        )
    )
}
