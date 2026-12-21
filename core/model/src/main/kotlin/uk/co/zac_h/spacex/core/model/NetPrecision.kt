package uk.co.zac_h.spacex.core.model

/**
 * How exact a launch's NET is, as Launch Library's net precision ids give it. Anything coarser than
 * [HOUR] means the NET is a placeholder, such as the start of the month, not a real launch time.
 */
enum class NetPrecision(
    val id: Int,
) {
    SECOND(0),
    MINUTE(1),
    HOUR(2),
    MORNING(3),
    AFTERNOON(4),
    DAY(5),
    WEEK(6),
    MONTH(7),
    QUARTER_1(8),
    QUARTER_2(9),
    QUARTER_3(10),
    QUARTER_4(11),
    HALF_1(12),
    HALF_2(13),
    YEAR(14),
    FISCAL_YEAR(15),
    DECADE(16),
    ;

    /** True when the NET is a real time that a countdown can run to. */
    val isExact: Boolean get() = id <= HOUR.id

    companion object {
        /** The precision for a Launch Library id, or null for one this app doesn't know. */
        fun fromId(id: Int?): NetPrecision? = entries.firstOrNull { it.id == id }
    }
}
