package uk.co.zac_h.spacex.feature.launch

import uk.co.zac_h.spacex.core.model.NetPrecision
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * A launch's NET as precisely as Launch Library knows it: "29 Nov 26 - 04:39" for an exact time,
 * but "Dec 2026" or "Q1 2027" when the NET is only a placeholder for a month or quarter.
 *
 * Exact times are shown in [zone]. Coarser NETs are read in UTC, since Launch Library stores them
 * as midnight UTC and a local zone could move them into the previous day, month or year.
 */
internal fun formatNet(
    net: Instant,
    precision: NetPrecision?,
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val utc = net.atZone(ZoneOffset.UTC)
    return when (precision) {
        null, NetPrecision.SECOND, NetPrecision.MINUTE, NetPrecision.HOUR ->
            EXACT.format(net.atZone(zone))

        NetPrecision.MORNING -> "${DAY.format(utc)} (morning)"

        NetPrecision.AFTERNOON -> "${DAY.format(utc)} (afternoon)"

        NetPrecision.DAY -> DAY.format(utc)

        NetPrecision.WEEK ->
            "Week of ${DAY.format(utc.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)))}"

        NetPrecision.MONTH -> MONTH.format(utc)

        NetPrecision.QUARTER_1, NetPrecision.QUARTER_2, NetPrecision.QUARTER_3,
        NetPrecision.QUARTER_4, NetPrecision.HALF_1, NetPrecision.HALF_2, NetPrecision.YEAR,
        NetPrecision.FISCAL_YEAR, NetPrecision.DECADE,
        -> formatYearNet(utc.year, precision)
    }
}

/** A NET no more precise than part of a [year], such as "Q1 2027", "FY 2027" or "2030s". */
private fun formatYearNet(
    year: Int,
    precision: NetPrecision,
): String = when (precision) {
    NetPrecision.QUARTER_1 -> "Q1 $year"
    NetPrecision.QUARTER_2 -> "Q2 $year"
    NetPrecision.QUARTER_3 -> "Q3 $year"
    NetPrecision.QUARTER_4 -> "Q4 $year"
    NetPrecision.HALF_1 -> "H1 $year"
    NetPrecision.HALF_2 -> "H2 $year"
    NetPrecision.FISCAL_YEAR -> "FY $year"
    NetPrecision.DECADE -> "${year / YEARS_IN_DECADE * YEARS_IN_DECADE}s"
    else -> "$year"
}

/** Time from T-0 as a countdown clock reads it, such as "T-38:00", "T+2:28" or "T-1:05:00". */
internal fun formatRelativeTime(time: Duration): String {
    val sign = if (time.isNegative) "T-" else "T+"
    // Duration's toMinutesPart and toSecondsPart need API 31, so split the seconds by hand.
    val total = time.abs().seconds
    val hours = total / 3600
    val minutes = total % 3600 / 60
    val seconds = total % 60
    return if (hours > 0) {
        String.format(Locale.ENGLISH, "%s%d:%02d:%02d", sign, hours, minutes, seconds)
    } else {
        String.format(Locale.ENGLISH, "%s%d:%02d", sign, minutes, seconds)
    }
}

/**
 * The launch window in [zone], such as "04:39 - 08:39", with dates when it crosses midnight, or
 * null when it is instantaneous (start and end are the same).
 */
internal fun formatWindow(
    start: Long,
    end: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): String? {
    if (end <= start) return null
    val from = Instant.ofEpochMilli(start).atZone(zone)
    val to = Instant.ofEpochMilli(end).atZone(zone)
    val format = if (from.toLocalDate() == to.toLocalDate()) TIME else DAY_TIME
    return "${format.format(from)} - ${format.format(to)}"
}

/** The month a search of stored launches reaches back to, such as "March 2024", in [zone]. */
internal fun formatSearchCoverage(
    oldest: Instant,
    zone: ZoneId = ZoneId.systemDefault(),
): String = FULL_MONTH.format(oldest.atZone(zone))

private const val YEARS_IN_DECADE = 10

private val EXACT = DateTimeFormatter.ofPattern("dd MMM yy - HH:mm", Locale.ENGLISH)
private val DAY = DateTimeFormatter.ofPattern("dd MMM yy", Locale.ENGLISH)
private val MONTH = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
private val TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val DAY_TIME = DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale.ENGLISH)
private val FULL_MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
