package uk.co.zac_h.spacex

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import uk.co.zac_h.spacex.wearsync.WearLaunchPublisher
import javax.inject.Inject

@HiltAndroidApp
class App : Application() {

    @Inject
    lateinit var wearLaunchPublisher: WearLaunchPublisher

    /** Work that lasts as long as the process. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        wearLaunchPublisher.start(appScope)
    }
}
