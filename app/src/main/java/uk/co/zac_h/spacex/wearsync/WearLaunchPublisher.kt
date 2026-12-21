package uk.co.zac_h.spacex.wearsync

import android.content.Context
import android.util.Log
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.wearsync.UpcomingLaunchesItem
import uk.co.zac_h.spacex.core.wearsync.UpcomingLaunchesPayload
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the watch app's copy of upcoming launches current. Whenever the stored upcoming launches
 * change, it writes them to one Data Layer item, which Google Play services delivers to every
 * paired watch. The watch never calls Launch Library itself.
 */
@Singleton
class WearLaunchPublisher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val launchRepository: LaunchRepository,
) {

    private val dataClient by lazy { Wearable.getDataClient(context) }
    private val nodeClient by lazy { Wearable.getNodeClient(context) }

    private val lock = Mutex()

    /** What was last sent, without its timestamp, so an unchanged list isn't sent again. */
    private var lastSent: UpcomingLaunchesPayload? = null

    /** Starts publishing for as long as [scope] lives. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            launchRepository.upcomingLaunches.collect { launches -> publish(launches) }
        }
    }

    /** Sends the stored upcoming launches now, unless the watch already has them. */
    suspend fun publishStored() {
        publish(launchRepository.upcomingLaunches.first())
    }

    /** Whether a watch is connected right now, so background work can skip itself when not. */
    suspend fun isWatchConnected(): Boolean = try {
        nodeClient.connectedNodes.await().isNotEmpty()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // No Play services, or the Wearable API is unavailable: there is no watch.
        false
    }

    // Sending is best effort and runs in the app's own scope, where anything thrown would crash
    // the app, so the last catch takes whatever Play services throws and logs it.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun publish(launches: List<Launch>) = lock.withLock {
        // Only the fields the watch sees: a change elsewhere sends nothing.
        val payload = UpcomingLaunchesPayload.from(launches, sentAtEpochMillis = 0)
        if (payload == lastSent) return@withLock

        val request = PutDataMapRequest.create(UpcomingLaunchesItem.PATH).apply {
            dataMap.putByteArray(
                UpcomingLaunchesItem.KEY_PAYLOAD,
                payload.copy(sentAtEpochMillis = System.currentTimeMillis()).encode(),
            )
        }.asPutDataRequest().setUrgent()

        try {
            dataClient.putDataItem(request).await()
            lastSent = payload
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            // Expected on phones without the Wearable API: there is no watch, so no stack trace.
            Log.i(TAG, "No watch to send upcoming launches to: ${e.message}")
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't send upcoming launches to the watch", e)
        }
    }

    private companion object {
        const val TAG = "WearLaunchPublisher"
    }
}
