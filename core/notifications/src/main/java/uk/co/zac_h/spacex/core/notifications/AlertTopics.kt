package uk.co.zac_h.spacex.core.notifications

import uk.co.zac_h.spacex.core.model.AlertPreferences

/** The FCM topics the Worker sends to. */
object AlertTopics {
    /** The reminder an hour before each launch with a firm time. */
    const val REMINDERS = "all-t1h"

    /** Scrubs and new dates. */
    const val CHANGES = "all-changes"

    /**
     * The staging Worker's prefix, which dev builds subscribe with. Staging sends with the dev
     * Firebase project's key, which only reaches dev builds; the prefix is a second guard should
     * it ever use the prod key.
     */
    const val STAGING_PREFIX = "staging-"

    /** Every topic either alert setting can subscribe to, with [prefix]. */
    fun all(prefix: String): Set<String> = setOf(prefix + REMINDERS, prefix + CHANGES)

    /** The topics [preferences] want, with [prefix]. */
    fun wanted(
        preferences: AlertPreferences,
        prefix: String,
    ): Set<String> = buildSet {
        if (preferences.reminders) add(prefix + REMINDERS)
        if (preferences.changes) add(prefix + CHANGES)
    }
}

/** The topic changes that take [subscribed] to [wanted]. */
data class TopicChanges(
    val subscribe: Set<String>,
    val unsubscribe: Set<String>,
) {
    val isEmpty: Boolean get() = subscribe.isEmpty() && unsubscribe.isEmpty()

    companion object {
        fun between(
            subscribed: Set<String>,
            wanted: Set<String>,
        ) = TopicChanges(subscribe = wanted - subscribed, unsubscribe = subscribed - wanted)
    }
}
