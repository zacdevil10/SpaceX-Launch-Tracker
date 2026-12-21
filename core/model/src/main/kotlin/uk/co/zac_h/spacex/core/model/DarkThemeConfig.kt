package uk.co.zac_h.spacex.core.model

/** The theme the user picked. [value] is what the settings store keeps. */
enum class DarkThemeConfig(
    val value: Int,
) {
    FOLLOW_SYSTEM(0),
    LIGHT(1),
    DARK(2),
    ;

    companion object {
        /** The theme stored as [value], or [FOLLOW_SYSTEM] if none or unknown. */
        fun fromValue(value: Int?): DarkThemeConfig =
            entries.firstOrNull { it.value == value } ?: FOLLOW_SYSTEM
    }
}
