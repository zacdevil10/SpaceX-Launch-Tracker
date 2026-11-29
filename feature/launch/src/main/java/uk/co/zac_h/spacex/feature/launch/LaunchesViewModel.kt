package uk.co.zac_h.spacex.feature.launch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import uk.co.zac_h.spacex.core.common.ListPosition
import uk.co.zac_h.spacex.core.common.UiState
import uk.co.zac_h.spacex.core.common.uiStateOf
import uk.co.zac_h.spacex.core.data.LaunchRepository
import javax.inject.Inject
import kotlin.time.TimeMark
import kotlin.time.TimeSource

@HiltViewModel
class LaunchesViewModel @Inject constructor(
    private val repository: LaunchRepository,
    private val timeSource: TimeSource
) : ViewModel() {

    /**
     * The selected list tab and each list's scroll position. The list is composed again when it
     * moves between the single-pane and two-pane layouts, for example on rotation, and saved
     * state alone doesn't carry over then; this ViewModel is shared by both.
     */
    var selectedPage: Int = 0
    var upcomingPosition: ListPosition = ListPosition()
    var previousPosition: ListPosition = ListPosition()

    private val upcomingRefresh = MutableStateFlow<UiState<Unit>>(UiState.Loading)

    /**
     * Upcoming launches from the database. Stored launches are shown even while a refresh is
     * running or after it failed; an error is shown only when there is nothing stored.
     */
    val upcomingLaunches: Flow<UiState<List<LaunchItem>>> =
        combine(repository.upcomingLaunches, upcomingRefresh) { launches, refresh ->
            when {
                launches.isNotEmpty() -> UiState.Success(launches.map(::LaunchItem))
                refresh is UiState.Error -> refresh
                refresh is UiState.Success -> UiState.Success(emptyList())
                else -> UiState.Loading
            }
        }

    val previousLaunchesLiveData: Flow<PagingData<LaunchItem>> =
        repository.previousLaunches()
            .map { page -> page.map { LaunchItem(it) } }
            .cachedIn(viewModelScope)

    private val nextLaunchRefresh = MutableStateFlow(NextLaunchRefresh())
    private var manualRefreshAllowedAt: TimeMark? = null

    /** What the "Updated X ago" row above the next launch shows. */
    val nextLaunchUpdate: Flow<NextLaunchUpdate> =
        combine(repository.nextLaunchFetchedAt, nextLaunchRefresh) { fetchedAt, refresh ->
            NextLaunchUpdate(
                fetchedAt = fetchedAt,
                isRefreshing = refresh.isRefreshing,
                error = refresh.error
            )
        }

    init {
        getUpcoming()
    }

    /**
     * Keeps the next launch current while the launches screen is visible: refreshes it straight
     * away if it is more than a minute old, then every 10 minutes, or every 5 from an hour before
     * launch. Run from the screen with repeatOnLifecycle(STARTED), so it stops when the app is
     * not on screen: nothing refreshes in the background.
     */
    suspend fun keepNextLaunchFresh() {
        while (true) {
            // A poll skipped to save calls leaves the row as it is.
            flow { emit(if (repository.pollNextLaunch()) NextLaunchRefresh() else null) }
                .catch { emit(NextLaunchRefresh(error = it)) }
                .collect { result -> result?.let { nextLaunchRefresh.value = it } }
            delay(repository.nextLaunchPollInterval())
        }
    }

    /** The refresh button. Ignored while refreshing or within 30 seconds of the last tap. */
    fun refreshNextLaunch() {
        val coolingDown = manualRefreshAllowedAt?.hasNotPassedNow() == true
        if (nextLaunchRefresh.value.isRefreshing || coolingDown) return
        manualRefreshAllowedAt = timeSource.markNow() + repository.manualRefreshCooldown
        nextLaunchRefresh.update { it.copy(isRefreshing = true) }
        flow { emit(repository.refreshNextLaunch(force = true)) }
            .map { NextLaunchRefresh() }
            .catch { emit(NextLaunchRefresh(error = it)) }
            .onEach { nextLaunchRefresh.value = it }
            .launchIn(viewModelScope)
    }

    /** Refreshes upcoming launches if they are out of date, or always when [force]. */
    fun getUpcoming(force: Boolean = false) {
        uiStateOf { repository.refreshUpcoming(force) }
            .onEach { upcomingRefresh.value = it }
            .launchIn(viewModelScope)
    }
}

private data class NextLaunchRefresh(
    val isRefreshing: Boolean = false,
    val error: Throwable? = null
)

data class NextLaunchUpdate(
    /** When the next launch was last fetched, in milliseconds since the epoch, or null if never. */
    val fetchedAt: Long? = null,
    val isRefreshing: Boolean = false,
    /** Why the last refresh failed, or null if it succeeded. */
    val error: Throwable? = null
)
