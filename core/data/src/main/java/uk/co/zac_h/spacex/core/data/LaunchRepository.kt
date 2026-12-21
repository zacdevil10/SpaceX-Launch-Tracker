package uk.co.zac_h.spacex.core.data

import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.data.mapper.toLaunch
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.network.store.Freshness
import uk.co.zac_h.spacex.network.store.LaunchSearchStore
import uk.co.zac_h.spacex.network.store.LaunchStore
import java.time.Instant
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

    /**
     * Stored launches matching [query]: upcoming first, then previous, most recent first. Reads
     * only the database, so it costs no Launch Library calls and finds only launches the device
     * already holds. A blank query matches nothing.
     */
    fun searchLaunches(query: String): Flow<PagingData<Launch>>

    /** Launch time of the oldest stored previous launch: a search reaches back no further. */
    val oldestStoredLaunch: Flow<Instant?>

    /** When upcoming launches were last fetched, in milliseconds since the epoch. */
    val upcomingFetchedAt: Flow<Long?>

    /** When the next launch was last fetched, in milliseconds since the epoch. */
    val nextLaunchFetchedAt: Flow<Long?>

    /** How long a manual refresh of the next launch is ignored after the last one. */
    val manualRefreshCooldown: Duration

    /**
     * Fetches upcoming launches if the stored ones are older than their window, or if [force].
     * Throws when the fetch fails, with a 429 as `TooManyRequestsException`.
     */
    suspend fun refreshUpcoming(
        force: Boolean = false,
    )

    /**
     * Fetches the next launch if it is more than a minute old, or if [force]. Throws when the
     * fetch fails.
     */
    suspend fun refreshNextLaunch(
        force: Boolean = false,
    )

    /**
     * The refresh run while the app is closed. Returns false when skipped to save calls, and
     * throws when the fetch fails.
     */
    suspend fun refreshUpcomingInBackground(): Boolean

    /**
     * The automatic next launch refresh. Returns false when skipped to save calls, and throws
     * when the fetch fails.
     */
    suspend fun pollNextLaunch(): Boolean

    /** How long to wait before the next automatic refresh of the next launch. */
    suspend fun nextLaunchPollInterval(): Duration
}

/** [LaunchRepository] over the Room cache that [LaunchStore] keeps current. */
internal class StoreLaunchRepository @Inject constructor(
    private val launchStore: LaunchStore,
    private val launchSearchStore: LaunchSearchStore,
) : LaunchRepository {

    override val upcomingLaunches: Flow<List<Launch>> =
        launchStore.upcomingLaunches.map { launches -> launches.map { it.toLaunch() } }

    override fun launch(id: String): Flow<Launch?> = launchStore.launch(id).map { it?.toLaunch() }

    override fun previousLaunches(): Flow<PagingData<Launch>> =
        launchStore.previousLaunches().map { page -> page.map { it.toLaunch() } }

    override fun searchLaunches(query: String): Flow<PagingData<Launch>> =
        launchSearchStore.searchLaunches(query).map { page -> page.map { it.toLaunch() } }

    override val oldestStoredLaunch: Flow<Instant?> =
        launchStore.oldestPreviousNet.map { it?.let(Instant::ofEpochMilli) }

    override val upcomingFetchedAt: Flow<Long?> = launchStore.upcomingFetchedAt

    override val nextLaunchFetchedAt: Flow<Long?> = launchStore.nextLaunchFetchedAt

    override val manualRefreshCooldown: Duration = Freshness.MANUAL_REFRESH_COOLDOWN

    override suspend fun refreshUpcoming(force: Boolean) = launchStore.refreshUpcoming(force)

    override suspend fun refreshNextLaunch(force: Boolean) = launchStore.refreshNextLaunch(force)

    override suspend fun refreshUpcomingInBackground(): Boolean =
        launchStore.refreshUpcomingInBackground()

    override suspend fun pollNextLaunch(): Boolean = launchStore.pollNextLaunch()

    override suspend fun nextLaunchPollInterval(): Duration = launchStore.nextLaunchPollInterval()
}
