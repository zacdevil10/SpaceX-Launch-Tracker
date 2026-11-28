package uk.co.zac_h.spacex.core.notifications

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A notification's title and text. */
data class AlertText(val title: String, val body: String)

/**
 * Writes the notification for [alert] in the phone's time zone and clock format, so the Worker
 * never has to know either. [now] decides whether a date reads as today or tomorrow.
 */
fun alertText(
    alert: LaunchAlert,
    zone: ZoneId,
    is24Hour: Boolean,
    locale: Locale,
    now: Instant,
): AlertText {
    val format = AlertTimeFormat(zone, is24Hour, locale, now)
    return when (alert.type) {
        AlertType.REMINDER -> AlertText(
            title = "${alert.mission} launches in an hour",
            body = "${alert.rocket ?: alert.mission} lifts off at ${format.time(alert.net)}",
        )

        AlertType.SCRUB -> AlertText(
            title = "${alert.mission} scrubbed",
            body = "Next attempt ${format.dateTime(alert.net)}",
        )

        AlertType.NEW_DATE -> AlertText(
            title = "${alert.mission} has a new date",
            body = "Now ${format.dateTime(alert.net)}, was ${format.dateTime(alert.oldNet ?: alert.net)}",
        )
    }
}

private class AlertTimeFormat(
    private val zone: ZoneId,
    is24Hour: Boolean,
    locale: Locale,
    now: Instant,
) {
    private val today: LocalDate = now.atZone(zone).toLocalDate()
    private val timeFormat = DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale)
    private val dateFormat = DateTimeFormatter.ofPattern("EEE d MMM", locale)

    fun time(instant: Instant): String = timeFormat.format(instant.atZone(zone))

    /** "today at 04:15", "tomorrow at 04:15" or "Mon 7 Dec at 04:15". */
    fun dateTime(instant: Instant): String {
        val date = instant.atZone(zone).toLocalDate()
        val day = when (date) {
            today -> "today"
            today.plusDays(1) -> "tomorrow"
            else -> dateFormat.format(date)
        }
        return "$day at ${time(instant)}"
    }
}
