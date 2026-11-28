package uk.co.zac_h.spacex.wear

import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * A short countdown to [netEpochMillis] for a watch face sized label: "T-2d 4h", "T-3h 12m",
 * "T-45m", or "Due" once the time has passed (Launch Library keeps a slipping launch upcoming).
 */
fun countdown(netEpochMillis: Long, nowEpochMillis: Long): String {
    val left: Duration = (netEpochMillis - nowEpochMillis).milliseconds
    if (left <= Duration.ZERO) return "Due"
    return left.toComponents { days, hours, minutes, _, _ ->
        when {
            days > 0 -> "T-${days}d ${hours}h"
            hours > 0 -> "T-${hours}h ${minutes}m"
            // Round the last partial minute up, so "T-1m" shows until the time arrives.
            else -> "T-${maxOf(1, minutes + if (left.inWholeSeconds % 60 > 0) 1 else 0)}m"
        }
    }
}

/** The launch time in [zone], such as "Sun 29 Nov, 04:39". */
fun formatNet(
    netEpochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", locale)
    .format(Instant.ofEpochMilli(netEpochMillis).atZone(zone))

/** The launch day in [zone], such as "Sun 29 Nov". */
fun formatLaunchDay(
    netEpochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String = DateTimeFormatter.ofPattern("EEE d MMM", locale)
    .format(Instant.ofEpochMilli(netEpochMillis).atZone(zone))

/** The launch time of day in [zone], such as "04:39". */
fun formatLaunchClock(
    netEpochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String = DateTimeFormatter.ofPattern("HH:mm", locale)
    .format(Instant.ofEpochMilli(netEpochMillis).atZone(zone))

/**
 * How long the tile stays valid when it shows [launch]: until a minute after its time, when the
 * tile should move on to the next launch. 0 means no timed refresh, only when the phone sends data.
 */
fun tileFreshnessMillis(launch: WearLaunch?, nowEpochMillis: Long): Long {
    val net = launch?.netEpochMillis ?: return 0
    return if (net > nowEpochMillis) net - nowEpochMillis + 60_000 else 0
}

/**
 * The launch to show on the tile and complication: the first one whose time hasn't passed, or has
 * no time yet. Launch Library keeps a slipping launch upcoming after its time, so skip those
 * unless nothing else is left.
 */
fun nextLaunch(
    launches: List<WearLaunch>,
    nowEpochMillis: Long
): WearLaunch? =
    launches.firstOrNull { (it.netEpochMillis ?: Long.MAX_VALUE) > nowEpochMillis }
        ?: launches.firstOrNull()
