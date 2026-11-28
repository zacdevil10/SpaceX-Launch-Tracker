package uk.co.zac_h.spacex.wear

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

    private val viewModel: WearLaunchesViewModel by viewModels()

    // The answer needs no handling: the watch posts nothing itself, the permission only lets the
    // phone's launch alerts through.
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) askToShowPhoneAlerts()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            WearApp(uiState)
        }
    }

    /**
     * Asks for the notification permission when the watch app doesn't have it, since without it
     * Wear OS keeps the phone's launch alerts off the watch. An install from Play usually carries
     * the phone's answer over, so most people never see this. Android stops showing the dialog
     * after it's refused twice.
     */
    private fun askToShowPhoneAlerts() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
