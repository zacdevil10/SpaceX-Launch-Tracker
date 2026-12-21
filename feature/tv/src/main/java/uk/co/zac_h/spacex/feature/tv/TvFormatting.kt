package uk.co.zac_h.spacex.feature.tv

import uk.co.zac_h.spacex.core.model.LaunchCountdown
import uk.co.zac_h.spacex.core.model.NetPrecision
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The big-screen countdown to T-0: "T-1d 02:13:04", "T-02:13:04", or "T+00:05:10" from T-0 onwards
 * (Launch Library keeps a launch upcoming until it's confirmed).
 */
internal fun countdown(
    net: Instant,
    now: Instant,
): String {
    val countdown = LaunchCountdown.between(net.toEpochMilli(), now.toEpochMilli())
    val sign = if (countdown.reached) "T+" else "T-"
    val clock = String.format(
        Locale.ENGLISH,
        "%02d:%02d:%02d",
        countdown.hours,
        countdown.minutes,
        countdown.seconds,
    )
    return if (countdown.days > 0) "$sign${countdown.days}d $clock" else "$sign$clock"
}

/**
 * When the launch is, as precisely as Launch Library knows it: "Sun 29 Nov, 04:39" in [zone] for
 * an exact time, or "December 2026" or "Q1 2027" when the NET is a placeholder. Coarse NETs are
 * read in UTC, where Launch Library stores them as midnight, so a local zone can't move them a
 * day.
 */
internal fun launchTime(
    net: Instant,
    precision: NetPrecision?,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    val utc = net.atZone(ZoneOffset.UTC)
    fun pattern(p: String) = DateTimeFormatter.ofPattern(p, locale)
    return when (precision) {
        null, NetPrecision.SECOND, NetPrecision.MINUTE, NetPrecision.HOUR ->
            pattern("EEE d MMM, HH:mm").format(net.atZone(zone))

        NetPrecision.MORNING -> "${pattern("EEE d MMM").format(utc)}, morning"

        NetPrecision.AFTERNOON -> "${pattern("EEE d MMM").format(utc)}, afternoon"

        NetPrecision.DAY -> pattern("EEE d MMM").format(utc)

        NetPrecision.WEEK -> "Week of ${pattern("d MMM").format(utc)}"

        NetPrecision.MONTH -> pattern("MMMM yyyy").format(utc)

        // Listed one by one rather than as an else, so a new precision still fails to compile
        // here until it is given a format.
        NetPrecision.QUARTER_1, NetPrecision.QUARTER_2, NetPrecision.QUARTER_3,
        NetPrecision.QUARTER_4, NetPrecision.HALF_1, NetPrecision.HALF_2, NetPrecision.YEAR,
        NetPrecision.FISCAL_YEAR, NetPrecision.DECADE,
        -> partOfYear(precision, utc.year)
    }
}

/** A NET that only names part of a year or longer: "Q1 2027", "H2 2027", "2027" or "2020s". */
private fun partOfYear(
    precision: NetPrecision,
    year: Int,
): String = when (precision) {
    NetPrecision.QUARTER_1 -> "Q1 $year"
    NetPrecision.QUARTER_2 -> "Q2 $year"
    NetPrecision.QUARTER_3 -> "Q3 $year"
    NetPrecision.QUARTER_4 -> "Q4 $year"
    NetPrecision.HALF_1 -> "H1 $year"
    NetPrecision.HALF_2 -> "H2 $year"
    NetPrecision.YEAR -> "$year"
    NetPrecision.FISCAL_YEAR -> "FY $year"
    NetPrecision.DECADE -> "${year / YEARS_IN_DECADE * YEARS_IN_DECADE}s"
    else -> error("$precision is finer than part of a year")
}

private const val YEARS_IN_DECADE = 10
