package uk.co.zac_h.spacex.core.notifications

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A notification's title and text. */
data class AlertText(
    val title: String,
    val body: String,
)

/**
 * The words of a launch alert. They live in string resources, behind this interface so that
 * [alertText] stays plain Kotlin that tests run on the JVM. [ResourceAlertStrings] is the app's.
 */
interface AlertStrings {
    fun reminderTitle(mission: String): String
    fun reminderBody(
        rocket: String,
        time: String,
    ): String
    fun scrubTitle(mission: String): String
    fun scrubBody(next: String): String
    fun newDateTitle(mission: String): String
    fun newDateBody(
        now: String,
        was: String,
    ): String
    fun today(time: String): String
    fun tomorrow(time: String): String
    fun onDate(
        date: String,
        time: String,
    ): String
}

/**
 * Writes the notification for [alert] in the phone's time zone and clock format, so the Worker
 * never has to know either. [now] decides whether a date reads as today or tomorrow.
 */
fun alertText(
    alert: LaunchAlert,
    strings: AlertStrings,
    zone: ZoneId,
    is24Hour: Boolean,
    locale: Locale,
    now: Instant,
): AlertText {
    val format = AlertTimeFormat(strings, zone, is24Hour, locale, now)
    return when (alert.type) {
        AlertType.REMINDER -> AlertText(
            title = strings.reminderTitle(alert.mission),
            body = strings.reminderBody(alert.rocket ?: alert.mission, format.time(alert.net)),
        )

        AlertType.SCRUB -> AlertText(
            title = strings.scrubTitle(alert.mission),
            body = strings.scrubBody(format.dateTime(alert.net)),
        )

        AlertType.NEW_DATE -> AlertText(
            title = strings.newDateTitle(alert.mission),
            body = strings.newDateBody(
                format.dateTime(alert.net),
                format.dateTime(alert.oldNet ?: alert.net),
            ),
        )
    }
}

private class AlertTimeFormat(
    private val strings: AlertStrings,
    private val zone: ZoneId,
    is24Hour: Boolean,
    locale: Locale,
    now: Instant,
) {
    private val today: LocalDate = now.atZone(zone).toLocalDate()
    private val timeFormat =
        DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale)
    private val dateFormat = DateTimeFormatter.ofPattern("EEE d MMM", locale)

    fun time(instant: Instant): String = timeFormat.format(instant.atZone(zone))

    /** "today at 04:15", "tomorrow at 04:15" or "Mon 7 Dec at 04:15". */
    fun dateTime(instant: Instant): String {
        val date = instant.atZone(zone).toLocalDate()
        val time = time(instant)
        return when (date) {
            today -> strings.today(time)
            today.plusDays(1) -> strings.tomorrow(time)
            else -> strings.onDate(dateFormat.format(date), time)
        }
    }
}
