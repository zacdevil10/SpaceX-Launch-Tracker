package uk.co.zac_h.spacex.core.notifications

/** The FCM topics the Worker sends to. */
object AlertTopics {
    /** The reminder an hour before each launch with a firm time. */
    const val REMINDERS = "all-t1h"

    /** Scrubs and new dates. */
    const val CHANGES = "all-changes"

    /**
     * The staging Worker's prefix. Both flavours share one Firebase project, so this prefix is
     * all that keeps test alerts away from real users.
     */
    const val STAGING_PREFIX = "staging-"

    /** Every staging topic, for the dev build's switch. */
    val staging: List<String> = listOf(STAGING_PREFIX + REMINDERS, STAGING_PREFIX + CHANGES)
}
