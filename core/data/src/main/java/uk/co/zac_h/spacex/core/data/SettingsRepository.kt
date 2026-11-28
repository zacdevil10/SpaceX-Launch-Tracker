package uk.co.zac_h.spacex.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import javax.inject.Inject
import javax.inject.Singleton

/** The user's appearance settings, kept in the "settings" preferences DataStore. */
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

    private companion object {
        val NIGHT_MODE = intPreferencesKey("preferences_night_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("preferences_dynamic_color")
    }
}
