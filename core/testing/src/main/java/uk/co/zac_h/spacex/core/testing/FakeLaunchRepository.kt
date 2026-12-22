package uk.co.zac_h.spacex.core.testing

import androidx.paging.PagingData
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.model.Launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * A [LaunchRepository] a test fills in by hand. Set the stored launches and what each refresh
 * returns, then read back which refreshes were asked for.
 */
// Every function here is one LaunchRepository requires, so the count follows the interface.
@Suppress("TooManyFunctions")
class FakeLaunchRepository : LaunchRepository {

    /** The stored upcoming launches. */
    override val upcomingLaunches = MutableStateFlow<List<Launch>>(emptyList())

    /** Every stored launch [launch] can find, upcoming or previous. */
    val storedLaunches = MutableStateFlow<List<Launch>>(emptyList())

    override val upcomingFetchedAt = MutableStateFlow<Long?>(null)
    override val nextLaunchFetchedAt = MutableStateFlow<Long?>(null)

    /**
     * True makes the repository ignore manual refreshes, as it does within 30 seconds of the last
     * one: they return false and are not counted as calls.
     */
    var manualRefreshCoolingDown = false

    /** What each refresh throws, as the real repository does when a fetch fails; null succeeds. */
    var refreshUpcomingFailure: Throwable? = null
    var refreshNextLaunchFailure: Throwable? = null
    var pollFailure: Throwable? = null

    /** True makes the next poll one skipped to save calls. */
    var pollSkipped: Boolean = false
    var pollInterval: Duration = 10.minutes

    /** The `force` argument of each call, in order. */
    val refreshUpcomingCalls = mutableListOf<Boolean>()
    val refreshNextLaunchCalls = mutableListOf<Boolean>()
    var manualRefreshPreviousCount = 0
        private set
    var pollCount = 0
        private set

    private var held: CompletableDeferred<Unit>? = null

    /** Makes refreshes wait, as a slow network would, until [finishRefreshes]. Polls don't wait. */
    fun holdRefreshes() {
        held = CompletableDeferred()
    }

    fun finishRefreshes() {
        held?.complete(Unit)
        held = null
    }

    override fun launch(id: String): Flow<Launch?> =
        storedLaunches.map { launches -> launches.firstOrNull { it.id == id } }

    override fun previousLaunches(): Flow<PagingData<Launch>> = flowOf(PagingData.empty())

    override suspend fun refreshUpcoming(force: Boolean) {
        refreshUpcomingCalls += force
        held?.await()
        refreshUpcomingFailure?.let { throw it }
    }

    override suspend fun refreshNextLaunch(force: Boolean) {
        refreshNextLaunchCalls += force
        held?.await()
        refreshNextLaunchFailure?.let { throw it }
    }

    /** A manual refresh of the next launch is recorded as a forced [refreshNextLaunch]. */
    override suspend fun manualRefreshNextLaunch(): Boolean {
        if (manualRefreshCoolingDown) return false
        refreshNextLaunch(force = true)
        return true
    }

    /** A manual refresh of upcoming launches is recorded as a forced [refreshUpcoming]. */
    override suspend fun manualRefreshUpcoming(): Boolean {
        if (manualRefreshCoolingDown) return false
        refreshUpcoming(force = true)
        return true
    }

    override suspend fun manualRefreshPrevious(): Boolean {
        if (manualRefreshCoolingDown) return false
        manualRefreshPreviousCount++
        held?.await()
        return true
    }

    /** The background refresh is recorded as an unforced [refreshUpcoming]. */
    override suspend fun refreshUpcomingInBackground(): Boolean {
        refreshUpcoming(false)
        return true
    }

    override suspend fun pollNextLaunch(): Boolean {
        pollCount++
        if (pollSkipped) return false
        pollFailure?.let { throw it }
        return true
    }

    override suspend fun nextLaunchPollInterval(): Duration = pollInterval
}
