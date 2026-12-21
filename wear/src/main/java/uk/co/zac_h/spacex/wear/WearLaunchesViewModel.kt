package uk.co.zac_h.spacex.wear

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import uk.co.zac_h.spacex.core.wearsync.WearLaunch

/** The upcoming launches the phone sent, for the list and detail screens. */
class WearLaunchesViewModel(
    application: Application,
) : AndroidViewModel(application) {

    val uiState: StateFlow<WearLaunchesUiState> = PhoneLaunchSource(application)
        .upcomingLaunches
        .map { payload ->
            if (payload == null) {
                WearLaunchesUiState.WaitingForPhone
            } else {
                WearLaunchesUiState.Loaded(payload.launches)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WearLaunchesUiState.Loading)
}

sealed interface WearLaunchesUiState {
    data object Loading : WearLaunchesUiState

    /** The phone hasn't sent any launches yet. */
    data object WaitingForPhone : WearLaunchesUiState

    data class Loaded(
        val launches: List<WearLaunch>,
    ) : WearLaunchesUiState
}
