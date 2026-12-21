package uk.co.zac_h.spacex.core.data

import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.data.mapper.toLaunch
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.TooManyRequestsException
import uk.co.zac_h.spacex.network.store.LaunchStore
import uk.co.zac_h.spacex.network.store.ManualRefreshPolicy
import javax.inject.Inject
import kotlin.time.Duration

/**
 * Launches for every form factor. Screens observe the flows and call the refresh functions;
 * nothing here returns a Launch Library DTO. An interface so ViewModel tests can use a fake.
 */
interface LaunchRepository {

    /** Upcoming launches, soonest first, updated whenever [refreshUpcoming] stores new ones. */
    val upcomingLaunches: Flow<List<Launch>>

    /** One stored launch, upcoming or previous, or null while it isn't stored. */
    fun launch(id: String): Flow<Launch?>

    /** Previous launches, newest first, fetching only older pages and changes as needed. */
    fun previousLaunches(): Flow<PagingData<Launch>>

    /** When upcoming launches were last fetched, in milliseconds since the epoch. */
    val upcomingFetchedAt: Flow<Long?>

    /** When the next launch was last fetched, in milliseconds since the epoch. */
    val nextLaunchFetchedAt: Flow<Long?>

    /** Fetches upcoming launches if the stored ones are older than their window, or if [force]. */
    suspend fun refreshUpcoming(
        force: Boolean = false,
    ): ApiResult<Unit>

    /** Fetches the next launch if it is more than a minute old, or if [force]. */
    suspend fun refreshNextLaunch(
        force: Boolean = false,
    ): ApiResult<Unit>

    /**
     * The refresh button: fetches the next launch now. Returns null when ignored because another
     * manual refresh ran within the last 30 seconds, and a [TooManyRequestsException] failure,
     * without calling, when too few calls are left this hour.
     */
    suspend fun manualRefreshNextLaunch(): ApiResult<Unit>?

    /** Pull to refresh on upcoming launches: fetches them all now, under the same rules. */
    suspend fun manualRefreshUpcoming(): ApiResult<Unit>?

    /**
     * Pull to refresh on previous launches: asks now for the ones that changed since the last
     * sync, under the same rules. The paged list updates from the database.
     */
    suspend fun manualRefreshPrevious(): ApiResult<Unit>?

    /** The refresh run while the app is closed; null when skipped to save calls. */
    suspend fun refreshUpcomingInBackground(): ApiResult<Unit>?

    /** The automatic next launch refresh; null when skipped to save calls. */
    suspend fun pollNextLaunch(): ApiResult<Unit>?

    /** How long to wait before the next automatic refresh of the next launch. */
    suspend fun nextLaunchPollInterval(): Duration
}

/** [LaunchRepository] over the Room cache that [LaunchStore] keeps current. */
internal class StoreLaunchRepository @Inject constructor(
    private val launchStore: LaunchStore,
    private val manualRefreshPolicy: ManualRefreshPolicy,
) : LaunchRepository {

    override val upcomingLaunches: Flow<List<Launch>> =
        launchStore.upcomingLaunches.map { launches -> launches.map { it.toLaunch() } }

    override fun launch(id: String): Flow<Launch?> = launchStore.launch(id).map { it?.toLaunch() }

    override fun previousLaunches(): Flow<PagingData<Launch>> =
        launchStore.previousLaunches().map { page -> page.map { it.toLaunch() } }

    override val upcomingFetchedAt: Flow<Long?> = launchStore.upcomingFetchedAt

    override val nextLaunchFetchedAt: Flow<Long?> = launchStore.nextLaunchFetchedAt

    override suspend fun refreshUpcoming(force: Boolean): ApiResult<Unit> =
        launchStore.refreshUpcoming(force)

    override suspend fun refreshNextLaunch(force: Boolean): ApiResult<Unit> =
        launchStore.refreshNextLaunch(force)

    override suspend fun manualRefreshNextLaunch(): ApiResult<Unit>? =
        manualRefresh { launchStore.refreshNextLaunch(force = true) }

    override suspend fun manualRefreshUpcoming(): ApiResult<Unit>? =
        manualRefresh { launchStore.refreshUpcoming(force = true) }

    override suspend fun manualRefreshPrevious(): ApiResult<Unit>? =
        manualRefresh { launchStore.refreshPreviousLaunches(force = true) }

    private suspend fun manualRefresh(refresh: suspend () -> ApiResult<Unit>): ApiResult<Unit>? =
        when (val decision = manualRefreshPolicy.request()) {
            ManualRefreshPolicy.Decision.Allowed -> refresh()

            ManualRefreshPolicy.Decision.CoolingDown -> null

            is ManualRefreshPolicy.Decision.LowBudget ->
                ApiResult.Failure(TooManyRequestsException(decision.waitSeconds))
        }

    override suspend fun refreshUpcomingInBackground(): ApiResult<Unit>? =
        launchStore.refreshUpcomingInBackground()

    override suspend fun pollNextLaunch(): ApiResult<Unit>? = launchStore.pollNextLaunch()

    override suspend fun nextLaunchPollInterval(): Duration = launchStore.nextLaunchPollInterval()
}
