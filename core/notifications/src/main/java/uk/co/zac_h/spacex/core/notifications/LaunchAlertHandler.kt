package uk.co.zac_h.spacex.core.notifications

import android.util.Log
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeoutOrNull
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.data.SettingsRepository
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

/** Turns an FCM data message into a notification, or drops it. */
@Singleton
class LaunchAlertHandler @Inject constructor(
    private val store: AlertStore,
    private val notifier: AlertNotifier,
    private val launchRepository: LaunchRepository,
    private val settingsRepository: SettingsRepository,
) {

    suspend fun handle(
        data: Map<String, String>,
        now: Instant,
    ) {
        val alert = LaunchAlert.parse(data)
        when {
            alert == null -> Log.w(
                TAG,
                "Dropped an alert this version can't read: type=${data["type"]} v=${data["v"]}",
            )

            AlertRules.isStale(alert, now) ->
                Log.i(TAG, "Dropped a late reminder for ${alert.launchId}")

            !store.markShown(alert.key) -> Log.i(TAG, "Dropped a repeat of ${alert.key}")

            else -> {
                // Quiet hours follow the phone's clock at the moment the alert arrives.
                val localTime = now.atZone(ZoneId.systemDefault()).toLocalTime()
                val quiet = settingsRepository.quietHoursFlow.first().isQuietAt(localTime)
                notifier.show(alert, now, quiet)
                // After a scrub or new date, fetch the new time so the launch list, and the watch
                // through WearLaunchPublisher, match the alert. FCM gives a high-priority message
                // about 20 seconds, so this gives up rather than hold the process.
                if (alert.type.isChange) refreshUpcoming()
            }
        }
    }

    /** A failed or slow refresh is dropped: the alert is showing, and the list catches up later. */
    private suspend fun refreshUpcoming() {
        withTimeoutOrNull(REFRESH_TIMEOUT) {
            flow { emit(launchRepository.refreshUpcoming(force = true)) }
                .catch { Log.w(TAG, "Couldn't refresh upcoming launches after an alert", it) }
                .collect()
        }
    }

    private companion object {
        const val TAG = "LaunchAlerts"
        val REFRESH_TIMEOUT = 10.seconds
    }
}
