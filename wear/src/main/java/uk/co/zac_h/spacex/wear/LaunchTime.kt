package uk.co.zac_h.spacex.wear

import uk.co.zac_h.spacex.core.model.LaunchCountdown
import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** How long after a launch's time the tile keeps showing it before moving on to the next one. */
private const val TILE_MOVES_ON_AFTER_MILLIS = 60_000L

/**
 * A short countdown to [netEpochMillis] for a watch face sized label: "T-2d 4h", "T-3h 12m",
 * "T-45m", or "Due" once the time has passed (Launch Library keeps a slipping launch upcoming).
 */
fun countdown(
    netEpochMillis: Long,
    nowEpochMillis: Long,
): String {
    val countdown = LaunchCountdown.between(netEpochMillis, nowEpochMillis)
    // Round the last partial minute up, so "T-1m" shows until the time arrives.
    val minutesRoundedUp = maxOf(1, countdown.minutes + if (countdown.seconds > 0) 1 else 0)
    return when {
        countdown.reached -> "Due"
        countdown.days > 0 -> "T-${countdown.days}d ${countdown.hours}h"
        countdown.hours > 0 -> "T-${countdown.hours}h ${countdown.minutes}m"
        else -> "T-${minutesRoundedUp}m"
    }
}

/** The launch time in [zone], such as "Sun 29 Nov, 04:39". */
fun formatNet(
    netEpochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", locale)
    .format(Instant.ofEpochMilli(netEpochMillis).atZone(zone))

/** The launch day in [zone], such as "Sun 29 Nov". */
fun formatLaunchDay(
    netEpochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = DateTimeFormatter.ofPattern("EEE d MMM", locale)
    .format(Instant.ofEpochMilli(netEpochMillis).atZone(zone))

/** The launch time of day in [zone], such as "04:39". */
fun formatLaunchClock(
    netEpochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String = DateTimeFormatter.ofPattern("HH:mm", locale)
    .format(Instant.ofEpochMilli(netEpochMillis).atZone(zone))

/**
 * How long the tile stays valid when it shows [launch]: until a minute after its time, when the
 * tile should move on to the next launch. 0 means no timed refresh, only when the phone sends data.
 */
fun tileFreshnessMillis(
    launch: WearLaunch?,
    nowEpochMillis: Long,
): Long {
    val net = launch?.netEpochMillis ?: return 0
    return if (net > nowEpochMillis) net - nowEpochMillis + TILE_MOVES_ON_AFTER_MILLIS else 0
}

/**
 * The launch to show on the tile and complication: the first one whose time hasn't passed, or has
 * no time yet. Launch Library keeps a slipping launch upcoming after its time, so skip those
 * unless nothing else is left.
 */
fun nextLaunch(
    launches: List<WearLaunch>,
    nowEpochMillis: Long,
): WearLaunch? = launches.firstOrNull { (it.netEpochMillis ?: Long.MAX_VALUE) > nowEpochMillis }
    ?: launches.firstOrNull()
