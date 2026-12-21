package uk.co.zac_h.spacex.feature.tv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.model.Launch
import javax.inject.Inject

/** The TV's one screen: the next launch, kept current on the phone's next-launch cadence. */
@HiltViewModel
class TvLaunchViewModel @Inject constructor(
    private val repository: LaunchRepository,
) : ViewModel() {

    private val refresh = MutableStateFlow<ApiResult<Unit>>(ApiResult.Pending)
    private var manualRefreshRunning = false

    init {
        // Fills an empty cache on first open; does nothing while stored launches are fresh.
        viewModelScope.launch { refresh.value = repository.refreshUpcoming() }
    }

    val uiState: Flow<TvLaunchUiState> =
        combine(repository.upcomingLaunches, refresh) { launches, refresh ->
            val next = launches.firstOrNull()
            when {
                next != null ->
                    TvLaunchUiState.Loaded(next, isRefreshing = refresh is ApiResult.Pending)

                refresh is ApiResult.Failure -> TvLaunchUiState.Error

                refresh is ApiResult.Success -> TvLaunchUiState.NoLaunches

                else -> TvLaunchUiState.Loading
            }
        }

    /**
     * Refreshes the next launch straight away if it is more than a minute old, then every 10
     * minutes, or every 5 from an hour before launch, like the phone's launches screen. Run from
     * the screen with repeatOnLifecycle(STARTED), so nothing refreshes while the TV app is closed.
     */
    suspend fun keepNextLaunchFresh() {
        while (true) {
            repository.pollNextLaunch()?.let { refresh.value = it }
            delay(repository.nextLaunchPollInterval())
        }
    }

    /**
     * The Refresh button. The repository ignores it within 30 seconds of the last manual refresh,
     * and answers with a failure, without calling, when too few calls are left this hour.
     */
    fun refreshNow() {
        if (manualRefreshRunning) return
        manualRefreshRunning = true
        val before = refresh.value
        refresh.value = ApiResult.Pending
        viewModelScope.launch {
            // An ignored press puts back what was showing.
            refresh.value = repository.manualRefreshNextLaunch() ?: before
            manualRefreshRunning = false
        }
    }
}

sealed interface TvLaunchUiState {
    data object Loading : TvLaunchUiState
    data object Error : TvLaunchUiState
    data object NoLaunches : TvLaunchUiState
    data class Loaded(
        val launch: Launch,
        val isRefreshing: Boolean,
    ) : TvLaunchUiState
}
