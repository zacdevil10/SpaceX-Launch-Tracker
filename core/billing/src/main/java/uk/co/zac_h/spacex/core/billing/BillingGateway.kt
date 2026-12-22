package uk.co.zac_h.spacex.core.billing

import android.app.Activity
import kotlinx.coroutines.flow.Flow

/** The few Play Billing calls tips need, behind an interface so PlayTipJar can be unit tested. */
internal interface BillingGateway {

    /** Results of purchase flows started with [launch]. */
    val purchaseUpdates: Flow<PurchaseUpdate>

    /** Connects to Play Billing if not connected yet. Returns whether it's ready. */
    suspend fun connect(): Boolean

    /** One-time products with these ids, or null if Play couldn't be asked. */
    suspend fun queryProducts(ids: List<String>): List<TipProduct>?

    /** One-time purchases that haven't been consumed yet. */
    suspend fun unconsumedPurchases(): List<TipPurchase>

    /** Consumes a purchase so it can be bought again. Returns whether it worked. */
    suspend fun consume(purchaseToken: String): Boolean

    /** Opens Play's purchase sheet. Returns false if it couldn't be opened. */
    fun launch(
        activity: Activity,
        productId: String,
    ): Boolean
}

internal data class TipProduct(
    val id: String,
    val price: String,
    val priceMicros: Long,
)

internal data class TipPurchase(
    val purchaseToken: String,
    val productIds: List<String>,
    val status: PurchaseStatus,
)

internal enum class PurchaseStatus { PURCHASED, PENDING, OTHER }

internal sealed interface PurchaseUpdate {
    data class Purchases(
        val purchases: List<TipPurchase>,
    ) : PurchaseUpdate

    data object Cancelled : PurchaseUpdate

    /** An earlier purchase of this product was never consumed. */
    data object AlreadyOwned : PurchaseUpdate
    data object Failed : PurchaseUpdate
}
