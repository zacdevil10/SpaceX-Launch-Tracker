package uk.co.zac_h.spacex.core.notifications

/** Whether to show the first-launch "Get launch alerts?" prompt. */
object AlertsPrompt {

    /**
     * The prompt's version. Raise it to ask everyone again, for example when a new alert type
     * needs fresh consent.
     */
    const val VERSION = 1

    enum class Decision {
        /** Show the prompt. */
        ASK,

        /** Don't show it, but record the current version as answered: an existing install. */
        SKIP_AND_RECORD,

        /** Already answered. */
        NONE,
    }

    /**
     * Only new installs are asked: an install updated to the first release with alerts records the
     * current version without being asked. Anyone who answered an older version is asked again.
     *
     * @param answeredVersion the version the user answered, or null if never asked.
     * @param isUpdatedInstall true when the app was installed before its last update.
     */
    fun decide(
        answeredVersion: Int?,
        isUpdatedInstall: Boolean,
        currentVersion: Int = VERSION,
    ): Decision = when {
        answeredVersion == null && isUpdatedInstall -> Decision.SKIP_AND_RECORD
        answeredVersion == null || answeredVersion < currentVersion -> Decision.ASK
        else -> Decision.NONE
    }
}
