package uk.co.zac_h.spacex.core.model

import java.time.LocalTime

/**
 * The hours each day when launch alerts arrive silently. Times are minutes after midnight in the
 * phone's own time zone.
 */
data class QuietHours(
    val enabled: Boolean = false,
    val startMinutes: Int = DEFAULT_START,
    val endMinutes: Int = DEFAULT_END,
) {
    val start: LocalTime get() = toTime(startMinutes)
    val end: LocalTime get() = toTime(endMinutes)

    /**
     * True when [time] falls in the quiet window. The window starts at [start] and stops just
     * before [end], and runs past midnight when it starts later than it ends. The same start and
     * end is an empty window, so alerts are never silenced by accident.
     */
    fun isQuietAt(time: LocalTime): Boolean {
        if (!enabled) return false
        val minute = time.hour * MINUTES_PER_HOUR + time.minute
        val from = startMinutes.coerceIn(0, LAST_MINUTE)
        val until = endMinutes.coerceIn(0, LAST_MINUTE)
        return when {
            from == until -> false
            from < until -> minute in from until until
            else -> minute >= from || minute < until
        }
    }

    companion object {
        private const val MINUTES_PER_HOUR = 60
        private const val SECONDS_PER_MINUTE = 60L
        const val DEFAULT_START = 23 * MINUTES_PER_HOUR
        const val DEFAULT_END = 7 * MINUTES_PER_HOUR
        private const val LAST_MINUTE = 24 * MINUTES_PER_HOUR - 1

        fun minutesOf(
            hour: Int,
            minute: Int,
        ): Int = (hour * MINUTES_PER_HOUR + minute).coerceIn(0, LAST_MINUTE)

        private fun toTime(minutes: Int): LocalTime =
            LocalTime.ofSecondOfDay(minutes.coerceIn(0, LAST_MINUTE) * SECONDS_PER_MINUTE)
    }
}
