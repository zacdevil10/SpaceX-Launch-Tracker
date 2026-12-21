package uk.co.zac_h.spacex.core.model

/**
 * Launch Library refused the call because of its 15 calls per hour limit.
 *
 * @param time seconds until calls are allowed again, if known.
 */
class TooManyRequestsException(
    val time: Int? = null,
    private val clock: () -> Long = System::currentTimeMillis,
) : Exception() {

    private val availableAtMillis: Long? = time?.let { clock() + it * MILLIS_PER_SECOND }

    /** Whole seconds left until calls are allowed again (rounded up), or null if unknown. */
    fun secondsRemaining(): Long? = availableAtMillis?.let {
        ((it - clock()).coerceAtLeast(0) + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1000L
    }
}
