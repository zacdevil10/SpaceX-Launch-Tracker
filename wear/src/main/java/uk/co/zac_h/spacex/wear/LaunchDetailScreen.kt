package uk.co.zac_h.spacex.wear

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.tooling.preview.devices.WearDevices
import uk.co.zac_h.spacex.core.wearsync.WearLaunch

/** One launch's details, or a short note if it is no longer in the phone's upcoming list. */
@Composable
fun LaunchDetailScreen(
    launch: WearLaunch?,
    nowEpochMillis: Long,
) {
    val listState = rememberScalingLazyListState()
    ScreenScaffold(scrollState = listState) {
        ScalingLazyColumn(modifier = Modifier.fillMaxSize(), state = listState) {
            if (launch == null) {
                item {
                    Text(
                        text = stringResource(R.string.launch_not_found),
                        textAlign = TextAlign.Center,
                    )
                }
                return@ScalingLazyColumn
            }
            item {
                ListHeader {
                    Text(text = launch.name, textAlign = TextAlign.Center)
                }
            }
            launch.netEpochMillis?.let { net ->
                item {
                    Text(
                        text = countdown(net, nowEpochMillis),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            item {
                Detail(
                    label = stringResource(R.string.time_label),
                    value = launch.netEpochMillis?.let { formatNet(it) }
                        ?: stringResource(R.string.time_tbd),
                )
            }
            launch.status?.let { item { Detail(stringResource(R.string.status_label), it) } }
            launch.rocket?.let { item { Detail(stringResource(R.string.rocket_label), it) } }
            launch.pad?.let { item { Detail(stringResource(R.string.pad_label), it) } }
            if (launch.webcastLive) {
                item {
                    Text(
                        text = stringResource(R.string.webcast_live),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun Detail(
    label: String,
    value: String,
) {
    Text(
        modifier = Modifier.fillMaxWidth(),
        text = "$label\n$value",
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}

@Preview(device = WearDevices.SMALL_ROUND, showSystemUi = true)
@Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
@Composable
private fun LaunchDetailPreview() {
    WearPreviewScaffold {
        LaunchDetailScreen(launch = previewLaunches.first(), nowEpochMillis = 1_795_900_000_000)
    }
}
