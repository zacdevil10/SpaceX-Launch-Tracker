package uk.co.zac_h.spacex

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import uk.co.zac_h.spacex.background.UpcomingRefreshWorker
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.notifications.AlertNotifier
import uk.co.zac_h.spacex.core.notifications.TopicSubscriptionManager
import uk.co.zac_h.spacex.feature.widget.NextLaunchWidgetUpdater
import uk.co.zac_h.spacex.wearsync.WearLaunchPublisher
import javax.inject.Inject

@HiltAndroidApp
class App :
    Application(),
    Configuration.Provider {

    @Inject
    lateinit var wearLaunchPublisher: WearLaunchPublisher

    @Inject
    lateinit var launchRepository: LaunchRepository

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
        NextLaunchWidgetUpdater.start(this, launchRepository, appScope)
        UpcomingRefreshWorker.schedule(this)
        alertNotifier.createChannels()
        topicSubscriptionManager.start(appScope)
    }
}
