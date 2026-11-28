package uk.co.zac_h.spacex.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.core.ui.component.SpaceXAppBar
import uk.co.zac_h.spacex.core.ui.supportsDynamicTheming

/**
 * The Settings screen. It opens full screen over whichever destination is showing, and has room
 * for more sections (launch alerts next) than the dialog it replaced.
 */
@Composable
fun SettingsScreen(
    navigateUp: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenDebugTools: (() -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settingsUiState.collectAsStateWithLifecycle()

    SettingsScreen(
        settings = settings,
        navigateUp = navigateUp,
        modifier = modifier,
        onChangeDynamicColorPreference = viewModel::updateDynamicColorPreferences,
        onChangeDarkThemeConfig = viewModel::updateDarkThemeConfig,
        onChangeStagingAlerts = viewModel::updateStagingAlerts,
        onOpenDebugTools = onOpenDebugTools
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsUiState,
    navigateUp: () -> Unit,
    onChangeDynamicColorPreference: (useDynamicColor: Boolean) -> Unit,
    onChangeDarkThemeConfig: (darkThemeConfig: DarkThemeConfig) -> Unit,
    modifier: Modifier = Modifier,
    onChangeStagingAlerts: (subscribed: Boolean) -> Unit = {},
    /** Opens the debug tools. Null, and the row hidden, in release builds. */
    onOpenDebugTools: (() -> Unit)? = null,
    supportDynamicColor: Boolean = supportsDynamicTheming()
) {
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
                .padding(bottom = 16.dp)
        ) {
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
            if (settings.stagingAlerts != null || onOpenDebugTools != null) {
                SettingsSectionTitle(text = "Developer")
            }
            settings.stagingAlerts?.let { subscribed ->
                StagingAlertsRow(subscribed = subscribed, onChange = onChangeStagingAlerts)
            }
            onOpenDebugTools?.let { DebugToolsRow(onClick = it) }
        }
    }
}

/**
 * The dev build's switch for the staging Worker's alerts, sent with its `POST /test`. Turning it
 * on asks for the notification permission on Android 13 and later.
 */
@Composable
private fun StagingAlertsRow(
    subscribed: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onChange(true) }

    val turnOn = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onChange(true)
        }
    }

    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(
                value = subscribed,
                role = Role.Switch,
                onValueChange = { if (it) turnOn() else onChange(false) },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Staging alerts")
            Text(
                text = "Test alerts from the staging Worker. Dev builds only.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = subscribed, onCheckedChange = null)
    }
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
            settings = SettingsUiState(),
            navigateUp = {},
            onChangeDynamicColorPreference = {},
            onChangeDarkThemeConfig = {},
            supportDynamicColor = true
        )
    }
}
