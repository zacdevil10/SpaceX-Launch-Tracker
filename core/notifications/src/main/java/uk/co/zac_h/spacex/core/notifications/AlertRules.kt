package uk.co.zac_h.spacex.core.notifications

import java.time.Instant

/** Which alerts to drop before they reach the notification shade. */
object AlertRules {

    /** How many recent alert keys to keep for spotting repeats. */
    const val SEEN_LIMIT = 50

    /** A reminder that arrives at or after launch time is no use. Changes are always shown. */
    fun isStale(alert: LaunchAlert, now: Instant): Boolean =
        alert.type == AlertType.REMINDER && !now.isBefore(alert.net)

    /**
     * Adds [key] to the [seen] keys, oldest first, keeping the last [SEEN_LIMIT]. Returns null
     * when [key] was already there, meaning this alert has been shown before.
     */
    fun remember(seen: List<String>, key: String): List<String>? =
        if (key in seen) null else (seen + key).takeLast(SEEN_LIMIT)

    /**
     * Launch Library ids are UUIDs. The Worker's `POST /test` samples use `test-launch`, which
     * matches no launch, so a tap on one opens the launch list instead of an empty detail page.
     */
    fun isLaunchLibraryId(launchId: String): Boolean =
        runCatching { java.util.UUID.fromString(launchId) }.isSuccess
}
