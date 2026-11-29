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
 * it polls, when the refresh button is ignored, and what is shown while a refresh runs or fails.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LaunchesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeLaunchRepository()
    private val launch = testLaunch()
    private val offline = IllegalStateException("offline")

    private fun viewModel() = LaunchesViewModel(repository, mainDispatcherRule.timeSource)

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
            viewModel.upcomingLaunches.first()
        )
    }

    @Test
    fun `stored launches are shown after a refresh fails`() = runTest {
        repository.upcomingLaunches.value = listOf(launch)
        repository.refreshUpcomingResult = ApiResult.Failure(offline)

        val viewModel = viewModel()

        assertEquals(
            ApiResult.Success(listOf(LaunchItem(launch))),
            viewModel.upcomingLaunches.first()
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
    fun `launches appear when a refresh stores them, and retrying goes back to pending`() = runTest {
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
    fun `a second tap within the cooldown is ignored`() = runTest {
        val viewModel = viewModel()

        viewModel.refreshNextLaunch()
        advanceTimeBy(30.seconds - 1.milliseconds)
        viewModel.refreshNextLaunch()

        assertEquals(1, repository.refreshNextLaunchCalls.size)
    }

    @Test
    fun `a tap after the cooldown refreshes again`() = runTest {
        val viewModel = viewModel()

        viewModel.refreshNextLaunch()
        advanceTimeBy(30.seconds)
        viewModel.refreshNextLaunch()

        assertEquals(2, repository.refreshNextLaunchCalls.size)
    }

    @Test
    fun `the cooldown comes from the repository`() = runTest {
        repository.manualRefreshCooldown = 2.minutes
        val viewModel = viewModel()

        viewModel.refreshNextLaunch()
        advanceTimeBy(1.minutes)
        viewModel.refreshNextLaunch()
        assertEquals(1, repository.refreshNextLaunchCalls.size)

        advanceTimeBy(1.minutes)
        viewModel.refreshNextLaunch()
        assertEquals(2, repository.refreshNextLaunchCalls.size)
    }

    @Test
    fun `an ignored tap does not restart the cooldown`() = runTest {
        val viewModel = viewModel()

        viewModel.refreshNextLaunch()
        advanceTimeBy(20.seconds)
        viewModel.refreshNextLaunch()
        advanceTimeBy(10.seconds)
        viewModel.refreshNextLaunch()

        assertEquals(2, repository.refreshNextLaunchCalls.size)
    }

    @Test
    fun `a tap is ignored while a refresh is still running, even after the cooldown`() = runTest {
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
            viewModel.nextLaunchUpdate.first()
        )
    }

    @Test
    fun `the update row carries when the next launch was fetched`() = runTest {
        val viewModel = viewModel()

        assertNull(viewModel.nextLaunchUpdate.first().fetchedAt)

        repository.nextLaunchFetchedAt.value = 1_800_000_000_000
        assertEquals(1_800_000_000_000, viewModel.nextLaunchUpdate.first().fetchedAt)
    }
}
