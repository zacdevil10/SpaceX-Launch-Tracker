package uk.co.zac_h.spacex.feature.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.Manifest
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.co.zac_h.spacex.core.billing.Tip
import uk.co.zac_h.spacex.core.billing.TipEvent
import uk.co.zac_h.spacex.core.billing.TipJarState
import uk.co.zac_h.spacex.core.model.AlertPreferences
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import uk.co.zac_h.spacex.core.model.QuietHours
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.core.ui.component.SpaceXAppBar
import uk.co.zac_h.spacex.core.ui.supportsDynamicTheming
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The Settings screen. It opens full screen over whichever destination is showing, and has room
 * for more sections than the dialog it replaced.
 */
@Composable
fun SettingsScreen(
    navigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDebugTools: (() -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settingsUiState.collectAsStateWithLifecycle()
    val tipJar by viewModel.tipJarState.collectAsStateWithLifecycle()
    val tipEvent by viewModel.tipEvent.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // The user may have changed notifications in system settings while away.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshNotificationAccess() }

    // Turning an alert on asks for the notification permission first on Android 13+. If it's
    // refused the switch stays off and a row offers system settings instead.
    var pendingAlert by rememberSaveable { mutableStateOf<AlertKind?>(null) }
    var permissionRefused by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val alert = pendingAlert
        pendingAlert = null
        viewModel.refreshNotificationAccess()
        if (granted && alert != null) {
            viewModel.updateAlerts { alert.set(it, true) }
        } else {
            permissionRefused = true
        }
    }

    SettingsScreen(
        settings = settings,
        navigateUp = navigateUp,
        modifier = modifier,
        onChangeDynamicColorPreference = viewModel::updateDynamicColorPreferences,
        onChangeDarkThemeConfig = viewModel::updateDarkThemeConfig,
        tipJar = tipJar,
        tipEvent = tipEvent,
        onTip = { tip -> context.findActivity()?.let { viewModel.tip(it, tip) } },
        showAllowNotifications = permissionRefused && !settings.notificationAccess.appAllowed,
        onChangeAlert = { alert, on ->
            if (on && viewModel.needsNotificationPermission &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                pendingAlert = alert
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.updateAlerts { alert.set(it, on) }
            }
        },
        onOpenNotificationSettings = {
            context.startActivity(viewModel.notificationSettingsIntent)
        },
        onChangeQuietHours = { quietHours -> viewModel.updateQuietHours { quietHours } },
        onOpenDebugTools = onOpenDebugTools
    )
}

private val SETTINGS_MAX_WIDTH = 720.dp

/** The free alert settings, each a switch. */
enum class AlertKind {
    REMINDERS,
    CHANGES;

    fun set(preferences: AlertPreferences, on: Boolean): AlertPreferences = when (this) {
        REMINDERS -> preferences.copy(reminders = on)
        CHANGES -> preferences.copy(changes = on)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsUiState,
    navigateUp: () -> Unit,
    onChangeDynamicColorPreference: (useDynamicColor: Boolean) -> Unit,
    onChangeDarkThemeConfig: (darkThemeConfig: DarkThemeConfig) -> Unit,
    modifier: Modifier = Modifier,
    showAllowNotifications: Boolean = false,
    onChangeAlert: (alert: AlertKind, on: Boolean) -> Unit = { _, _ -> },
    onOpenNotificationSettings: () -> Unit = {},
    onChangeQuietHours: (QuietHours) -> Unit = {},
    is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
    /** Opens the debug tools. Null, and the row hidden, in release builds. */
    onOpenDebugTools: (() -> Unit)? = null,
    supportDynamicColor: Boolean = supportsDynamicTheming(),
    tipJar: TipJarState = TipJarState.Loading,
    tipEvent: TipEvent? = null,
    onTip: (Tip) -> Unit = {}
) {
    // Which end of quiet hours the time picker is open for, if any.
    var editingEdge by rememberSaveable { mutableStateOf<QuietHoursEdge?>(null) }
    editingEdge?.let { edge ->
        QuietHoursTimeDialog(
            edge = edge,
            initial = edge.time(settings.quietHours),
            is24Hour = is24Hour,
            onConfirm = { hour, minute ->
                onChangeQuietHours(edge.set(settings.quietHours, QuietHours.minutesOf(hour, minute)))
                editingEdge = null
            },
            onDismiss = { editingEdge = null }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SpaceXAppBar(
                label = "Settings",
                navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
                navigationIconAction = navigateUp
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // On a wide window the rows stay a readable width, centred, so a switch isn't a
                // screen's width away from its label.
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = SETTINGS_MAX_WIDTH)
                .padding(bottom = 16.dp)
        ) {
            SettingsSectionTitle(text = "Launch alerts")
            SettingsSwitchRow(
                text = "Launch reminders",
                description = "An hour before each launch with a confirmed time",
                checked = settings.remindersShown,
                onCheckedChange = { onChangeAlert(AlertKind.REMINDERS, it) }
            )
            SettingsSwitchRow(
                text = "Scrubs and new dates",
                description = "When a launch is scrubbed or moves to a new date",
                checked = settings.changesShown,
                onCheckedChange = { onChangeAlert(AlertKind.CHANGES, it) }
            )
            if (settings.alertsBlocked || showAllowNotifications) {
                AllowNotificationsRow(onClick = onOpenNotificationSettings)
            }
            SettingsSwitchRow(
                text = "Quiet hours",
                description = "Alerts still arrive, without sound or vibration",
                checked = settings.quietHours.enabled,
                onCheckedChange = { onChangeQuietHours(settings.quietHours.copy(enabled = it)) }
            )
            if (settings.quietHours.enabled) {
                QuietHoursEdge.entries.forEach { edge ->
                    SettingsValueRow(
                        text = edge.label,
                        value = formatTime(edge.time(settings.quietHours), is24Hour),
                        onClick = { editingEdge = edge }
                    )
                }
            }

            SettingsSectionTitle(text = "Theme")
            if (supportDynamicColor) {
                SettingsSubtitle(text = "Use Dynamic Color")
                Column(Modifier.selectableGroup()) {
                    SettingsChoiceRow(
                        text = "Yes",
                        selected = settings.useDynamicColor,
                        onClick = { onChangeDynamicColorPreference(true) }
                    )
                    SettingsChoiceRow(
                        text = "No",
                        selected = !settings.useDynamicColor,
                        onClick = { onChangeDynamicColorPreference(false) }
                    )
                }
            }
            SettingsSubtitle(text = "Dark Mode Preferences")
            Column(Modifier.selectableGroup()) {
                SettingsChoiceRow(
                    text = "System default",
                    selected = settings.darkThemeConfig == DarkThemeConfig.FOLLOW_SYSTEM,
                    onClick = { onChangeDarkThemeConfig(DarkThemeConfig.FOLLOW_SYSTEM) }
                )
                SettingsChoiceRow(
                    text = "Light",
                    selected = settings.darkThemeConfig == DarkThemeConfig.LIGHT,
                    onClick = { onChangeDarkThemeConfig(DarkThemeConfig.LIGHT) }
                )
                SettingsChoiceRow(
                    text = "Dark",
                    selected = settings.darkThemeConfig == DarkThemeConfig.DARK,
                    onClick = { onChangeDarkThemeConfig(DarkThemeConfig.DARK) }
                )
            }
            SettingsSectionTitle(text = "Support the App")
            SupportSection(tipJar = tipJar, tipEvent = tipEvent, onTip = onTip)
            onOpenDebugTools?.let {
                SettingsSectionTitle(text = "Developer")
                DebugToolsRow(onClick = it)
            }
        }
    }
}

/** A setting that's on or off. The whole row is the touch target. */
@Composable
private fun SettingsSwitchRow(
    text: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text)
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** The two ends of quiet hours, each set with the time picker. */
enum class QuietHoursEdge(val label: String) {
    START("From"),
    END("Until");

    fun time(quietHours: QuietHours): LocalTime = when (this) {
        START -> quietHours.start
        END -> quietHours.end
    }

    fun set(quietHours: QuietHours, minutes: Int): QuietHours = when (this) {
        START -> quietHours.copy(startMinutes = minutes)
        END -> quietHours.copy(endMinutes = minutes)
    }
}

/** A time as the phone shows it elsewhere: 23:00, or 11:00 pm on a 12-hour clock. */
private fun formatTime(time: LocalTime, is24Hour: Boolean, locale: Locale = Locale.getDefault()): String =
    time.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale))

/** A setting that shows its value and opens something to change it. */
@Composable
private fun SettingsValueRow(
    text: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f))
        Spacer(Modifier.width(16.dp))
        Text(
            text = value,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** The Material time picker for one end of quiet hours. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietHoursTimeDialog(
    edge: QuietHoursEdge,
    initial: LocalTime,
    is24Hour: Boolean,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = is24Hour
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (edge == QuietHoursEdge.START) "Quiet hours start" else "Quiet hours end")
        },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/** Shown when Android is blocking alerts the user wants: opens the app's notification settings. */
@Composable
private fun AllowNotificationsRow(onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Notifications are off for this app in Android settings, so alerts can't be shown.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
        TextButton(onClick = onClick, contentPadding = PaddingValues(0.dp)) {
            Text("Allow in system settings")
        }
    }
}

/** Tips through Google Play, or the Buy Me a Coffee link for installs from elsewhere. */
@Composable
private fun SupportSection(
    tipJar: TipJarState,
    tipEvent: TipEvent?,
    onTip: (Tip) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    Column(Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = "The app is free with no ads. If you find it useful, a tip helps cover its " +
                "running costs.",
            style = MaterialTheme.typography.bodyMedium
        )
        when (tipJar) {
            TipJarState.Loading -> SupportStatus(text = "Loading tips…")

            is TipJarState.Ready -> tipJar.tips.forEach { tip ->
                OutlinedButton(
                    onClick = { onTip(tip) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text("${tip.name} · ${tip.price}")
                }
            }

            TipJarState.Unavailable -> SupportStatus(
                text = "Tips aren't available right now. Please try again later."
            )

            TipJarState.NotFromPlay -> OutlinedButton(
                onClick = { uriHandler.openUri(BUY_ME_A_COFFEE_URL) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text("Buy me a coffee")
            }
        }
        if (tipEvent != null) {
            Text(
                text = when (tipEvent) {
                    TipEvent.THANK_YOU -> "Thank you for supporting the app!"
                    TipEvent.PENDING ->
                        "Your tip is pending. It will go through once the payment completes."
                    TipEvent.FAILED -> "Something went wrong, so the tip didn't go through."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (tipEvent == TipEvent.FAILED) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun SupportStatus(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
}

private const val BUY_ME_A_COFFEE_URL = "https://www.buymeacoffee.com/spacexlaunch"

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Opens the debug tools screen. Debug builds only. */
@Composable
private fun DebugToolsRow(onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("Debug tools")
        Text(
            text = "Switch the Launch Library server. Debug builds only.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** A section heading, such as Theme. */
@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
            .semantics { heading() }
    )
}

/** The question a group of choices answers, such as Dark Mode Preferences. */
@Composable
private fun SettingsSubtitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

/** One choice in a group of radio buttons. The whole row is the touch target. */
@Composable
fun SettingsChoiceRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Spacer(Modifier.width(16.dp))
        Text(text)
    }
}

@DevicePreviews
@Composable
private fun SettingsScreenPreview() {
    SpaceXTheme {
        SettingsScreen(
            settings = SettingsUiState(quietHours = QuietHours(enabled = true)),
            navigateUp = {},
            onChangeDynamicColorPreference = {},
            onChangeDarkThemeConfig = {},
            supportDynamicColor = true,
            tipJar = TipJarState.Ready(
                listOf(
                    Tip("tip_small", "Small tip", "£1.99"),
                    Tip("tip_medium", "Medium tip", "£4.99"),
                    Tip("tip_large", "Large tip", "£9.99")
                )
            )
        )
    }
}
