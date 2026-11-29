package uk.co.zac_h.spacex.core.billing

import android.app.Activity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * One-off tips to support the app, sold as consumable Google Play products. A tip unlocks
 * nothing, so it can be bought again and again.
 */
interface TipJar {

    val state: StateFlow<TipJarState>

    /** One-off results of a purchase, for a thank-you or error message. */
    val events: Flow<TipEvent>

    /**
     * Loads the tips and their local prices, and finishes any tip paid for while the app was
     * closed.
     */
    fun refresh()

    fun buy(activity: Activity, tip: Tip)
}

sealed interface TipJarState {
    data object Loading : TipJarState

    data class Ready(val tips: List<Tip>) : TipJarState

    /** Installed from Play, but Play Billing or the tip products can't be reached right now. */
    data object Unavailable : TipJarState

    /**
     * Not installed from Google Play (a GitHub APK or a debug build), so Play Billing can't be
     * used.
     */
    data object NotFromPlay : TipJarState
}

/** A tip, with its price already formatted in the user's currency by Play. */
data class Tip(val id: String, val name: String, val price: String)

enum class TipEvent {
    THANK_YOU,

    /** Paid with a slow method, such as cash at a shop. Play finishes it later. */
    PENDING,

    FAILED
}

/** Product ids of the tips, as set up in Play Console, with the name shown for each. */
internal val TIP_PRODUCTS = linkedMapOf(
    "tip_small" to "Small tip",
    "tip_medium" to "Medium tip",
    "tip_large" to "Large tip"
)
