package uk.co.zac_h.spacex.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dagger.hilt.android.AndroidEntryPoint
import uk.co.zac_h.spacex.feature.tv.TvLaunchScreen
import uk.co.zac_h.spacex.feature.tv.TvTheme

/**
 * The Android TV and Google TV entry point, launched from the TV home screen. It ships in the same
 * bundle as the phone app, as Google recommends; its screens live in :feature:tv.
 */
@AndroidEntryPoint
class TvActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TvTheme {
                TvLaunchScreen()
            }
        }
    }
}
