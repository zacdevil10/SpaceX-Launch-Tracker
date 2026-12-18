package uk.co.zac_h.spacex.feature.widget

import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.LaunchCountdown
import uk.co.zac_h.spacex.core.model.NetPrecision
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the next launch widget shows. Worked out in plain Kotlin so it can be tested on the JVM. */
sealed interface NextLaunchWidgetState {

    /** No launches are stored yet, for example before the app has first been opened. */
    data object NoLaunch : NextLaunchWidgetState

    data class NextLaunch(
        val id: String,
        val name: String,
        val rocket: String?,
        val site: String?,
        /**
         * When it launches, such as "Thu 3 Dec, 14:20" or "NET Dec 2026", or null when Launch
         * Library has no date yet. The widget shows its own text for that from its resources.
         */
        val date: String?,
        val countdown: WidgetCountdown,
    ) : NextLaunchWidgetState
}

/**
 * The widget's countdown. A home screen widget can't redraw every second, so what it shows depends
 * on how far away the launch is.
 */
sealed interface WidgetCountdown {

    /** The launch has no exact time yet, so there is nothing to count down to. */
    data object None : WidgetCountdown

    /** More than a day away: text such as "T-2d 4h", redrawn when the hour changes. */
    data class Label(
        val text: String,
    ) : WidgetCountdown

    /** Within a day: the system counts down to [netEpochMillis] every second by itself. */
    data class Ticking(
        val netEpochMillis: Long,
    ) : WidgetCountdown

    /**
     * From T-0 until the stored launches move on: the launch's status, such as "In Flight", or
     * null when Launch Library gave none.
     */
    data class Status(
        val name: String?,
    ) : WidgetCountdown
}

/**
 * The widget's state for the stored upcoming [launches], soonest first, as seen at [nowEpochMillis].
 * It shows the first one, which is the launch at the top of the app's list.
 */
fun nextLaunchWidgetState(
    launches: List<Launch>,
    nowEpochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): NextLaunchWidgetState {
    val launch = launches.firstOrNull() ?: return NextLaunchWidgetState.NoLaunch
    return NextLaunchWidgetState.NextLaunch(
        id = launch.id,
        name = launch.name,
        rocket = launch.rocket?.takeIf { it.isNotBlank() },
        site = launch.pad?.name?.takeIf { it.isNotBlank() },
        date = widgetDate(launch, zone),
        countdown = widgetCountdown(launch, nowEpochMillis),
    )
}

internal fun widgetCountdown(
    launch: Launch,
    nowEpochMillis: Long,
): WidgetCountdown {
    val net = launch.net?.takeIf { launch.hasExactNet } ?: return WidgetCountdown.None
    val countdown = LaunchCountdown.between(net.toEpochMilli(), nowEpochMillis)
    return when {
        countdown.reached -> WidgetCountdown.Status(launch.status.name?.takeIf { it.isNotBlank() })
        countdown.days > 0 -> WidgetCountdown.Label("T-${countdown.days}d ${countdown.hours}h")
        else -> WidgetCountdown.Ticking(net.toEpochMilli())
    }
}

/**
 * How long until the widget's text goes out of date, in milliseconds, or null when it only changes
 * with new data. More than a day out that is the next change of hour in "T-2d 4h"; within a day
 * the system does the counting, so it is T-0, when the countdown gives way to the status.
 */
fun nextRedrawDelayMillis(
    launches: List<Launch>,
    nowEpochMillis: Long,
): Long? {
    val net = launches.firstOrNull()?.takeIf { it.hasExactNet }?.net ?: return null
    val left = net.toEpochMilli() - nowEpochMillis
    return when {
        left <= 0 -> null

        left < DAY_MILLIS -> left

        // Just past the hour boundary, so the redraw sees the new hour.
        else -> left % HOUR_MILLIS + REDRAW_MARGIN_MILLIS
    }
}

/**
 * The launch time as precisely as Launch Library knows it. An exact time is shown in [zone]. A
 * rougher one is read in UTC, where Launch Library stores it as midnight, and marked "NET" (no
 * earlier than) so a placeholder is never read as a real date.
 */
internal fun widgetDate(
    launch: Launch,
    zone: ZoneId,
): String? {
    val net = launch.net
    return when {
        net == null -> null
        launch.hasExactNet -> EXACT.format(net.atZone(zone))
        else -> roughDate(launch, net)
    }
}

private fun roughDate(
    launch: Launch,
    net: Instant,
): String {
    val utc = net.atZone(ZoneOffset.UTC)
    return when (launch.netPrecision) {
        NetPrecision.MORNING, NetPrecision.AFTERNOON, NetPrecision.DAY, NetPrecision.WEEK ->
            "NET ${DAY.format(utc)}"

        NetPrecision.MONTH -> "NET ${MONTH.format(utc)}"

        else -> "NET ${utc.year}"
    }
}

private const val HOUR_MILLIS = 3_600_000L
private const val DAY_MILLIS = 24 * HOUR_MILLIS
private const val REDRAW_MARGIN_MILLIS = 1_000L

private val EXACT = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.ENGLISH)
private val DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
private val MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
