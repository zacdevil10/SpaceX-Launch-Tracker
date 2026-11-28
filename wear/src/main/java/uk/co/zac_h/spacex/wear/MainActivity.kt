package uk.co.zac_h.spacex.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val source = PhoneLaunchSource(this)
        setContent {
            val payload by remember { source.upcomingLaunches }
                .collectAsStateWithLifecycle(initialValue = null)
            WearApp(nextLaunch = payload?.launches?.firstOrNull())
        }
    }
}
