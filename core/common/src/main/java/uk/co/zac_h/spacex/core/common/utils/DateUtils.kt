package uk.co.zac_h.spacex.core.common.utils

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val SECOND_MILLIS = 1000
private const val MINUTE_MILLIS = 60 * SECOND_MILLIS
private const val HOUR_MILLIS = 60 * MINUTE_MILLIS

// A timestamp below this is taken to be in seconds: as milliseconds it would be before 2001.
private const val SMALLEST_MILLIS_TIMESTAMP = 1_000_000_000_000L

// How old an article can be and still show its age in minutes, in hours, and as "1d".
private const val MINUTES_AGE_LIMIT = 50 * MINUTE_MILLIS
private const val HOURS_AGE_LIMIT = 24 * HOUR_MILLIS
private const val ONE_DAY_AGE_LIMIT = 48 * HOUR_MILLIS

// Dates older than this many days are shown with their year.
private const val DAYS_SHOWN_WITHOUT_YEAR = 7

fun String.formatDate(): String {
    val date = SimpleDateFormat(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        Locale.ENGLISH,
    ).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.parse(this) ?: return this

    return SimpleDateFormat(
        "dd MMM yy - HH:mm",
        Locale.ENGLISH,
    ).apply {
        timeZone = TimeZone.getDefault()
    }.format(date)
}

fun String.formatCrewDate(): String {
    val date = SimpleDateFormat(
        "yyyy-MM-dd'T'HH:mm:ss",
        Locale.ENGLISH,
    ).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }.parse(this) ?: return this

    return SimpleDateFormat(
        "dd MMM yy",
        Locale.ENGLISH,
    ).apply {
        timeZone = TimeZone.getDefault()
    }.format(date)
}

fun String.toMillis(): Long? = SimpleDateFormat(
    "yyyy-MM-dd'T'HH:mm:ss",
    Locale.ENGLISH,
).apply {
    timeZone = TimeZone.getTimeZone("UTC")
}.parse(this)?.time

fun Long.formatDateMillisShort(
    tbd: Boolean = false,
): String = SimpleDateFormat(
    if (!tbd) "dd MMM yy - HH:mm" else "MMM yy",
    Locale.ENGLISH,
).apply {
    timeZone = TimeZone.getDefault()
}.format(Date(this * SECOND_MILLIS))

fun Long.formatDateMillisDDMMM(): String = SimpleDateFormat(
    "dd MMM",
    Locale.ENGLISH,
).apply {
    timeZone = TimeZone.getDefault()
}.format(Date(this * SECOND_MILLIS))

fun Long.formatDateMillisYYYY(): Int = SimpleDateFormat("yyyy", Locale.ENGLISH).apply {
    timeZone = TimeZone.getDefault()
}.format(Date(this * SECOND_MILLIS)).toInt()

fun String.dateStringToMillis(): Long? = try {
    SimpleDateFormat("EEE MMM dd HH:mm:ss ZZZZZ yyyy", Locale.ENGLISH).parse(this)?.time
} catch (_: ParseException) {
    0
}

fun Long.formatRange(): String =
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(this))

fun Long.convertDate(): String {
    var dateMilli = this
    if (dateMilli < SMALLEST_MILLIS_TIMESTAMP) {
        // Timestamp is in seconds
        dateMilli *= SECOND_MILLIS
    }

    val currentTime = System.currentTimeMillis()
    if (dateMilli > currentTime || dateMilli <= 0) {
        return ""
    }

    val date = Date(dateMilli)
    val currentDate = Date(currentTime)

    return getString(
        dateMilli,
        currentTime,
        date,
        currentDate,
    )
}

fun getString(
    dateMilli: Long?,
    currentTime: Long,
    date: Date,
    currentDate: Date,
): String {
    if (dateMilli == null) return ""

    val lessThanSevenDays = SimpleDateFormat("dd MMM", Locale.ENGLISH)
    val moreThanSevenDays = SimpleDateFormat("dd MMM yy", Locale.ENGLISH)

    val diff = currentTime - dateMilli
    return when {
        diff < MINUTES_AGE_LIMIT -> (diff / MINUTE_MILLIS).toString() + "m"

        diff < HOURS_AGE_LIMIT -> (diff / HOUR_MILLIS).toString() + "h"

        diff < ONE_DAY_AGE_LIMIT -> "1d"

        else -> {
            val calendar = Calendar.getInstance()
            calendar.time = date
            calendar.add(Calendar.DATE, DAYS_SHOWN_WITHOUT_YEAR)

            if (calendar.time < currentDate) {
                moreThanSevenDays.format(date)
            } else {
                lessThanSevenDays.format(date)
            }
        }
    }
}
