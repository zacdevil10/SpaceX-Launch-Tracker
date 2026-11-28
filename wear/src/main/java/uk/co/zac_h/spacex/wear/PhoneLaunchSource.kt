package uk.co.zac_h.spacex.wear

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import uk.co.zac_h.spacex.core.wearsync.UpcomingLaunchesItem
import uk.co.zac_h.spacex.core.wearsync.UpcomingLaunchesPayload
import kotlin.time.Duration.Companion.seconds

/** The upcoming launches the phone app last sent over the Wear Data Layer. */
class PhoneLaunchSource(context: Context) {

    private val dataClient: DataClient = Wearable.getDataClient(context.applicationContext)

    private val itemUri: Uri = Uri.Builder()
        .scheme(PutDataRequest.WEAR_URI_SCHEME)
        .path(UpcomingLaunchesItem.PATH)
        .build()

    /**
     * The latest payload while collected: the stored one first (null until the phone has sent
     * any), then each new one the phone sends.
     */
    val upcomingLaunches: Flow<UpcomingLaunchesPayload?> = callbackFlow {
        Log.d(TAG, "Listening for launches from the phone")
        val listener = DataClient.OnDataChangedListener { events ->
            events.filter { it.type == DataEvent.TYPE_CHANGED }
                .mapNotNull { it.dataItem.toPayload() }
                .lastOrNull()
                ?.let { trySend(it) }
        }
        dataClient.addListener(listener, itemUri, DataClient.FILTER_LITERAL)

        try {
            // On a watch that has never been paired this call can hang without failing, so give
            // up after a few seconds and show the "open the phone app" prompt. The listener
            // still delivers the phone's launches whenever they arrive.
            Log.d(TAG, "Reading stored launches")
            val buffer = withTimeoutOrNull(STORED_ITEM_TIMEOUT) {
                dataClient.getDataItems(itemUri, DataClient.FILTER_LITERAL).await()
            }
            val stored = buffer?.let {
                try {
                    it.mapNotNull { item -> item.toPayload() }
                        .maxByOrNull { payload -> payload.sentAtEpochMillis }
                } finally {
                    it.release()
                }
            }
            if (buffer == null) {
                Log.w(TAG, "Timed out reading stored launches")
            } else {
                Log.d(TAG, "Read stored launches: ${stored?.launches?.size ?: "none"}")
            }
            send(stored)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't read stored launches", e)
            send(null)
        }

        awaitClose { dataClient.removeListener(listener) }
    }

    private fun DataItem.toPayload(): UpcomingLaunchesPayload? =
        DataMapItem.fromDataItem(this).dataMap
            .getByteArray(UpcomingLaunchesItem.KEY_PAYLOAD)
            ?.let(UpcomingLaunchesPayload::decode)

    private companion object {
        const val TAG = "PhoneLaunchSource"
        val STORED_ITEM_TIMEOUT = 5.seconds
    }
}
