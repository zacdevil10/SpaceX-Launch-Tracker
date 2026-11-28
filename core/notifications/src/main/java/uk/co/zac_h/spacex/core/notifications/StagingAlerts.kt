package uk.co.zac_h.spacex.core.notifications

import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Qualifier
import javax.inject.Singleton

/** True in builds that may offer the staging switch. The app binds it from its flavour. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class StagingAlertsAvailable

/**
 * The dev build's switch for the staging Worker's topics, so alerts can be tested with
 * `POST /test` before real subscriptions exist. Release builds never offer it.
 */
@Singleton
class StagingAlerts @Inject constructor(
    private val store: AlertStore,
    @param:StagingAlertsAvailable val isAvailable: Boolean,
) {

    val isSubscribed: Flow<Boolean> = store.stagingSubscribed

    /** Subscribes to or leaves the staging topics. FCM queues the change while offline. */
    suspend fun setSubscribed(subscribed: Boolean) {
        if (!isAvailable) return
        val messaging = FirebaseMessaging.getInstance()
        AlertTopics.staging.forEach { topic ->
            val task = if (subscribed) messaging.subscribeToTopic(topic) else messaging.unsubscribeFromTopic(topic)
            runCatching { task.await() }
        }
        store.setStagingSubscribed(subscribed)
    }
}
