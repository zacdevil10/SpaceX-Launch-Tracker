package uk.co.zac_h.spacex.core.notifications

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * What the alerts code keeps between deliveries, in its own DataStore file so it never touches
 * the user's settings: the keys of recent alerts, and the topics this install subscribed to.
 */
@Singleton
class AlertStore(
    private val dataStore: DataStore<Preferences>,
) {

    @Inject
    constructor(@ApplicationContext context: Context) : this(
        PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("launch_alerts") },
        ),
    )

    /**
     * Records [key] as shown. Returns false when it was shown before, so a repeat delivery is
     * dropped. The check and the write are one transaction, so two copies arriving together
     * can't both pass.
     */
    suspend fun markShown(key: String): Boolean {
        var isNew = false
        dataStore.edit { prefs ->
            val seen = prefs[SEEN]?.split(SEPARATOR)?.filter { it.isNotEmpty() }.orEmpty()
            val next = AlertRules.remember(seen, key) ?: return@edit
            prefs[SEEN] = next.joinToString(SEPARATOR)
            isNew = true
        }
        return isNew
    }

    /** The topics this install last subscribed to, or null before the first reconcile. */
    val subscribedTopics: Flow<Set<String>?> = dataStore.data.map { it[SUBSCRIBED] }

    suspend fun setSubscribedTopics(topics: Set<String>) {
        dataStore.edit { it[SUBSCRIBED] = topics }
    }

    private companion object {
        val SEEN = stringPreferencesKey("seen_alerts")
        val SUBSCRIBED = stringSetPreferencesKey("subscribed_topics")
        const val SEPARATOR = "\n"
    }
}
