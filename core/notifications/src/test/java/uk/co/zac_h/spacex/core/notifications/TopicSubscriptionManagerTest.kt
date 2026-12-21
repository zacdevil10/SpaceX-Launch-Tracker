package uk.co.zac_h.spacex.core.notifications

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import uk.co.zac_h.spacex.core.data.SettingsRepository
import uk.co.zac_h.spacex.core.model.AlertPreferences
import java.io.File

class TopicSubscriptionManagerTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun tearDown() = scope.cancel()

    private class FakeMessaging(
        val failing: Set<String> = emptySet(),
    ) : TopicMessaging {
        val calls = mutableListOf<String>()
        override suspend fun subscribe(topic: String) = record("+$topic", topic)
        override suspend fun unsubscribe(topic: String) = record("-$topic", topic)
        private fun record(
            call: String,
            topic: String,
        ) {
            calls += call
            if (topic in failing) error("offline")
        }
    }

    private fun dataStore(name: String) = PreferenceDataStoreFactory.create(
        scope = scope,
        produceFile = { File(folder.root, "$name.preferences_pb") },
    )

    private val settings = SettingsRepository(dataStore("settings"))
    private val store = AlertStore(dataStore("launch_alerts"))

    private fun manager(
        messaging: TopicMessaging,
        prefix: String = "",
    ) = TopicSubscriptionManager(settings, store, messaging, prefix)

    @Test
    fun `first run leaves every topic, so nothing from an older build lingers`() = runBlocking {
        val messaging = FakeMessaging()
        manager(messaging).reconcile(AlertPreferences())
        assertEquals(setOf("-all-t1h", "-all-changes"), messaging.calls.toSet())
        assertEquals(emptySet<String>(), store.subscribedTopics.first())
    }

    @Test
    fun `subscribes and unsubscribes only the difference`() = runBlocking {
        store.setSubscribedTopics(setOf("all-t1h"))
        val messaging = FakeMessaging()
        manager(messaging).reconcile(AlertPreferences(reminders = false, changes = true))
        assertEquals(listOf("-all-t1h", "+all-changes"), messaging.calls)
        assertEquals(setOf("all-changes"), store.subscribedTopics.first())

        messaging.calls.clear()
        manager(messaging).reconcile(AlertPreferences(reminders = false, changes = true))
        assertEquals(emptyList<String>(), messaging.calls)
    }

    @Test
    fun `dev builds subscribe with the staging prefix`() = runBlocking {
        store.setSubscribedTopics(emptySet())
        val messaging = FakeMessaging()
        manager(messaging, AlertTopics.STAGING_PREFIX).reconcile(AlertPreferences(true, true))
        assertEquals(setOf("+staging-all-t1h", "+staging-all-changes"), messaging.calls.toSet())
    }

    @Test
    fun `a failed topic is tried again next time`() = runBlocking {
        store.setSubscribedTopics(emptySet())
        manager(FakeMessaging(failing = setOf("all-t1h"))).reconcile(AlertPreferences(true, true))
        assertEquals(setOf("all-changes"), store.subscribedTopics.first())

        val retry = FakeMessaging()
        manager(retry).reconcile(AlertPreferences(true, true))
        assertEquals(listOf("+all-t1h"), retry.calls)
    }

    @Test
    fun `resubscribing ignores a record restored from another install`() = runBlocking {
        store.setSubscribedTopics(setOf("all-t1h", "all-changes"))
        val messaging = FakeMessaging()
        manager(messaging).reconcile(AlertPreferences(reminders = true), resubscribe = true)
        assertEquals(listOf("-all-changes", "+all-t1h"), messaging.calls)
        assertEquals(setOf("all-t1h"), store.subscribedTopics.first())
    }

    @Test
    fun `resubscribing with nothing recorded still subscribes what the settings want`() =
        runBlocking {
            val messaging = FakeMessaging()
            manager(messaging).reconcile(AlertPreferences(true, true), resubscribe = true)
            assertEquals(setOf("+all-t1h", "+all-changes"), messaging.calls.toSet())
            assertEquals(setOf("all-t1h", "all-changes"), store.subscribedTopics.first())
        }

    @Test
    fun `subscribes again at start, whatever the record says`() = runBlocking {
        settings.setAlertPreferences(AlertPreferences(reminders = true))
        store.setSubscribedTopics(setOf("all-t1h"))
        val messaging = FakeMessaging()
        val job = manager(messaging).start(scope)
        var waited = 0
        while ("+all-t1h" !in messaging.calls.toList() && waited < 2_000) {
            Thread.sleep(20)
            waited += 20
        }
        assertEquals(listOf("+all-t1h"), messaging.calls.toList())
        job.cancel()
    }

    @Test
    fun `follows the settings once started`() = runBlocking {
        store.setSubscribedTopics(emptySet())
        val messaging = FakeMessaging()
        val job = manager(messaging).start(scope)
        settings.setAlertPreferences(AlertPreferences(reminders = true))
        // The manager runs on another dispatcher, so wait for it to catch up.
        var waited = 0
        while (store.subscribedTopics.first() != setOf("all-t1h") && waited < 2_000) {
            Thread.sleep(20)
            waited += 20
        }
        assertEquals(setOf("all-t1h"), store.subscribedTopics.first())
        job.cancel()
    }
}
