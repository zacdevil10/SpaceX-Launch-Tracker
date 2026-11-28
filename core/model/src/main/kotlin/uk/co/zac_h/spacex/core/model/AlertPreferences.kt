package uk.co.zac_h.spacex.core.model

/**
 * Which free launch alerts the user wants. Both are off until the user opts in, from the
 * first-launch prompt or Settings.
 */
data class AlertPreferences(
    /** The reminder an hour before each launch with a firm time. */
    val reminders: Boolean = false,
    /** Scrubs and moves to a new date. */
    val changes: Boolean = false,
) {
    val any: Boolean get() = reminders || changes
}
