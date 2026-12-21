package uk.co.zac_h.spacex.feature.launch

import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.testing.FakeLaunchRepository
import uk.co.zac_h.spacex.core.testing.MainDispatcherRule
import uk.co.zac_h.spacex.core.testing.testLaunch
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The refresh rules that keep the launches screen inside Launch Library's 15 calls an hour: when
 * it polls, and what is shown while a refresh runs, fails or is ignored by the repository, which
 * owns the cooldown between manual refreshes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LaunchesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeLaunchRepository()
    private val launch = testLaunch()
    private val offline = IllegalStateException("offline")

    private fun viewModel() = LaunchesViewModel(repository)

    // Upcoming launches

    @Test
    fun `opening the screen refreshes upcoming launches once, unforced`() {
        viewModel()

        assertEquals(listOf(false), repository.refreshUpcomingCalls)
        assertEquals(emptyList<Boolean>(), repository.refreshNextLaunchCalls)
    }

    @Test
    fun `getUpcoming passes force on`() {
        val viewModel = viewModel()

        viewModel.getUpcoming(force = true)

        assertEquals(listOf(false, true), repository.refreshUpcomingCalls)
    }

    @Test
    fun `stored launches are shown while a refresh runs`() = runTest {
        repository.upcomingLaunches.value = listOf(launch)
        repository.holdRefreshes()

        val viewModel = viewModel()

        assertEquals(
            ApiResult.Success(listOf(LaunchItem(launch))),
            viewModel.upcomingLaunches.first(),
        )
    }

    @Test
    fun `stored launches are shown after a refresh fails`() = runTest {
        repository.upcomingLaunches.value = listOf(launch)
        repository.refreshUpcomingResult = ApiResult.Failure(offline)

        val viewModel = viewModel()

        assertEquals(
            ApiResult.Success(listOf(LaunchItem(launch))),
            viewModel.upcomingLaunches.first(),
        )
    }

    @Test
    fun `nothing stored is pending while the first refresh runs`() = runTest {
        repository.holdRefreshes()

        val viewModel = viewModel()

        assertEquals(ApiResult.Pending, viewModel.upcomingLaunches.first())
    }

    @Test
    fun `a failed refresh is an error only when nothing is stored`() = runTest {
        repository.refreshUpcomingResult = ApiResult.Failure(offline)

        val viewModel = viewModel()

        assertEquals(ApiResult.Failure(offline), viewModel.upcomingLaunches.first())
    }

    @Test
    fun `a refresh that finds no launches shows an empty list`() = runTest {
        val viewModel = viewModel()

        assertEquals(ApiResult.Success(emptyList<LaunchItem>()), viewModel.upcomingLaunches.first())
    }

    @Test
    fun `retrying goes back to pending, and launches appear once they are stored`() = runTest {
        repository.refreshUpcomingResult = ApiResult.Failure(offline)
        val viewModel = viewModel()

        viewModel.upcomingLaunches.test {
            assertEquals(ApiResult.Failure(offline), awaitItem())

            repository.holdRefreshes()
            viewModel.getUpcoming()
            assertEquals(ApiResult.Pending, awaitItem())

            repository.upcomingLaunches.value = listOf(launch)
            assertEquals(ApiResult.Success(listOf(LaunchItem(launch))), awaitItem())
        }
    }

    // Polling the next launch

    @Test
    fun `polling starts straight away and repeats at the repository's interval`() = runTest {
        val viewModel = viewModel()
        repository.pollInterval = 10.minutes

        val polling = launch { viewModel.keepNextLaunchFresh() }
        runCurrent()
        assertEquals(1, repository.pollCount)

        advanceTimeBy(10.minutes - 1.milliseconds)
        runCurrent()
        assertEquals(1, repository.pollCount)

        advanceTimeBy(1.milliseconds)
        runCurrent()
        assertEquals(2, repository.pollCount)

        polling.cancel()
    }

    @Test
    fun `the interval is read again after each poll`() = runTest {
        val viewModel = viewModel()
        repository.pollInterval = 10.minutes

        val polling = launch { viewModel.keepNextLaunchFresh() }
        runCurrent()

        // From an hour before launch the repository asks for 5 minutes instead of 10.
        advanceTimeBy(10.minutes)
        repository.pollInterval = 5.minutes
        runCurrent()
        assertEquals(2, repository.pollCount)

        advanceTimeBy(5.minutes)
        runCurrent()
        assertEquals(3, repository.pollCount)

        polling.cancel()
    }

    @Test
    fun `polling stops when the screen stops it`() = runTest {
        val viewModel = viewModel()

        val polling = launch { viewModel.keepNextLaunchFresh() }
        runCurrent()
        polling.cancel()
        advanceTimeBy(2.hours)
        runCurrent()

        assertEquals(1, repository.pollCount)
    }

    @Test
    fun `polling never makes more calls than the interval allows`() = runTest {
        val viewModel = viewModel()
        repository.pollInterval = 10.minutes

        val polling = launch { viewModel.keepNextLaunchFresh() }
        advanceTimeBy(1.hours - 1.milliseconds)
        runCurrent()
        polling.cancel()

        // At 0, 10, 20, 30, 40 and 50 minutes.
        assertEquals(6, repository.pollCount)
        assertEquals(emptyList<Boolean>(), repository.refreshNextLaunchCalls)
    }

    @Test
    fun `a failed poll shows its error and the next good poll clears it`() = runTest {
        val viewModel = viewModel()
        repository.pollResult = ApiResult.Failure(offline)

        val polling = launch { viewModel.keepNextLaunchFresh() }
        runCurrent()
        assertSame(offline, viewModel.nextLaunchUpdate.first().error)

        repository.pollResult = ApiResult.Success(Unit)
        advanceTimeBy(10.minutes)
        runCurrent()
        assertNull(viewModel.nextLaunchUpdate.first().error)

        polling.cancel()
    }

    @Test
    fun `a skipped poll leaves the last result showing`() = runTest {
        val viewModel = viewModel()
        repository.pollResult = ApiResult.Failure(offline)

        val polling = launch { viewModel.keepNextLaunchFresh() }
        runCurrent()

        repository.pollResult = null
        advanceTimeBy(10.minutes)
        runCurrent()
        assertEquals(2, repository.pollCount)
        assertSame(offline, viewModel.nextLaunchUpdate.first().error)

        polling.cancel()
    }

    // The refresh button

    @Test
    fun `the refresh button forces a refresh of the next launch`() = runTest {
        val viewModel = viewModel()

        viewModel.refreshNextLaunch()

        assertEquals(listOf(true), repository.refreshNextLaunchCalls)
    }

    @Test
    fun `a tap the repository ignores as too soon changes nothing`() = runTest {
        val viewModel = viewModel()
        repository.manualRefreshCoolingDown = true

        viewModel.refreshNextLaunch()
        advanceTimeBy(1.seconds)
        runCurrent()

        assertEquals(emptyList<Boolean>(), repository.refreshNextLaunchCalls)
        assertEquals(NextLaunchUpdate(), viewModel.nextLaunchUpdate.first())
    }

    @Test
    fun `a tap is ignored while a refresh is still running`() = runTest {
        val viewModel = viewModel()
        repository.holdRefreshes()

        viewModel.refreshNextLaunch()
        advanceTimeBy(1.minutes)
        viewModel.refreshNextLaunch()

        assertEquals(1, repository.refreshNextLaunchCalls.size)
        assertTrue(viewModel.nextLaunchUpdate.first().isRefreshing)
    }

    @Test
    fun `the update row shows refreshing until the refresh finishes`() = runTest {
        val viewModel = viewModel()
        repository.holdRefreshes()

        viewModel.nextLaunchUpdate.test {
            assertFalse(awaitItem().isRefreshing)

            viewModel.refreshNextLaunch()
            assertTrue(awaitItem().isRefreshing)

            repository.finishRefreshes()
            assertEquals(NextLaunchUpdate(isRefreshing = false), awaitItem())
        }
    }

    @Test
    fun `a failed manual refresh shows its error`() = runTest {
        val viewModel = viewModel()
        repository.refreshNextLaunchResult = ApiResult.Failure(offline)

        viewModel.refreshNextLaunch()

        assertEquals(
            NextLaunchUpdate(isRefreshing = false, error = offline),
            viewModel.nextLaunchUpdate.first(),
        )
    }

    // Pull to refresh

    @Test
    fun `pulling the upcoming list refreshes them all and shows as a pull`() = runTest {
        val viewModel = viewModel()
        repository.holdRefreshes()

        viewModel.pullToRefreshUpcoming()
        assertEquals(listOf(false, true), repository.refreshUpcomingCalls)
        assertTrue(viewModel.nextLaunchUpdate.first().isPullRefreshing)

        repository.finishRefreshes()
        assertEquals(NextLaunchUpdate(isRefreshing = false), viewModel.nextLaunchUpdate.first())
    }

    @Test
    fun `the refresh button does not show as a pull`() = runTest {
        val viewModel = viewModel()
        repository.holdRefreshes()

        viewModel.refreshNextLaunch()

        val update = viewModel.nextLaunchUpdate.first()
        assertTrue(update.isRefreshing)
        assertFalse(update.isPullRefreshing)
    }

    @Test
    fun `pulling the previous list shows refreshing until it finishes`() = runTest {
        val viewModel = viewModel()
        repository.holdRefreshes()

        viewModel.pullToRefreshPrevious()
        assertEquals(1, repository.manualRefreshPreviousCount)
        assertTrue(viewModel.previousRefreshing.value)

        repository.finishRefreshes()
        assertFalse(viewModel.previousRefreshing.value)
    }

    @Test
    fun `an ignored pull on the previous list stops refreshing after a moment`() = runTest {
        val viewModel = viewModel()
        repository.manualRefreshCoolingDown = true

        viewModel.pullToRefreshPrevious()
        assertTrue(viewModel.previousRefreshing.value)

        advanceTimeBy(1.seconds)
        runCurrent()
        assertFalse(viewModel.previousRefreshing.value)
        assertEquals(0, repository.manualRefreshPreviousCount)
    }

    @Test
    fun `the update row carries when the next launch was fetched`() = runTest {
        val viewModel = viewModel()

        assertNull(viewModel.nextLaunchUpdate.first().fetchedAt)

        repository.nextLaunchFetchedAt.value = 1_800_000_000_000
        assertEquals(1_800_000_000_000, viewModel.nextLaunchUpdate.first().fetchedAt)
    }
}
