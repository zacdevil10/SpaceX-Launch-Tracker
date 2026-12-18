package uk.co.zac_h.spacex.debug

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.settings.SettingsAppBar
import uk.co.zac_h.spacex.feature.settings.SettingsChoiceRow
import uk.co.zac_h.spacex.feature.settings.SettingsGroup
import uk.co.zac_h.spacex.network.LaunchLibraryEnvironment
import kotlin.system.exitProcess

@Composable
fun DebugToolsScreen(
    navigateUp: () -> Unit,
    viewModel: DebugToolsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    DebugToolsScreen(
        state = state,
        navigateUp = navigateUp,
        onChangeLaunchLibraryEnvironment = { environment ->
            viewModel.setLaunchLibraryEnvironment(environment) { restartApp(context) }
        }
    )
}

/**
 * Each tool is a section here. To add one, add its setting to DebugSettings, its value to
 * [DebugToolsUiState], and a section below.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugToolsScreen(
    state: DebugToolsUiState?,
    navigateUp: () -> Unit,
    onChangeLaunchLibraryEnvironment: (LaunchLibraryEnvironment) -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            SettingsAppBar(
                title = "Debug tools",
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // The same readable width as Settings on a wide window.
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 720.dp)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            if (state != null) {
                LaunchLibraryEnvironmentSection(
                    selected = state.launchLibraryEnvironment,
                    onChange = onChangeLaunchLibraryEnvironment
                )
            }
        }
    }
}

@Composable
private fun LaunchLibraryEnvironmentSection(
    selected: LaunchLibraryEnvironment,
    onChange: (LaunchLibraryEnvironment) -> Unit
) {
    Text(
        text = "Launch Library server",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 4.dp)
            .semantics { heading() }
    )
    Text(
        text = "Switching clears the database and restarts the app.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
    SettingsGroup(Modifier.selectableGroup()) {
        LaunchLibraryEnvironment.entries.forEach { environment ->
            SettingsChoiceRow(
                text = environment.label,
                selected = environment == selected,
                onClick = { onChange(environment) }
            )
        }
    }
}

/** Relaunches the app in a fresh process, so nothing from before the switch stays in memory. */
private fun restartApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
    context.startActivity(Intent.makeRestartActivityTask(intent.component))
    exitProcess(0)
}

@DevicePreviews
@Composable
private fun DebugToolsScreenPreview() {
    SpaceXTheme {
        DebugToolsScreen(
            state = DebugToolsUiState(launchLibraryEnvironment = LaunchLibraryEnvironment.DEVELOPMENT),
            navigateUp = {},
            onChangeLaunchLibraryEnvironment = {}
        )
    }
}
