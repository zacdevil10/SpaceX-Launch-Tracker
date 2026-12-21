package uk.co.zac_h.spacex.core.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import uk.co.zac_h.spacex.core.data.SettingsRepository
import uk.co.zac_h.spacex.core.model.AlertPreferences
import javax.inject.Inject
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * The prefix this build subscribes with: empty for release builds, [AlertTopics.STAGING_PREFIX]
 * for dev builds. The app binds it from its flavour.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AlertTopicPrefix

/** Topic subscriptions, behind an interface so the manager can be tested without Firebase. */
interface TopicMessaging {
    suspend fun subscribe(topic: String)
    suspend fun unsubscribe(topic: String)
}

class FirebaseTopicMessaging @Inject constructor() : TopicMessaging {
    // FCM queues topic changes made offline and completes these tasks once it's back online.
    override suspend fun subscribe(topic: String) {
        FirebaseMessaging.getInstance().subscribeToTopic(topic).await()
    }

    override suspend fun unsubscribe(topic: String) {
        FirebaseMessaging.getInstance().unsubscribeFromTopic(topic).await()
    }
}

/**
 * Keeps this install's FCM topics in line with the alert settings: at app start and whenever they
 * change, it works out the topics the settings want and subscribes or unsubscribes the difference
 * from what it last subscribed.
 */
@Singleton
class TopicSubscriptionManager @Inject constructor(
    private val settings: SettingsRepository,
    private val store: AlertStore,
    private val messaging: TopicMessaging,
    @param:AlertTopicPrefix private val prefix: String,
) {

    fun start(scope: CoroutineScope): Job = scope.launch {
        settings.alertPreferencesFlow
            .distinctUntilChanged()
            .collectLatest { reconcile(it) }
    }

    /**
     * Brings the subscriptions in line with [preferences]. A topic that fails stays in its old
     * state and is tried again on the next change or app start.
     */
    suspend fun reconcile(preferences: AlertPreferences) {
        // Before the first reconcile nothing is recorded, so leave every topic not wanted, in case
        // an earlier build subscribed to it.
        var subscribed = store.subscribedTopics.first() ?: AlertTopics.all(prefix)
        val changes = TopicChanges.between(subscribed, AlertTopics.wanted(preferences, prefix))

        for (topic in changes.unsubscribe) {
            if (attempt { messaging.unsubscribe(topic) }) subscribed = subscribed - topic
        }
        for (topic in changes.subscribe) {
            if (attempt { messaging.subscribe(topic) }) subscribed = subscribed + topic
        }
        store.setSubscribedTopics(subscribed)
    }

    // Catches everything on purpose: Firebase doesn't say what a failed topic change throws, and
    // none of it should crash the app when the next reconcile tries again.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun attempt(block: suspend () -> Unit): Boolean = try {
        block()
        true
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Topic change failed", e)
        false
    }

    private companion object {
        const val TAG = "LaunchAlerts"
    }
}
