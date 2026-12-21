package uk.co.zac_h.spacex.core.billing

import android.app.Activity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayTipJarTest {

    private val gateway = FakeBillingGateway()

    // Unconfined runs each launched coroutine straight away, so results are ready on return.
    private val tipJar = PlayTipJar(gateway, CoroutineScope(Dispatchers.Unconfined))

    private fun nextEvent(): TipEvent = runBlocking { withTimeout(1_000) { tipJar.events.first() } }

    private fun noEvent() =
        assertNull(runBlocking { withTimeoutOrNull(100) { tipJar.events.first() } })

    private fun emit(update: PurchaseUpdate) = runBlocking { gateway.updates.emit(update) }

    @Test
    fun `refresh lists the tips cheapest first with their sizes`() {
        gateway.products = listOf(
            TipProduct("tip_large", "£9.99", 9_990_000),
            TipProduct("tip_small", "£1.99", 1_990_000),
            TipProduct("plus_lifetime", "£14.99", 14_990_000),
            TipProduct("tip_medium", "£4.99", 4_990_000),
        )

        tipJar.refresh()

        assertEquals(
            TipJarState.Ready(
                listOf(
                    Tip("tip_small", TipSize.SMALL, "£1.99"),
                    Tip("tip_medium", TipSize.MEDIUM, "£4.99"),
                    Tip("tip_large", TipSize.LARGE, "£9.99"),
                ),
            ),
            tipJar.state.value,
        )
    }

    @Test
    fun `tips are unavailable when Play Billing can't connect`() {
        gateway.connects = false

        tipJar.refresh()

        assertEquals(TipJarState.Unavailable, tipJar.state.value)
    }

    @Test
    fun `tips are unavailable when the products can't be loaded`() {
        gateway.products = null

        tipJar.refresh()

        assertEquals(TipJarState.Unavailable, tipJar.state.value)
    }

    @Test
    fun `tips are unavailable when none are set up in Play Console`() {
        gateway.products = emptyList()

        tipJar.refresh()

        assertEquals(TipJarState.Unavailable, tipJar.state.value)
    }

    @Test
    fun `a lost connection keeps the tips already shown`() {
        tipJar.refresh()
        gateway.connects = false

        tipJar.refresh()

        assertEquals(TipJarState.Ready::class, tipJar.state.value::class)
    }

    @Test
    fun `a paid tip is consumed and thanked`() {
        emit(PurchaseUpdate.Purchases(listOf(purchase("token", "tip_small"))))

        assertEquals(TipEvent.THANK_YOU, nextEvent())
        assertEquals(listOf("token"), gateway.consumed)
    }

    @Test
    fun `a pending tip is not consumed yet`() {
        emit(
            PurchaseUpdate.Purchases(
                listOf(purchase("token", "tip_small", PurchaseStatus.PENDING)),
            ),
        )

        assertEquals(TipEvent.PENDING, nextEvent())
        assertEquals(emptyList<String>(), gateway.consumed)
    }

    @Test
    fun `a cancelled purchase says nothing`() {
        emit(PurchaseUpdate.Cancelled)

        noEvent()
    }

    @Test
    fun `a failed purchase is reported`() {
        emit(PurchaseUpdate.Failed)

        assertEquals(TipEvent.FAILED, nextEvent())
    }

    @Test
    fun `a failed consume is not reported, so it can be retried quietly`() {
        gateway.consumeWorks = false

        emit(PurchaseUpdate.Purchases(listOf(purchase("token", "tip_small"))))

        noEvent()
    }

    @Test
    fun `purchases of other products are left alone`() {
        emit(PurchaseUpdate.Purchases(listOf(purchase("token", "plus_lifetime"))))

        noEvent()
        assertEquals(emptyList<String>(), gateway.consumed)
    }

    @Test
    fun `refresh finishes tips paid for while the app was closed, but not pending ones`() {
        gateway.unconsumed = listOf(
            purchase("paid", "tip_medium"),
            purchase("waiting", "tip_large", PurchaseStatus.PENDING),
        )

        tipJar.refresh()

        assertEquals(listOf("paid"), gateway.consumed)
        assertEquals(TipEvent.THANK_YOU, nextEvent())
        noEvent()
    }

    @Test
    fun `an already owned tip is consumed so it can be bought again`() {
        gateway.unconsumed = listOf(purchase("old", "tip_small"))

        emit(PurchaseUpdate.AlreadyOwned)

        assertEquals(listOf("old"), gateway.consumed)
        assertEquals(TipEvent.THANK_YOU, nextEvent())
    }

    private fun purchase(
        token: String,
        productId: String,
        status: PurchaseStatus = PurchaseStatus.PURCHASED,
    ) = TipPurchase(token, listOf(productId), status)
}

private class FakeBillingGateway : BillingGateway {

    val updates = MutableSharedFlow<PurchaseUpdate>()
    override val purchaseUpdates = updates

    var connects = true
    var products: List<TipProduct>? = listOf(TipProduct("tip_small", "£1.99", 1_990_000))
    var unconsumed = emptyList<TipPurchase>()
    var consumeWorks = true
    val consumed = mutableListOf<String>()

    override suspend fun connect() = connects

    override suspend fun queryProducts(ids: List<String>) = products?.filter { it.id in ids }

    override suspend fun unconsumedPurchases() = unconsumed

    override suspend fun consume(purchaseToken: String): Boolean {
        if (consumeWorks) consumed += purchaseToken
        return consumeWorks
    }

    override fun launch(
        activity: Activity,
        productId: String,
    ) = true
}
