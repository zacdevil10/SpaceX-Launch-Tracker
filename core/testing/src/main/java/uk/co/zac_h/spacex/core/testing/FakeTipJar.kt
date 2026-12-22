package uk.co.zac_h.spacex.core.testing

import android.app.Activity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import uk.co.zac_h.spacex.core.billing.Tip
import uk.co.zac_h.spacex.core.billing.TipEvent
import uk.co.zac_h.spacex.core.billing.TipJar
import uk.co.zac_h.spacex.core.billing.TipJarState

/** A [TipJar] a test drives by hand, standing in for Google Play. */
class FakeTipJar : TipJar {

    override val state = MutableStateFlow<TipJarState>(TipJarState.Loading)

    private val _events = MutableSharedFlow<TipEvent>()
    override val events: Flow<TipEvent> = _events

    var refreshes = 0
    val bought = mutableListOf<Tip>()

    override fun refresh() {
        refreshes++
    }

    override fun buy(
        activity: Activity,
        tip: Tip,
    ) {
        bought += tip
    }

    /** Sends the result of a purchase, as Play would. */
    suspend fun emit(event: TipEvent) = _events.emit(event)
}
