package uk.co.zac_h.spacex.core.notifications

/** The FCM topics the Worker sends to. */
object AlertTopics {
    /** The reminder an hour before each launch with a firm time. */
    const val REMINDERS = "all-t1h"

    /** Scrubs and new dates. */
    const val CHANGES = "all-changes"

    /**
     * The staging Worker's prefix. Staging sends with the dev Firebase project's key, which only
     * reaches dev builds; the prefix is a second guard should it ever use the prod key.
     */
    const val STAGING_PREFIX = "staging-"

    /** Every staging topic, for the dev build's switch. */
    val staging: List<String> = listOf(STAGING_PREFIX + REMINDERS, STAGING_PREFIX + CHANGES)
}
