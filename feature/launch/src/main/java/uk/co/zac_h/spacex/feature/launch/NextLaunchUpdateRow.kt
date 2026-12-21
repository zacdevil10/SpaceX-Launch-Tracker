package uk.co.zac_h.spacex.feature.launch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import uk.co.zac_h.spacex.core.model.TooManyRequestsException
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@Composable
fun NextLaunchUpdateRow(
    update: NextLaunchUpdate,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Ticks so the age stays current while the screen is open. Previews and screenshot tests draw
    // one frame, and a clock that never stops would keep a screenshot test from going idle.
    val isPreview = LocalInspectionMode.current
    val now by produceState(System.currentTimeMillis()) {
        while (!isPreview) {
            delay(15_000.milliseconds)
            value = System.currentTimeMillis()
        }
    }
    val throttled = update.error as? TooManyRequestsException

    AnimatedVisibility(
        visible = update.fetchedAt != null &&
            (now - update.fetchedAt) > 10.minutes.inWholeMilliseconds,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp),
        ) {
            Text(
                text = when {
                    throttled != null -> throttled.time?.let { seconds ->
                        val minutes = ((seconds + 59) / 60).coerceAtLeast(1)
                        pluralStringResource(R.plurals.launches_try_again_minutes, minutes, minutes)
                    } ?: stringResource(R.string.launches_update_failed)

                    update.error != null -> stringResource(R.string.launches_update_failed)

                    else -> updatedText(update.fetchedAt, now)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                if (update.isRefreshing) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(
                                R.string.launches_refresh_description,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun updatedText(
    fetchedAt: Long?,
    now: Long,
): String {
    if (fetchedAt == null) return stringResource(R.string.launches_updated_never)
    val minutes = TimeUnit.MILLISECONDS.toMinutes((now - fetchedAt).coerceAtLeast(0)).toInt()
    val hours = minutes / 60
    val days = hours / 24
    return when {
        minutes < 1 -> stringResource(R.string.launches_updated_just_now)
        hours < 1 -> pluralStringResource(R.plurals.launches_updated_minutes_ago, minutes, minutes)
        days < 1 -> pluralStringResource(R.plurals.launches_updated_hours_ago, hours, hours)
        else -> pluralStringResource(R.plurals.launches_updated_days_ago, days, days)
    }
}

@Preview
@Composable
private fun NextLaunchUpdateRowPreview() {
    SpaceXTheme {
        NextLaunchUpdateRow(
            // Old enough for the row to show: it stays hidden for the first ten minutes.
            update = NextLaunchUpdate(fetchedAt = System.currentTimeMillis() - 900_000),
            onRefresh = {},
        )
    }
}
