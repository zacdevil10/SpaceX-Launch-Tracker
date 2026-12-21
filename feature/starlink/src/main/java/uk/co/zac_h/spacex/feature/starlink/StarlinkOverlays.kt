package uk.co.zac_h.spacex.feature.starlink

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.orbit.SatelliteFix
import uk.co.zac_h.spacex.feature.starlink.globe.SatelliteFrame
import uk.co.zac_h.spacex.network.CelestrakRateLimitedException
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
internal fun StarlinkHeader(
    modifier: Modifier,
    uiState: StarlinkUiState,
    frames: StateFlow<SatelliteFrame?>,
    onRetry: () -> Unit,
) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }
    // Whole seconds only, so this recomposes once a second rather than with every frame.
    val simulatedSecond by remember(frames) {
        frames.map { it?.timeMillis?.div(1000) }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(null)

    OverlaySurface(modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.starlink_title),
                style = MaterialTheme.typography.titleMedium,
            )
            if (uiState.satelliteCount > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.starlink_satellite_count,
                        uiState.satelliteCount,
                        uiState.satelliteCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            simulatedSecond?.let { seconds ->
                Text(
                    text = stringResource(
                        R.string.starlink_simulated_time,
                        TIME_FORMAT.format(Instant.ofEpochSecond(seconds)),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            val error = (uiState.refresh as? ApiResult.Failure)?.exception
            when {
                error is CelestrakRateLimitedException && uiState.satelliteCount > 0 -> Text(
                    text = rateLimitedText(error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                error != null && uiState.satelliteCount > 0 -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.starlink_update_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.starlink_retry)) }
                }

                uiState.fetchedAt != null -> Text(
                    text = stringResource(
                        R.string.starlink_updated,
                        DateUtils.getRelativeTimeSpanString(
                            uiState.fetchedAt,
                            now.coerceAtLeast(uiState.fetchedAt),
                            DateUtils.MINUTE_IN_MILLIS,
                        ),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun SelectedSatellite(
    frames: StateFlow<SatelliteFrame?>,
    onClose: () -> Unit,
) {
    val details by remember(frames) { frames.map { it?.details } }.collectAsStateWithLifecycle(null)
    val fix = details ?: return
    OverlaySurface(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = fix.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.starlink_norad_id, fix.noradId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.starlink_close),
                    )
                }
            }
            Spacer(modifier = Modifier.size(8.dp))
            SatelliteStats(fix)
        }
    }
}

@Composable
internal fun SatelliteStats(fix: SatelliteFix) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
    ) {
        Stat(
            label = stringResource(R.string.starlink_altitude),
            value = stringResource(R.string.starlink_altitude_value, fix.position.altitudeKm),
        )
        Stat(
            label = stringResource(R.string.starlink_speed_label),
            value = stringResource(R.string.starlink_speed_value, fix.speedKmPerSecond),
        )
        Stat(
            label = stringResource(R.string.starlink_position),
            value = stringResource(
                R.string.starlink_position_value,
                fix.position.latitude,
                fix.position.longitude,
            ),
        )
    }
}

@Composable
internal fun Stat(
    label: String,
    value: String,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SpeedControls(
    speed: Int,
    isLive: Boolean,
    onSpeed: (Int) -> Unit,
    onLive: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
            SimulationClock.SPEEDS.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = speed == option,
                    onClick = { onSpeed(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, SimulationClock.SPEEDS.size),
                ) {
                    Text(stringResource(R.string.starlink_speed, option))
                }
            }
        }
        Button(onClick = onLive, enabled = !isLive) {
            Text(stringResource(R.string.starlink_live))
        }
    }
}

@Composable
internal fun EmptyState(
    modifier: Modifier,
    refresh: ApiResult<Unit>,
    onRetry: () -> Unit,
) {
    OverlaySurface(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            val error = (refresh as? ApiResult.Failure)?.exception
            if (error is CelestrakRateLimitedException) {
                // Retrying early can't work and CelesTrak blocks IPs that keep asking, so there
                // is no button.
                Text(stringResource(R.string.starlink_load_failed))
                Text(text = rateLimitedText(error), style = MaterialTheme.typography.bodyMedium)
            } else if (error != null) {
                Text(stringResource(R.string.starlink_load_failed))
                Button(onClick = onRetry) { Text(stringResource(R.string.starlink_retry)) }
            } else {
                CircularProgressIndicator()
                Text(stringResource(R.string.starlink_loading))
            }
        }
    }
}

@Composable
private fun rateLimitedText(error: CelestrakRateLimitedException): String {
    val context = LocalContext.current
    return stringResource(
        R.string.starlink_rate_limited,
        DateUtils.formatDateTime(context, error.retryAtMillis, DateUtils.FORMAT_SHOW_TIME),
    )
}

@Composable
private fun OverlaySurface(
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
        content = content,
        modifier = modifier,
    )
}

private val TIME_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm:ss").withZone(ZoneOffset.UTC)
