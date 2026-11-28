package uk.co.zac_h.spacex.wear

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.wearsync.UpcomingLaunchesPayload
import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The upcoming launches the phone sent, for the list and detail screens. */
class WearLaunchesViewModel(application: Application) : AndroidViewModel(application) {

    val uiState: StateFlow<WearLaunchesUiState> = PhoneLaunchSource(application)
        .upcomingLaunches
        .toUiState(waitingAfter = 3.seconds)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WearLaunchesUiState.Loading)
}

/**
 * Each payload as a screen state. If nothing has arrived after [waitingAfter], shows the prompt
 * to open the phone app instead of a spinner: on a watch that isn't paired, Google Play services
 * may never answer at all.
 */
internal fun Flow<UpcomingLaunchesPayload?>.toUiState(
    waitingAfter: Duration
): Flow<WearLaunchesUiState> = channelFlow {
    var received = false
    val fallback = launch {
        delay(waitingAfter)
        if (!received) send(WearLaunchesUiState.WaitingForPhone)
    }
    collect { payload ->
        received = true
        fallback.cancel()
        send(
            if (payload == null) {
                WearLaunchesUiState.WaitingForPhone
            } else {
                WearLaunchesUiState.Loaded(payload.launches)
            }
        )
    }
}

sealed interface WearLaunchesUiState {
    data object Loading : WearLaunchesUiState

    /** The phone hasn't sent any launches yet. */
    data object WaitingForPhone : WearLaunchesUiState

    data class Loaded(val launches: List<WearLaunch>) : WearLaunchesUiState
}
