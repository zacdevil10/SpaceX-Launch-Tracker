package uk.co.zac_h.spacex.core.model

/**
 * How far a launch's T-0 is from now, split into whole days, hours, minutes and seconds. Every form
 * factor's countdown is formatted from this, so phone, TV and watch always agree on the numbers and
 * on the moment the countdown ends.
 *
 * The parts are always positive: [reached] says which side of T-0 they are on. A partial second is
 * dropped, so the last second before T-0 reads as all zeros with [reached] still false.
 */
data class LaunchCountdown(
    /** True from T-0 onwards, when the parts are time since T-0 rather than time left. */
    val reached: Boolean,
    val days: Long,
    /** 0 to 23. */
    val hours: Int,
    /** 0 to 59. */
    val minutes: Int,
    /** 0 to 59. */
    val seconds: Int,
) {

    companion object {

        private const val SECONDS_IN_MINUTE = 60L
        private const val SECONDS_IN_HOUR = 3_600L
        private const val SECONDS_IN_DAY = 86_400L

        /** The countdown to [netEpochMillis] as seen at [nowEpochMillis]. */
        fun between(
            netEpochMillis: Long,
            nowEpochMillis: Long,
        ): LaunchCountdown {
            val left = netEpochMillis - nowEpochMillis
            val total = (if (left < 0) -left else left) / 1_000
            return LaunchCountdown(
                reached = left <= 0,
                days = total / SECONDS_IN_DAY,
                hours = (total % SECONDS_IN_DAY / SECONDS_IN_HOUR).toInt(),
                minutes = (total % SECONDS_IN_HOUR / SECONDS_IN_MINUTE).toInt(),
                seconds = (total % SECONDS_IN_MINUTE).toInt(),
            )
        }
    }
}
