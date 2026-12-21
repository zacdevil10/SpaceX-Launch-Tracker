package uk.co.zac_h.spacex

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.data.SettingsRepository
import uk.co.zac_h.spacex.core.model.AlertPreferences
import uk.co.zac_h.spacex.core.notifications.AlertsPrompt
import uk.co.zac_h.spacex.core.notifications.NotificationAccess
import uk.co.zac_h.spacex.feature.settings.SettingsUiState
import javax.inject.Inject

@HiltViewModel
class MainActivityViewModel @Inject constructor(
    private val repository: SettingsRepository,
    notificationAccess: NotificationAccess,
) : ViewModel() {

    val settings: Flow<SettingsUiState> = combine(
        repository.darkThemeConfigFlow,
        repository.useDynamicColorFlow,
    ) { darkThemeConfig, useDynamicColor ->
        SettingsUiState(
            useDynamicColor = useDynamicColor,
            darkThemeConfig = darkThemeConfig,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = SettingsUiState(),
    )

    private val _showAlertsPrompt = MutableStateFlow<Boolean?>(null)

    /** Whether to show the notifications prompt over the app; null until that's known. */
    val showAlertsPrompt: StateFlow<Boolean?> = _showAlertsPrompt.asStateFlow()

    init {
        viewModelScope.launch {
            val answered = repository.alertsPromptVersionFlow.first()
            _showAlertsPrompt.value = when (
                AlertsPrompt.decide(answered, notificationAccess.isUpdatedInstall())
            ) {
                AlertsPrompt.Decision.ASK -> true

                AlertsPrompt.Decision.SKIP_AND_RECORD -> {
                    repository.setAlertsPromptVersion(AlertsPrompt.VERSION)
                    false
                }

                AlertsPrompt.Decision.NONE -> false
            }
        }
    }

    /** Records the answer, turning both alerts on for Turn on and off for Not now. */
    fun answerAlertsPrompt(turnOn: Boolean) {
        _showAlertsPrompt.value = false
        viewModelScope.launch {
            repository.answerAlertsPrompt(
                version = AlertsPrompt.VERSION,
                alertPreferences = AlertPreferences(reminders = turnOn, changes = turnOn),
            )
        }
    }
}
