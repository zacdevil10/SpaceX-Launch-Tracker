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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.common.ListPosition
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.model.ApiResult
import javax.inject.Inject

@HiltViewModel
class LaunchesViewModel @Inject constructor(
    private val repository: LaunchRepository
) : ViewModel() {

    /**
     * The selected list tab and each list's scroll position. The list is composed again when it
     * moves between the single-pane and two-pane layouts, for example on rotation, and saved
     * state alone doesn't carry over then; this ViewModel is shared by both.
     */
    var selectedPage: Int = 0
    var upcomingPosition: ListPosition = ListPosition()
    var previousPosition: ListPosition = ListPosition()

    private val upcomingRefresh = MutableStateFlow<ApiResult<Unit>>(ApiResult.Pending)

    /**
     * Upcoming launches from the database. Stored launches are shown even while a refresh is
     * running or after it failed; an error is shown only when there is nothing stored.
     */
    val upcomingLaunches: Flow<ApiResult<List<LaunchItem>>> =
        combine(repository.upcomingLaunches, upcomingRefresh) { launches, refresh ->
            when {
                launches.isNotEmpty() -> ApiResult.Success(launches.map(::LaunchItem))
                refresh is ApiResult.Failure -> refresh
                refresh is ApiResult.Success -> ApiResult.Success(emptyList())
                else -> ApiResult.Pending
            }
        }

    val previousLaunchesLiveData: Flow<PagingData<LaunchItem>> =
        repository.previousLaunches()
            .map { page -> page.map { LaunchItem(it) } }
            .cachedIn(viewModelScope)

    private val nextLaunchRefresh = MutableStateFlow(NextLaunchRefresh())

    /** What the "Updated X ago" row above the next launch shows. */
    val nextLaunchUpdate: Flow<NextLaunchUpdate> =
        combine(repository.nextLaunchFetchedAt, nextLaunchRefresh) { fetchedAt, refresh ->
            NextLaunchUpdate(
                fetchedAt = fetchedAt,
                isRefreshing = refresh.isRefreshing,
                isPullRefreshing = refresh.isRefreshing && refresh.pulled,
                error = refresh.error
            )
        }

    private val _previousRefreshing = MutableStateFlow(false)

    /** True while a pull to refresh on previous launches is running. */
    val previousRefreshing: StateFlow<Boolean> = _previousRefreshing.asStateFlow()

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
            repository.pollNextLaunch()?.let(::onNextLaunchResult)
            delay(repository.nextLaunchPollInterval())
        }
    }

    /** The refresh button: fetches the next launch. Ignored while a refresh is running. */
    fun refreshNextLaunch() = manualRefresh(pulled = false) { repository.manualRefreshNextLaunch() }

    /** Pull to refresh on upcoming launches: fetches them all, which covers the next launch too. */
    fun pullToRefreshUpcoming() =
        manualRefresh(pulled = true) { repository.manualRefreshUpcoming() }

    /**
     * Runs a manual refresh of upcoming launches and reports it in the "Updated X ago" row. The
     * repository decides whether it may call: null means it was ignored as too soon after the
     * last one, which leaves the row as it was.
     */
    private fun manualRefresh(pulled: Boolean, refresh: suspend () -> ApiResult<Unit>?) {
        if (nextLaunchRefresh.value.isRefreshing) return
        nextLaunchRefresh.update { it.copy(isRefreshing = true, pulled = pulled) }
        viewModelScope.launch {
            val result = refresh()
            if (result == null) {
                delay(IGNORED_REFRESH_MILLIS)
                nextLaunchRefresh.update { it.copy(isRefreshing = false) }
            } else {
                onNextLaunchResult(result)
            }
        }
    }

    /**
     * Pull to refresh on previous launches. A failure changes nothing on screen: the stored
     * launches stay, and the list has no row to report it in.
     */
    fun pullToRefreshPrevious() {
        if (_previousRefreshing.value) return
        _previousRefreshing.value = true
        viewModelScope.launch {
            if (repository.manualRefreshPrevious() == null) delay(IGNORED_REFRESH_MILLIS)
            _previousRefreshing.value = false
        }
    }

    private fun onNextLaunchResult(result: ApiResult<Unit>) {
        nextLaunchRefresh.value = NextLaunchRefresh(
            isRefreshing = false,
            error = (result as? ApiResult.Failure)?.exception
        )
    }

    /** Refreshes upcoming launches if they are out of date, or always when [force]. */
    fun getUpcoming(force: Boolean = false) {
        upcomingRefresh.value = ApiResult.Pending
        viewModelScope.launch {
            upcomingRefresh.value = repository.refreshUpcoming(force)
        }
    }
}

private data class NextLaunchRefresh(
    val isRefreshing: Boolean = false,
    /** True when the running refresh was started by pulling the list down. */
    val pulled: Boolean = false,
    val error: Throwable? = null
)

/**
 * How long the pull indicator stays up when a pull is ignored. The indicator only retracts when
 * it sees refreshing turn on and then off, so an ignored pull still shows it briefly.
 */
private const val IGNORED_REFRESH_MILLIS = 400L

data class NextLaunchUpdate(
    /** When the next launch was last fetched, in milliseconds since the epoch, or null if never. */
    val fetchedAt: Long? = null,
    val isRefreshing: Boolean = false,
    /** True while a refresh started by pulling the list down is running. */
    val isPullRefreshing: Boolean = false,
    /** Why the last refresh failed, or null if it succeeded. */
    val error: Throwable? = null
)
