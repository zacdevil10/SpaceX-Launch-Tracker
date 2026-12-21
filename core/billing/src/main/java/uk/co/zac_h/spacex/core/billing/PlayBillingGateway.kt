package uk.co.zac_h.spacex.core.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

internal class PlayBillingGateway(
    context: Context,
) : BillingGateway {

    private val updates = MutableSharedFlow<PurchaseUpdate>(extraBufferCapacity = 16)
    override val purchaseUpdates: Flow<PurchaseUpdate> = updates

    private val client = BillingClient.newBuilder(context)
        .setListener { result, purchases ->
            updates.tryEmit(
                when (result.responseCode) {
                    BillingResponseCode.OK ->
                        PurchaseUpdate.Purchases(purchases.orEmpty().map { it.toTipPurchase() })

                    BillingResponseCode.USER_CANCELED -> PurchaseUpdate.Cancelled

                    BillingResponseCode.ITEM_ALREADY_OWNED -> PurchaseUpdate.AlreadyOwned

                    else -> PurchaseUpdate.Failed
                },
            )
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** Product details from the last query, needed to open the purchase sheet. */
    private val details = ConcurrentHashMap<String, ProductDetails>()

    override suspend fun connect(): Boolean {
        if (client.isReady) return true
        return suspendCancellableCoroutine { continuation ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (continuation.isActive) {
                        continuation.resume(result.responseCode == BillingResponseCode.OK)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    if (continuation.isActive) continuation.resume(false)
                }
            })
        }
    }

    override suspend fun queryProducts(ids: List<String>): List<TipProduct>? {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                ids.map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(ProductType.INAPP)
                        .build()
                },
            )
            .build()
        val result = client.queryProductDetails(params)
        if (result.billingResult.responseCode != BillingResponseCode.OK) return null
        val products: List<ProductDetails>? = result.productDetailsList
        return products.orEmpty().mapNotNull { product ->
            details[product.productId] = product
            product.oneTimePurchaseOfferDetails?.let { offer ->
                TipProduct(product.productId, offer.formattedPrice, offer.priceAmountMicros)
            }
        }
    }

    override suspend fun unconsumedPurchases(): List<TipPurchase> {
        val params = QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
        val result = client.queryPurchasesAsync(params)
        if (result.billingResult.responseCode != BillingResponseCode.OK) return emptyList()
        return result.purchasesList.map { it.toTipPurchase() }
    }

    override suspend fun consume(purchaseToken: String): Boolean {
        val params = ConsumeParams.newBuilder().setPurchaseToken(purchaseToken).build()
        return client.consumePurchase(params).billingResult.responseCode == BillingResponseCode.OK
    }

    override fun launch(
        activity: Activity,
        productId: String,
    ): Boolean {
        val product = details[productId]
        val offerToken = product?.oneTimePurchaseOfferDetails?.offerToken
        if (product == null || offerToken == null) return false
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(product)
                        .setOfferToken(offerToken)
                        .build(),
                ),
            )
            .build()
        return client.launchBillingFlow(activity, params).responseCode == BillingResponseCode.OK
    }

    private fun Purchase.toTipPurchase() = TipPurchase(
        purchaseToken = purchaseToken,
        productIds = products,
        status = when (purchaseState) {
            Purchase.PurchaseState.PURCHASED -> PurchaseStatus.PURCHASED
            Purchase.PurchaseState.PENDING -> PurchaseStatus.PENDING
            else -> PurchaseStatus.OTHER
        },
    )
}
