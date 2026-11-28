package uk.co.zac_h.spacex.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.model.AlertPreferences
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import javax.inject.Inject
import javax.inject.Singleton

/** The user's appearance and alert settings, kept in the "settings" preferences DataStore. */
@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    val darkThemeConfigFlow: Flow<DarkThemeConfig> = dataStore.data.map { preferences ->
        DarkThemeConfig.fromValue(preferences[NIGHT_MODE])
    }

    val useDynamicColorFlow: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[DYNAMIC_COLOR] ?: true
    }

    suspend fun setDarkThemeConfig(darkThemeConfig: DarkThemeConfig) {
        dataStore.edit { preferences ->
            preferences[NIGHT_MODE] = darkThemeConfig.value
        }
    }

    suspend fun setDynamicColorPreferences(useDynamicColor: Boolean) {
        dataStore.edit { preferences ->
            preferences[DYNAMIC_COLOR] = useDynamicColor
        }
    }

    val alertPreferencesFlow: Flow<AlertPreferences> = dataStore.data.map { preferences ->
        AlertPreferences(
            reminders = preferences[ALERT_REMINDERS] ?: false,
            changes = preferences[ALERT_CHANGES] ?: false,
        )
    }

    suspend fun setAlertPreferences(alertPreferences: AlertPreferences) {
        dataStore.edit { preferences ->
            preferences[ALERT_REMINDERS] = alertPreferences.reminders
            preferences[ALERT_CHANGES] = alertPreferences.changes
        }
    }

    /** The version of the first-launch alerts prompt the user answered, or null if none. */
    val alertsPromptVersionFlow: Flow<Int?> = dataStore.data.map { preferences ->
        preferences[ALERTS_PROMPT_VERSION]
    }

    suspend fun setAlertsPromptVersion(version: Int) {
        dataStore.edit { preferences ->
            preferences[ALERTS_PROMPT_VERSION] = version
        }
    }

    /** Records the prompt's answer and the chosen alerts in one write. */
    suspend fun answerAlertsPrompt(version: Int, alertPreferences: AlertPreferences) {
        dataStore.edit { preferences ->
            preferences[ALERTS_PROMPT_VERSION] = version
            preferences[ALERT_REMINDERS] = alertPreferences.reminders
            preferences[ALERT_CHANGES] = alertPreferences.changes
        }
    }

    private companion object {
        val NIGHT_MODE = intPreferencesKey("preferences_night_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("preferences_dynamic_color")
        val ALERT_REMINDERS = booleanPreferencesKey("alerts_reminders")
        val ALERT_CHANGES = booleanPreferencesKey("alerts_changes")
        val ALERTS_PROMPT_VERSION = intPreferencesKey("alerts_prompt_version")
    }
}
