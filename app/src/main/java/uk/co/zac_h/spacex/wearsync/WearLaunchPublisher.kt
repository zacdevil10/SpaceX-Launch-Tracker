package uk.co.zac_h.spacex.wearsync

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import uk.co.zac_h.spacex.core.data.LaunchRepository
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
    private val launchRepository: LaunchRepository
) {

    private val dataClient by lazy { Wearable.getDataClient(context) }

    /** Starts publishing for as long as [scope] lives. */
    fun start(scope: CoroutineScope) {
        scope.launch {
            launchRepository.upcomingLaunches
                // Only the fields the watch sees: a change elsewhere sends nothing.
                .map { launches -> UpcomingLaunchesPayload.from(launches, sentAtEpochMillis = 0) }
                .distinctUntilChanged()
                .collect { payload ->
                    publish(payload.copy(sentAtEpochMillis = System.currentTimeMillis()))
                }
        }
    }

    private suspend fun publish(payload: UpcomingLaunchesPayload) {
        val request = PutDataMapRequest.create(UpcomingLaunchesItem.PATH).apply {
            dataMap.putByteArray(UpcomingLaunchesItem.KEY_PAYLOAD, payload.encode())
        }.asPutDataRequest().setUrgent()

        try {
            dataClient.putDataItem(request).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // No Play services, or the Wearable API is unavailable: there is no watch to update.
            Log.w(TAG, "Couldn't send upcoming launches to the watch", e)
        }
    }

    private companion object {
        const val TAG = "WearLaunchPublisher"
    }
}
