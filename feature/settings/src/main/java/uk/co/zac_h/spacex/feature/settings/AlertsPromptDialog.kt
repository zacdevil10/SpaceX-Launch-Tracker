package uk.co.zac_h.spacex.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import uk.co.zac_h.spacex.core.ui.ComponentPreviews
import uk.co.zac_h.spacex.core.ui.R
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.settings.R as SettingsR

/**
 * The first-launch question, shown over the Launches screen on new installs. Turn on switches
 * both alerts on and, on Android 13+, shows the system permission prompt straight after, so that
 * prompt never appears without context. Either answer can be changed later in Settings.
 *
 * @param onAnswer called with true for Turn on, false for Not now.
 */
@Composable
fun AlertsPromptDialog(
    onAnswer: (turnOn: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The alerts stay on whatever the permission answer: if it's refused, Settings shows that
    // Android is blocking them and links to system settings.
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onAnswer(true) }

    AlertsPromptContent(
        onTurnOn = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                onAnswer(true)
            }
        },
        onNotNow = { onAnswer(false) },
        modifier = modifier,
    )
}

@Composable
private fun AlertsPromptContent(
    onTurnOn: () -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        // Back means Not now. A tap outside does nothing, because the question is only asked
        // once and a stray tap shouldn't answer it.
        onDismissRequest = onNotNow,
        properties = DialogProperties(dismissOnClickOutside = false),
        icon = { Icon(painter = painterResource(R.drawable.ic_rocket), contentDescription = null) },
        title = { Text(stringResource(SettingsR.string.alerts_prompt_title)) },
        text = { Text(stringResource(SettingsR.string.alerts_prompt_message)) },
        confirmButton = {
            TextButton(onClick = onTurnOn) {
                Text(stringResource(SettingsR.string.alerts_prompt_turn_on))
            }
        },
        dismissButton = {
            TextButton(onClick = onNotNow) {
                Text(stringResource(SettingsR.string.alerts_prompt_not_now))
            }
        },
        modifier = modifier,
    )
}

@ComponentPreviews
@Composable
private fun AlertsPromptPreview() {
    SpaceXTheme {
        AlertsPromptContent(onTurnOn = {}, onNotNow = {})
    }
}
