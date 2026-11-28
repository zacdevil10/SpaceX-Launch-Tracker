package uk.co.zac_h.spacex

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import uk.co.zac_h.spacex.core.notifications.AlertNotifier
import uk.co.zac_h.spacex.core.notifications.TopicSubscriptionManager
import uk.co.zac_h.spacex.wearsync.WearLaunchPublisher
import uk.co.zac_h.spacex.wearsync.WearRefreshWorker
import javax.inject.Inject

@HiltAndroidApp
class App : Application(), Configuration.Provider {

    @Inject
    lateinit var wearLaunchPublisher: WearLaunchPublisher

    @Inject
    lateinit var alertNotifier: AlertNotifier

    @Inject
    lateinit var topicSubscriptionManager: TopicSubscriptionManager

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    /** Work that lasts as long as the process. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        wearLaunchPublisher.start(appScope)
        WearRefreshWorker.schedule(this)
        alertNotifier.createChannels()
        topicSubscriptionManager.start(appScope)
    }
}
