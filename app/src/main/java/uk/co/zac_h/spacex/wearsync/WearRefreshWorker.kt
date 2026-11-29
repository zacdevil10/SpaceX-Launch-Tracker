package uk.co.zac_h.spacex.wearsync

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import uk.co.zac_h.spacex.core.data.LaunchRepository
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/**
 * Refreshes upcoming launches in the background and sends them to the watch, so its list, tile
 * and complication pick up delays and scrubs without the phone app being opened. It does nothing
 * when no watch is connected, and the normal freshness window still applies, so it never costs
 * more than one Launch Library call per run.
 */
@HiltWorker
class WearRefreshWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val launchRepository: LaunchRepository,
    private val publisher: WearLaunchPublisher
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!publisher.isWatchConnected()) return Result.success()

        // A failed fetch waits for the next period rather than retrying, to spare the rate limit.
        try {
            launchRepository.refreshUpcoming()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't refresh upcoming launches for the watch", e)
        }
        // Send what's stored either way: the watch may have missed an earlier update.
        publisher.publishStored()
        return Result.success()
    }

    companion object {
        private const val TAG = "WearRefresh"
        private const val WORK_NAME = "wear-refresh"
        private const val INTERVAL_HOURS = 2L

        /** Schedules the refresh every [INTERVAL_HOURS] hours, keeping any existing schedule. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WearRefreshWorker>(
                INTERVAL_HOURS, TimeUnit.HOURS
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .setRequiresBatteryNotLow(true)
                        .build()
                )
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
