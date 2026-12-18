package uk.co.zac_h.spacex.feature.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.co.zac_h.spacex.core.billing.Tip
import uk.co.zac_h.spacex.core.billing.TipEvent
import uk.co.zac_h.spacex.core.billing.TipJarState
import uk.co.zac_h.spacex.core.billing.TipSize
import uk.co.zac_h.spacex.core.model.AlertPreferences
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import uk.co.zac_h.spacex.core.model.QuietHours
import uk.co.zac_h.spacex.core.ui.ComponentPreviews
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.core.ui.supportsDynamicTheming
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import uk.co.zac_h.spacex.core.ui.R as UiR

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
private val GROUP_SPACING = 16.dp

/** The free alert settings, each a switch. */
enum class AlertKind {
    REMINDERS,
    CHANGES;

    fun set(preferences: AlertPreferences, on: Boolean): AlertPreferences = when (this) {
        REMINDERS -> preferences.copy(reminders = on)
        CHANGES -> preferences.copy(changes = on)
    }
}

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
                val minutes = QuietHours.minutesOf(hour, minute)
                onChangeQuietHours(edge.set(settings.quietHours, minutes))
                editingEdge = null
            },
            onDismiss = { editingEdge = null }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            SettingsAppBar(
                title = stringResource(R.string.menu_settings),
                navigateUp = navigateUp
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
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            SettingsSectionTitle(text = stringResource(R.string.settings_alerts_title))
            SettingsGroup {
                SettingsSwitchRow(
                    text = stringResource(R.string.settings_alerts_reminders),
                    description = stringResource(R.string.settings_alerts_reminders_description),
                    checked = settings.remindersShown,
                    onCheckedChange = { onChangeAlert(AlertKind.REMINDERS, it) }
                )
                SettingsSwitchRow(
                    text = stringResource(R.string.settings_alerts_changes),
                    description = stringResource(R.string.settings_alerts_changes_description),
                    checked = settings.changesShown,
                    onCheckedChange = { onChangeAlert(AlertKind.CHANGES, it) }
                )
                if (settings.alertsBlocked || showAllowNotifications) {
                    AllowNotificationsRow(onClick = onOpenNotificationSettings)
                }
            }
            Spacer(Modifier.height(GROUP_SPACING))
            SettingsGroup {
                SettingsSwitchRow(
                    text = stringResource(R.string.settings_quiet_hours),
                    description = stringResource(R.string.settings_quiet_hours_description),
                    checked = settings.quietHours.enabled,
                    onCheckedChange = {
                        onChangeQuietHours(settings.quietHours.copy(enabled = it))
                    }
                )
                AnimatedVisibility(
                    visible = settings.quietHours.enabled
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(RowGap)
                    ) {
                        QuietHoursEdge.entries.forEach { edge ->
                            SettingsValueRow(
                                text = stringResource(edge.label),
                                value = formatTime(edge.time(settings.quietHours), is24Hour),
                                onClick = { editingEdge = edge }
                            )
                        }
                    }
                }
            }

            SettingsSectionTitle(text = stringResource(R.string.theme_label))
            if (supportDynamicColor) {
                SettingsGroup {
                    SettingsSwitchRow(
                        text = stringResource(R.string.settings_dynamic_color),
                        description = stringResource(R.string.settings_dynamic_color_description),
                        checked = settings.useDynamicColor,
                        onCheckedChange = onChangeDynamicColorPreference
                    )
                }
                Spacer(Modifier.height(GROUP_SPACING))
            }
            SettingsGroup(Modifier.selectableGroup()) {
                DarkThemeChoice.entries.forEach { choice ->
                    SettingsChoiceRow(
                        text = stringResource(choice.label),
                        selected = settings.darkThemeConfig == choice.config,
                        onClick = { onChangeDarkThemeConfig(choice.config) }
                    )
                }
            }

            SettingsSectionTitle(text = stringResource(R.string.settings_support_title))
            SupportGroup(tipJar = tipJar, tipEvent = tipEvent, onTip = onTip)

            onOpenDebugTools?.let {
                SettingsSectionTitle(text = stringResource(R.string.settings_developer_title))
                SettingsGroup { DebugToolsRow(onClick = it) }
            }
        }
    }
}

/** The dark mode choices, in the order they are listed. */
private enum class DarkThemeChoice(val config: DarkThemeConfig, @StringRes val label: Int) {
    SYSTEM(DarkThemeConfig.FOLLOW_SYSTEM, R.string.settings_dark_mode_system),
    LIGHT(DarkThemeConfig.LIGHT, R.string.settings_dark_mode_light),
    DARK(DarkThemeConfig.DARK, R.string.settings_dark_mode_dark)
}

@Composable
fun SettingsAppBar(title: String, navigateUp: () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            FilledTonalIconButton(
                onClick = navigateUp,
                modifier = Modifier.padding(horizontal = 8.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(UiR.string.navigate_up_description)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}

/** The two ends of quiet hours, each set with the time picker. */
enum class QuietHoursEdge(@StringRes val label: Int) {
    START(R.string.settings_quiet_hours_from),
    END(R.string.settings_quiet_hours_until);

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
private fun formatTime(
    time: LocalTime,
    is24Hour: Boolean,
    locale: Locale = Locale.getDefault()
): String = time.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale))

/** The Material time picker for one end of quiet hours. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietHoursTimeDialog(
    edge: QuietHoursEdge,
    initial: LocalTime,
    is24Hour: Boolean,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = is24Hour
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (edge == QuietHoursEdge.START) {
                        R.string.settings_quiet_hours_start_title
                    } else {
                        R.string.settings_quiet_hours_end_title
                    }
                )
            )
        },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text(stringResource(R.string.settings_dialog_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_dialog_cancel))
            }
        }
    )
}

/** Shown when Android is blocking alerts the user wants: opens the app's notification settings. */
@Composable
private fun AllowNotificationsRow(onClick: () -> Unit) {
    SettingsRow(interaction = Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_alerts_blocked),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            Text(
                text = stringResource(R.string.settings_alerts_allow),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

/**
 * Tips through Google Play, each a row showing its price, or the Buy Me a Coffee link for installs
 * from elsewhere.
 */
@Composable
private fun SupportGroup(tipJar: TipJarState, tipEvent: TipEvent?, onTip: (Tip) -> Unit) {
    val uriHandler = LocalUriHandler.current
    SettingsGroup {
        SupportMessageRow(text = stringResource(R.string.settings_support_description))
        when (tipJar) {
            TipJarState.Loading -> SupportMessageRow(
                text = stringResource(R.string.settings_tips_loading)
            )

            is TipJarState.Ready -> tipJar.tips.forEach { tip ->
                SettingsValueRow(
                    text = stringResource(tip.size.label),
                    value = tip.price,
                    onClick = { onTip(tip) }
                )
            }

            TipJarState.Unavailable -> SupportMessageRow(
                text = stringResource(R.string.settings_tips_unavailable)
            )

            TipJarState.NotFromPlay -> SettingsRow(
                interaction = Modifier.clickable(role = Role.Button) {
                    uriHandler.openUri(BUY_ME_A_COFFEE_URL)
                }
            ) {
                SettingsRowText(
                    title = stringResource(R.string.settings_buy_me_a_coffee),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (tipEvent != null) {
            SupportMessageRow(
                text = stringResource(
                    when (tipEvent) {
                        TipEvent.THANK_YOU -> R.string.settings_tip_thank_you
                        TipEvent.PENDING -> R.string.settings_tip_pending
                        TipEvent.FAILED -> R.string.settings_tip_failed
                    }
                ),
                color = if (tipEvent == TipEvent.FAILED) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}

/** A row of plain text in the support group: what tips are for, or how the last one went. */
@Composable
private fun SupportMessageRow(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    SettingsRow {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            modifier = Modifier.weight(1f)
        )
    }
}

@get:StringRes
private val TipSize.label: Int
    get() = when (this) {
        TipSize.SMALL -> R.string.settings_tip_small
        TipSize.MEDIUM -> R.string.settings_tip_medium
        TipSize.LARGE -> R.string.settings_tip_large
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
    SettingsValueRow(
        text = stringResource(R.string.settings_debug_tools),
        value = stringResource(R.string.settings_debug_tools_description),
        onClick = onClick
    )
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
            tipJar = PreviewTips
        )
    }
}

private val PreviewTips = TipJarState.Ready(
    listOf(
        Tip("tip_small", TipSize.SMALL, "£1.99"),
        Tip("tip_medium", TipSize.MEDIUM, "£4.99"),
        Tip("tip_large", TipSize.LARGE, "£9.99")
    )
)

/** The support group on its own background, since it sits below the fold of the screen preview. */
@Composable
private fun SupportGroupPreview(tipJar: TipJarState, tipEvent: TipEvent? = null) {
    SpaceXTheme {
        Column(
            Modifier
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(16.dp)
        ) {
            SupportGroup(tipJar = tipJar, tipEvent = tipEvent, onTip = {})
        }
    }
}

@ComponentPreviews
@Composable
private fun SupportGroupTipsPreview() {
    SupportGroupPreview(tipJar = PreviewTips, tipEvent = TipEvent.THANK_YOU)
}

@ComponentPreviews
@Composable
private fun SupportGroupNotFromPlayPreview() {
    SupportGroupPreview(tipJar = TipJarState.NotFromPlay)
}
