package uk.co.zac_h.spacex.background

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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.feature.widget.NextLaunchWidgetUpdater
import uk.co.zac_h.spacex.wearsync.WearLaunchPublisher
import java.util.concurrent.TimeUnit

/**
 * Refreshes upcoming launches in the background for the things that show them while the app is
 * closed: a paired watch (its list, tile and complication) and the home screen widget. They pick
 * up delays and scrubs without the phone app being opened.
 *
 * It does nothing when there is neither a connected watch nor a placed widget. The normal
 * freshness window still applies and it stays out of the calls kept for opening screens, so it
 * never costs more than one Launch Library call per run.
 */
@HiltWorker
class UpcomingRefreshWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val launchRepository: LaunchRepository,
    private val publisher: WearLaunchPublisher,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val watchConnected = publisher.isWatchConnected()
        val widgetPlaced = NextLaunchWidgetUpdater.isPlaced(applicationContext)
        if (!watchConnected && !widgetPlaced) return Result.success()

        // A failed or skipped fetch waits for the next period rather than retrying, to spare the
        // rate limit.
        flow { emit(launchRepository.refreshUpcomingInBackground()) }
            .catch { Log.w(TAG, "Couldn't refresh upcoming launches in the background", it) }
            .collect()

        // Show what's stored either way: the watch may have missed an earlier update, and the
        // widget's countdown moves on even when the data hasn't.
        if (watchConnected) publisher.publishStored()
        if (widgetPlaced) NextLaunchWidgetUpdater.redraw(applicationContext)
        return Result.success()
    }

    companion object {
        private const val TAG = "UpcomingRefreshWorker"

        private const val WORK_NAME = "upcoming-refresh"

        /** The name this work had when it only served the watch. Its class no longer exists. */
        private const val OLD_WEAR_WORK_NAME = "wear-refresh"

        private const val INTERVAL_HOURS = 2L

        /** Schedules the refresh every [INTERVAL_HOURS] hours, keeping any existing schedule. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<UpcomingRefreshWorker>(
                INTERVAL_HOURS,
                TimeUnit.HOURS,
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .setRequiresBatteryNotLow(true)
                        .build(),
                )
                .build()

            val workManager = WorkManager.getInstance(context)
            workManager.cancelUniqueWork(OLD_WEAR_WORK_NAME)
            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
