package uk.co.zac_h.spacex.feature.tv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.model.Launch
import javax.inject.Inject

/** The TV's one screen: the next launch, kept current on the phone's next-launch cadence. */
@HiltViewModel
class TvLaunchViewModel @Inject constructor(
    private val repository: LaunchRepository,
) : ViewModel() {

    private val refresh = MutableStateFlow(Refresh.RUNNING)
    private var manualRefreshRunning = false

    init {
        // Fills an empty cache on first open; does nothing while stored launches are fresh.
        refreshing { repository.refreshUpcoming() }
            .onEach { refresh.value = it }
            .launchIn(viewModelScope)
    }

    val uiState: Flow<TvLaunchUiState> =
        combine(repository.upcomingLaunches, refresh) { launches, refresh ->
            val next = launches.firstOrNull()
            val isRefreshing = refresh == Refresh.RUNNING
            when {
                next != null -> TvLaunchUiState.Loaded(next, isRefreshing)
                refresh == Refresh.FAILED -> TvLaunchUiState.Error
                refresh == Refresh.DONE -> TvLaunchUiState.NoLaunches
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
            // A poll skipped to save calls leaves the state as it is.
            flow { emit(if (repository.pollNextLaunch()) Refresh.DONE else null) }
                .catch { emit(Refresh.FAILED) }
                .collect { result -> result?.let { refresh.value = it } }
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
        refresh.value = Refresh.RUNNING
        // An ignored press puts back what was showing.
        flow { emit(if (repository.manualRefreshNextLaunch()) Refresh.DONE else before) }
            .catch { emit(Refresh.FAILED) }
            .onEach {
                refresh.value = it
                manualRefreshRunning = false
            }
            .launchIn(viewModelScope)
    }

    /** Runs [block] as a flow that ends with how it went. The repository throws when it fails. */
    private fun refreshing(block: suspend () -> Unit): Flow<Refresh> = flow {
        block()
        emit(Refresh.DONE)
    }.catch { emit(Refresh.FAILED) }

    private enum class Refresh { RUNNING, DONE, FAILED }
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
