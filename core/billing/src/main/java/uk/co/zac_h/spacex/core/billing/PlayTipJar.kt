package uk.co.zac_h.spacex.core.billing

import android.app.Activity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Sells tips through Play Billing. Every tip is consumed as soon as it's paid for. Consuming also
 * acknowledges it, which Play needs within 3 days or it refunds the purchase.
 */
internal class PlayTipJar(
    private val gateway: BillingGateway,
    private val scope: CoroutineScope,
) : TipJar {

    private val _state = MutableStateFlow<TipJarState>(TipJarState.Loading)
    override val state: StateFlow<TipJarState> = _state.asStateFlow()

    private val _events = Channel<TipEvent>(Channel.BUFFERED)
    override val events: Flow<TipEvent> = _events.receiveAsFlow()

    private val mutex = Mutex()

    init {
        scope.launch {
            gateway.purchaseUpdates.collect { update ->
                when (update) {
                    is PurchaseUpdate.Purchases -> update.purchases.forEach { handle(it) }

                    PurchaseUpdate.Cancelled -> Unit

                    // Consuming the old purchase lets this tip be bought again.
                    PurchaseUpdate.AlreadyOwned -> finishUnconsumed()

                    PurchaseUpdate.Failed -> _events.send(TipEvent.FAILED)
                }
            }
        }
    }

    override fun refresh() {
        scope.launch {
            if (!gateway.connect()) {
                if (_state.value !is TipJarState.Ready) _state.value = TipJarState.Unavailable
                return@launch
            }
            val products = gateway.queryProducts(TIP_PRODUCTS.keys.toList())
            _state.value = products
                ?.sortedBy { it.priceMicros }
                ?.mapNotNull { product ->
                    TIP_PRODUCTS[product.id]?.let { size -> Tip(product.id, size, product.price) }
                }
                ?.takeIf { it.isNotEmpty() }
                ?.let { TipJarState.Ready(it) }
                ?: TipJarState.Unavailable
            finishUnconsumed()
        }
    }

    override fun buy(
        activity: Activity,
        tip: Tip,
    ) {
        if (!gateway.launch(activity, tip.id)) {
            scope.launch { _events.send(TipEvent.FAILED) }
        }
    }

    /**
     * Tips paid for but not consumed, such as a pending payment that completed while the app was
     * closed.
     */
    private suspend fun finishUnconsumed() {
        gateway.unconsumedPurchases()
            .filter { it.status == PurchaseStatus.PURCHASED }
            .forEach { handle(it) }
    }

    private suspend fun handle(purchase: TipPurchase) {
        if (purchase.productIds.none { it in TIP_PRODUCTS }) return
        when (purchase.status) {
            PurchaseStatus.PURCHASED -> mutex.withLock {
                // A failed consume is retried on the next refresh, so stay quiet rather than
                // telling someone who has paid that it failed.
                if (gateway.consume(purchase.purchaseToken)) _events.send(TipEvent.THANK_YOU)
            }

            PurchaseStatus.PENDING -> _events.send(TipEvent.PENDING)

            PurchaseStatus.OTHER -> Unit
        }
    }
}

/** Used when the app wasn't installed from Google Play. */
internal object NotFromPlayTipJar : TipJar {
    override val state: StateFlow<TipJarState> = MutableStateFlow(TipJarState.NotFromPlay)
    override val events: Flow<TipEvent> = emptyFlow()
    override fun refresh() = Unit
    override fun buy(
        activity: Activity,
        tip: Tip,
    ) = Unit
}
