package uk.co.zac_h.spacex.wear

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.common.api.ApiException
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
import uk.co.zac_h.spacex.core.wearsync.UpcomingLaunchesItem
import uk.co.zac_h.spacex.core.wearsync.UpcomingLaunchesPayload

/** The upcoming launches the phone app last sent over the Wear Data Layer. */
class PhoneLaunchSource(
    context: Context,
) {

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
        val listener = DataClient.OnDataChangedListener { events ->
            events.filter { it.type == DataEvent.TYPE_CHANGED }
                .mapNotNull { it.dataItem.toPayload() }
                .lastOrNull()
                ?.let { trySend(it) }
        }
        dataClient.addListener(listener, itemUri, DataClient.FILTER_LITERAL)

        send(latest())

        awaitClose { dataClient.removeListener(listener) }
    }

    /** The payload the phone last sent, or null if it hasn't sent one or it can't be read. */
    suspend fun latest(): UpcomingLaunchesPayload? = try {
        val buffer = dataClient.getDataItems(itemUri, DataClient.FILTER_LITERAL).await()
        try {
            buffer.mapNotNull { it.toPayload() }.maxByOrNull { it.sentAtEpochMillis }
        } finally {
            buffer.release()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        // The Data Layer couldn't be reached, as on a watch without the Wearable API.
        unreadable(e)
    } catch (e: IllegalArgumentException) {
        // DataMapItem throws this for an item that wasn't made as a DataMap.
        unreadable(e)
    } catch (e: IllegalStateException) {
        // DataMapItem throws this for an item it can't parse.
        unreadable(e)
    }

    private fun unreadable(cause: Exception): UpcomingLaunchesPayload? {
        Log.w(TAG, "Couldn't read stored launches", cause)
        return null
    }

    private fun DataItem.toPayload(): UpcomingLaunchesPayload? =
        DataMapItem.fromDataItem(this).dataMap
            .getByteArray(UpcomingLaunchesItem.KEY_PAYLOAD)
            ?.let(UpcomingLaunchesPayload::decode)

    private companion object {
        const val TAG = "PhoneLaunchSource"
    }
}
