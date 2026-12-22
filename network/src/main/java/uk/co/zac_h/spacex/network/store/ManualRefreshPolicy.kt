package uk.co.zac_h.spacex.network.store

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Decides whether a refresh the user asked for (the refresh button, pull to refresh) may spend a
 * Launch Library call. Every manual refresh asks here, so they share one cooldown and switching
 * between them can't get around it.
 *
 * Two rules, both there to protect the 15 calls per hour:
 * - Refreshes are at least [Freshness.MANUAL_REFRESH_COOLDOWN] apart.
 * - The last [RESERVED_FOR_SCREENS] calls of the hour are kept for opening screens, since a pull
 *   every 30 seconds would otherwise use the whole hour in under 8 minutes.
 *
 * A 429 needs no rule here: while the API is throttling, the call itself is answered locally.
 */
@Singleton
class ManualRefreshPolicy @Inject constructor(
    private val callBudget: CallBudget,
    private val clock: Clock,
) {

    private var allowedAt = Long.MIN_VALUE

    /**
     * Asks to refresh now. [Decision.Allowed] starts the cooldown, so ask only when about to call.
     */
    @Synchronized
    fun request(): Decision {
        val now = clock.now()
        if (now < allowedAt) return Decision.CoolingDown
        val wait = callBudget.millisUntilRemaining(RESERVED_FOR_SCREENS + 1)
        return if (wait != null) {
            Decision.LowBudget(waitSeconds = ((wait + 999) / 1000).toInt())
        } else {
            allowedAt = now + Freshness.MANUAL_REFRESH_COOLDOWN.inWholeMilliseconds
            Decision.Allowed
        }
    }

    sealed interface Decision {
        data object Allowed : Decision

        /** Too soon after the last manual refresh. Ignored without a message, like a double tap. */
        data object CoolingDown : Decision

        /** Too few calls left this hour. [waitSeconds] is how long until a refresh is allowed. */
        data class LowBudget(
            val waitSeconds: Int,
        ) : Decision
    }

    companion object {
        /** A manual refresh is refused when this many calls or fewer are left in the hour. */
        const val RESERVED_FOR_SCREENS = 2
    }
}
