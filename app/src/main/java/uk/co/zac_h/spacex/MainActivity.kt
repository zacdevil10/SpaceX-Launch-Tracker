package uk.co.zac_h.spacex

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.feature.settings.AlertsPromptDialog
import uk.co.zac_h.spacex.feature.settings.SettingsUiState

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainActivityViewModel by viewModels()

    /** A deep link the activity was opened with, until the navigation has opened it. */
    private var deepLink: DeepLink? by mutableStateOf(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Only a fresh start: after a rotation the linked page is already on the back stack.
        if (savedInstanceState == null) deepLink = intent.deepLink()

        var settings: SettingsUiState by mutableStateOf(SettingsUiState())

        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    isSystemInDarkTheme(),
                    viewModel.settings,
                ) { darkTheme, settings ->
                    ThemeSettings(
                        darkTheme,
                        settings,
                    )
                }
                    .onEach { settings = it.settingsUiState }
                    .map {
                        when (it.settingsUiState.darkThemeConfig) {
                            DarkThemeConfig.LIGHT -> false
                            DarkThemeConfig.DARK -> true
                            DarkThemeConfig.FOLLOW_SYSTEM -> it.darkTheme
                        }
                    }
                    .distinctUntilChanged()
                    .collect { darkTheme ->
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.auto(
                                lightScrim = android.graphics.Color.TRANSPARENT,
                                darkScrim = android.graphics.Color.TRANSPARENT,
                            ) { darkTheme },
                            navigationBarStyle = SystemBarStyle.auto(
                                lightScrim = lightScrim,
                                darkScrim = darkScrim,
                            ) { darkTheme },
                        )
                    }
            }
        }

        setContent {
            SpaceXTheme(
                darkTheme = shouldUseDarkTheme(settings.darkThemeConfig),
                dynamicColor = settings.useDynamicColor,
            ) {
                Content()
            }
        }
    }

    /** The app, with the launch alerts question over it when that is due. */
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    @Composable
    private fun Content() {
        val windowSize = calculateWindowSizeClass(this)
        val showAlertsPrompt by viewModel.showAlertsPrompt.collectAsStateWithLifecycle()

        if (showAlertsPrompt == null) {
            // A moment while the answer is read, so the app doesn't flash up first.
            Surface(Modifier.fillMaxSize()) {}
        } else {
            SpaceXApp(
                widthSize = windowSize.widthSizeClass,
                deepLink = deepLink,
                onDeepLinkOpened = { deepLink = null },
            )
            if (showAlertsPrompt == true) {
                AlertsPromptDialog(onAnswer = viewModel::answerAlertsPrompt)
            }
        }
    }

    /**
     * Esc goes back, as people expect with a keyboard on a headset, tablet or desktop window.
     * Only key presses nothing on screen handled reach here, so a dialog or text field that uses
     * Esc itself still gets it first.
     */
    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent?,
    ): Boolean {
        if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.deepLink()?.let { deepLink = it }
    }
}

private fun Intent.deepLink(): DeepLink? =
    if (action == Intent.ACTION_VIEW) DeepLinks.parse(dataString) else null

@Composable
fun shouldUseDarkTheme(theme: DarkThemeConfig): Boolean = when (theme) {
    DarkThemeConfig.FOLLOW_SYSTEM -> isSystemInDarkTheme()
    DarkThemeConfig.LIGHT -> false
    DarkThemeConfig.DARK -> true
}

/**
 * The default light scrim, as defined by androidx and the platform:
 * https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:activity/activity/src/main/java/androidx/activity/EdgeToEdge.kt;l=35-38;drc=27e7d52e8604a080133e8b842db10c89b4482598
 */
private val lightScrim = android.graphics.Color.argb(0xe6, 0xFF, 0xFF, 0xFF)

/**
 * The default dark scrim, as defined by androidx and the platform:
 * https://cs.android.com/androidx/platform/frameworks/support/+/androidx-main:activity/activity/src/main/java/androidx/activity/EdgeToEdge.kt;l=40-44;drc=27e7d52e8604a080133e8b842db10c89b4482598
 */
private val darkScrim = android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b)

data class ThemeSettings(
    val darkTheme: Boolean,
    val settingsUiState: SettingsUiState,
)

/**
 * Convenience wrapper for dark mode checking
 */
val Configuration.isSystemInDarkTheme
    get() = (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

/**
 * Registers listener for configuration changes to retrieve whether system is in dark theme or not.
 * Immediately upon subscribing, it sends the current value and then registers listener for changes.
 */
fun ComponentActivity.isSystemInDarkTheme() = callbackFlow {
    channel.trySend(resources.configuration.isSystemInDarkTheme)

    val listener = Consumer<Configuration> {
        channel.trySend(it.isSystemInDarkTheme)
    }

    addOnConfigurationChangedListener(listener)

    awaitClose { removeOnConfigurationChangedListener(listener) }
}
    .distinctUntilChanged()
    .conflate()
