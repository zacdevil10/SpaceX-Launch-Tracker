package uk.co.zac_h.spacex.feature.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.co.zac_h.spacex.core.billing.Tip
import uk.co.zac_h.spacex.core.billing.TipEvent
import uk.co.zac_h.spacex.core.billing.TipJarState
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import uk.co.zac_h.spacex.core.ui.supportsDynamicTheming

@Composable
fun SettingsDialog(
    onDismiss: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val theme by viewModel.settingsUiState.collectAsStateWithLifecycle()
    val tipJar by viewModel.tipJarState.collectAsStateWithLifecycle()
    val tipEvent by viewModel.tipEvent.collectAsStateWithLifecycle()
    val context = LocalContext.current

    SettingsDialog(
        settings = theme,
        tipJar = tipJar,
        tipEvent = tipEvent,
        onDismiss = onDismiss,
        onChangeDynamicColorPreference = viewModel::updateDynamicColorPreferences,
        onChangeDarkThemeConfig = viewModel::updateDarkThemeConfig,
        onTip = { tip -> context.findActivity()?.let { viewModel.tip(it, tip) } }
    )
}

@Composable
fun SettingsDialog(
    settings: SettingsUiState,
    supportDynamicColor: Boolean = supportsDynamicTheming(),
    tipJar: TipJarState = TipJarState.Loading,
    tipEvent: TipEvent? = null,
    onDismiss: () -> Unit,
    onChangeDynamicColorPreference: (useDynamicColor: Boolean) -> Unit,
    onChangeDarkThemeConfig: (darkThemeConfig: DarkThemeConfig) -> Unit,
    onTip: (Tip) -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = {
            Text("Settings")
        },
        text = {
            HorizontalDivider()
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
            ) {
                SettingsDialogSectionTitle(text = "Theme")
                AnimatedVisibility(visible = supportDynamicColor) {
                    Column {
                        SettingsDialogSectionTitle(text = "Use Dynamic Color")
                        Column(Modifier.selectableGroup()) {
                            SettingsDialogThemeChooserRow(
                                text = "Yes",
                                selected = settings.useDynamicColor,
                                onClick = { onChangeDynamicColorPreference(true) },
                            )
                            SettingsDialogThemeChooserRow(
                                text = "No",
                                selected = !settings.useDynamicColor,
                                onClick = { onChangeDynamicColorPreference(false) },
                            )
                        }
                    }
                }
                SettingsDialogSectionTitle(text = "Dark Mode Preferences")
                Column(Modifier.selectableGroup()) {
                    SettingsDialogThemeChooserRow(
                        text = "System default",
                        selected = settings.darkThemeConfig == DarkThemeConfig.FOLLOW_SYSTEM,
                        onClick = { onChangeDarkThemeConfig(DarkThemeConfig.FOLLOW_SYSTEM) },
                    )
                    SettingsDialogThemeChooserRow(
                        text = "Light",
                        selected = settings.darkThemeConfig == DarkThemeConfig.LIGHT,
                        onClick = { onChangeDarkThemeConfig(DarkThemeConfig.LIGHT) },
                    )
                    SettingsDialogThemeChooserRow(
                        text = "Dark",
                        selected = settings.darkThemeConfig == DarkThemeConfig.DARK,
                        onClick = { onChangeDarkThemeConfig(DarkThemeConfig.DARK) },
                    )
                }
                SettingsDialogSectionTitle(text = "Support the App")
                SupportSection(tipJar = tipJar, tipEvent = tipEvent, onTip = onTip)
            }
        },
        confirmButton = {
            Text(
                text = "OK",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .clickable { onDismiss() }
            )
        }
    )
}

@Composable
private fun SupportSection(
    tipJar: TipJarState,
    tipEvent: TipEvent?,
    onTip: (Tip) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    Column {
        Text(
            text = "The app is free with no ads. If you find it useful, a tip helps cover its running costs.",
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

            TipJarState.Unavailable -> SupportStatus(text = "Tips aren't available right now. Please try again later.")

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
                    TipEvent.PENDING -> "Your tip is pending. It will go through once the payment completes."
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

@Composable
private fun SettingsDialogSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

@Composable
fun SettingsDialogThemeChooserRow(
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
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}
