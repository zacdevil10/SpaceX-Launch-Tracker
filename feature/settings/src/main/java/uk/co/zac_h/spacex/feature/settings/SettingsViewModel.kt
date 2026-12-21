package uk.co.zac_h.spacex.feature.settings

import android.app.Activity
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.billing.Tip
import uk.co.zac_h.spacex.core.billing.TipEvent
import uk.co.zac_h.spacex.core.billing.TipJar
import uk.co.zac_h.spacex.core.billing.TipJarState
import uk.co.zac_h.spacex.core.data.SettingsRepository
import uk.co.zac_h.spacex.core.model.AlertPreferences
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import uk.co.zac_h.spacex.core.model.QuietHours
import uk.co.zac_h.spacex.core.notifications.NotificationAccess
import uk.co.zac_h.spacex.core.notifications.NotificationAccessState
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    val repository: SettingsRepository,
    private val tipJar: TipJar,
    private val notificationAccess: NotificationAccess,
) : ViewModel() {

    private val access = MutableStateFlow(notificationAccess.state())

    val settingsUiState: StateFlow<SettingsUiState> = combine(
        repository.darkThemeConfigFlow,
        repository.useDynamicColorFlow,
        repository.alertPreferencesFlow,
        repository.quietHoursFlow,
        access,
    ) { darkThemeConfig, useDynamicColor, alerts, quietHours, access ->
        SettingsUiState(
            useDynamicColor = useDynamicColor,
            darkThemeConfig = darkThemeConfig,
            alerts = alerts,
            quietHours = quietHours,
            notificationAccess = access,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(),
        initialValue = SettingsUiState(),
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

    /** True on Android 13+ until the notification permission is granted. */
    val needsNotificationPermission: Boolean
        get() = notificationAccess.needsPermission()

    val notificationSettingsIntent: Intent
        get() = notificationAccess.settingsIntent()

    /** Reads what Android allows again, for when the user comes back from system settings. */
    fun refreshNotificationAccess() {
        access.value = notificationAccess.state()
    }

    fun updateAlerts(change: (AlertPreferences) -> AlertPreferences) {
        refreshNotificationAccess()
        viewModelScope.launch {
            repository.setAlertPreferences(change(repository.alertPreferencesFlow.first()))
        }
    }

    fun updateQuietHours(change: (QuietHours) -> QuietHours) {
        viewModelScope.launch {
            repository.setQuietHours(change(repository.quietHoursFlow.first()))
        }
    }

    fun updateDarkThemeConfig(darkThemeConfig: DarkThemeConfig) {
        viewModelScope.launch {
            repository.setDarkThemeConfig(darkThemeConfig)
        }
    }

    fun updateDynamicColorPreferences(useDynamicColor: Boolean) {
        viewModelScope.launch {
            repository.setDynamicColorPreferences(useDynamicColor)
        }
    }

    fun tip(
        activity: Activity,
        tip: Tip,
    ) {
        _tipEvent.value = null
        tipJar.buy(activity, tip)
    }
}

data class SettingsUiState(
    val useDynamicColor: Boolean = true,
    val darkThemeConfig: DarkThemeConfig = DarkThemeConfig.FOLLOW_SYSTEM,
    val alerts: AlertPreferences = AlertPreferences(),
    val quietHours: QuietHours = QuietHours(),
    val notificationAccess: NotificationAccessState = NotificationAccessState(),
) {
    /** Shown as on only when the setting is on and Android will actually show it. */
    val remindersShown: Boolean
        get() = alerts.reminders && notificationAccess.appAllowed &&
            notificationAccess.remindersChannelOn

    val changesShown: Boolean
        get() = alerts.changes && notificationAccess.appAllowed &&
            notificationAccess.changesChannelOn

    /** An alert the user turned on that Android is blocking. */
    val alertsBlocked: Boolean
        get() = (alerts.reminders && !remindersShown) || (alerts.changes && !changesShown)
}
