package uk.co.zac_h.spacex.wear

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import kotlinx.coroutines.delay

private const val LIST = "list"
private const val DETAIL = "launch/{id}"

/** The watch app: the upcoming launches the phone sent, and one launch's details. */
@Composable
fun WearApp(uiState: WearLaunchesUiState) {
    // The nav host builds its destinations once, so they read these through State to see updates.
    val currentUiState by rememberUpdatedState(uiState)
    val now by rememberUpdatedState(rememberMinuteTicker())
    val navController = rememberSwipeDismissableNavController()

    MaterialTheme {
        AppScaffold {
            SwipeDismissableNavHost(navController = navController, startDestination = LIST) {
                composable(LIST) {
                    LaunchListScreen(
                        uiState = currentUiState,
                        nowEpochMillis = now,
                        onLaunchClick = { navController.navigate("launch/${it.id}") },
                    )
                }
                composable(DETAIL) { entry ->
                    val id = entry.arguments?.getString("id")
                    val launch = (currentUiState as? WearLaunchesUiState.Loaded)
                        ?.launches
                        ?.firstOrNull { it.id == id }
                    LaunchDetailScreen(launch = launch, nowEpochMillis = now)
                }
            }
        }
    }
}

/** The current time, updated at the start of every minute so countdowns stay right. */
@Composable
private fun rememberMinuteTicker(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - now % 60_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}
