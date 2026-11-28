package uk.co.zac_h.spacex.feature.settings

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.billing.Tip
import uk.co.zac_h.spacex.core.billing.TipEvent
import uk.co.zac_h.spacex.core.billing.TipJar
import uk.co.zac_h.spacex.core.billing.TipJarState
import uk.co.zac_h.spacex.core.data.SettingsRepository
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import uk.co.zac_h.spacex.core.notifications.StagingAlerts
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    val repository: SettingsRepository,
    private val tipJar: TipJar,
    private val stagingAlerts: StagingAlerts
) : ViewModel() {

    val settingsUiState: StateFlow<SettingsUiState> = combine(
        repository.darkThemeConfigFlow,
        repository.useDynamicColorFlow,
        stagingAlerts.isSubscribed
    ) { darkThemeConfig, useDynamicColor, stagingSubscribed ->
        SettingsUiState(
            useDynamicColor = useDynamicColor,
            darkThemeConfig = darkThemeConfig,
            stagingAlerts = if (stagingAlerts.isAvailable) stagingSubscribed else null
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = SettingsUiState()
    )

    val tipJarState: StateFlow<TipJarState> = tipJar.state

    private val _tipEvent = MutableStateFlow<TipEvent?>(null)

    /** The result of the last tip, shown under the tip buttons until the next one. */
    val tipEvent: StateFlow<TipEvent?> = _tipEvent.asStateFlow()

    init {
        tipJar.refresh()
        viewModelScope.launch {
            tipJar.events.collect { _tipEvent.value = it }
        }
    }

    fun updateDarkThemeConfig(darkThemeConfig: DarkThemeConfig) {
        viewModelScope.launch {
            repository.setDarkThemeConfig(darkThemeConfig)
        }
    }

    fun updateStagingAlerts(subscribed: Boolean) {
        viewModelScope.launch {
            stagingAlerts.setSubscribed(subscribed)
        }
    }

    fun updateDynamicColorPreferences(useDynamicColor: Boolean) {
        viewModelScope.launch {
            repository.setDynamicColorPreferences(useDynamicColor)
        }
    }

    fun tip(activity: Activity, tip: Tip) {
        _tipEvent.value = null
        tipJar.buy(activity, tip)
    }
}

data class SettingsUiState(
    val useDynamicColor: Boolean = true,
    val darkThemeConfig: DarkThemeConfig = DarkThemeConfig.FOLLOW_SYSTEM,
    /** Whether the dev build is on the staging alert topics; null where there's no switch. */
    val stagingAlerts: Boolean? = null
)
