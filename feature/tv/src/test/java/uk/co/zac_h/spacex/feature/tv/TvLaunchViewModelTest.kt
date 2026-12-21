package uk.co.zac_h.spacex.feature.tv

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.testing.FakeLaunchRepository
import uk.co.zac_h.spacex.core.testing.MainDispatcherRule
import uk.co.zac_h.spacex.core.testing.testLaunch
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** The TV screen's states, and the same polling and refresh rules as the phone's launches. */
@OptIn(ExperimentalCoroutinesApi::class)
class TvLaunchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeLaunchRepository()
    private val next = testLaunch(id = "next")
    private val later = testLaunch(id = "later")
    private val offline = ApiResult.Failure(IllegalStateException("offline"))

    private fun viewModel() = TvLaunchViewModel(repository)

    // What the screen shows

    @Test
    fun `opening the TV app refreshes upcoming launches once, unforced`() {
        viewModel()

        assertEquals(listOf(false), repository.refreshUpcomingCalls)
        assertEquals(emptyList<Boolean>(), repository.refreshNextLaunchCalls)
    }

    @Test
    fun `nothing stored is loading while the first refresh runs`() = runTest {
        repository.holdRefreshes()

        assertEquals(TvLaunchUiState.Loading, viewModel().uiState.first())
    }

    @Test
    fun `nothing stored after a failed refresh is an error`() = runTest {
        repository.refreshUpcomingResult = offline

        assertEquals(TvLaunchUiState.Error, viewModel().uiState.first())
    }

    @Test
    fun `nothing stored after a good refresh is no launches`() = runTest {
        assertEquals(TvLaunchUiState.NoLaunches, viewModel().uiState.first())
    }

    @Test
    fun `the soonest stored launch is shown`() = runTest {
        repository.upcomingLaunches.value = listOf(next, later)

        assertEquals(
            TvLaunchUiState.Loaded(next, isRefreshing = false),
            viewModel().uiState.first(),
        )
    }

    @Test
    fun `a stored launch is still shown after a refresh fails`() = runTest {
        repository.upcomingLaunches.value = listOf(next)
        repository.refreshUpcomingResult = offline

        assertEquals(
            TvLaunchUiState.Loaded(next, isRefreshing = false),
            viewModel().uiState.first(),
        )
    }

    @Test
    fun `a stored launch shows as refreshing while a refresh runs`() = runTest {
        repository.upcomingLaunches.value = listOf(next)
        val viewModel = viewModel()
        repository.holdRefreshes()

        viewModel.refreshNow()
        assertEquals(TvLaunchUiState.Loaded(next, isRefreshing = true), viewModel.uiState.first())

        repository.finishRefreshes()
        assertEquals(TvLaunchUiState.Loaded(next, isRefreshing = false), viewModel.uiState.first())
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
    fun `a failed poll with nothing stored is an error, and a skipped poll leaves it`() = runTest {
        val viewModel = viewModel()
        repository.pollResult = offline

        val polling = launch { viewModel.keepNextLaunchFresh() }
        runCurrent()
        assertEquals(TvLaunchUiState.Error, viewModel.uiState.first())

        repository.pollResult = null
        advanceTimeBy(10.minutes)
        runCurrent()
        assertEquals(2, repository.pollCount)
        assertEquals(TvLaunchUiState.Error, viewModel.uiState.first())

        polling.cancel()
    }

    // The Refresh button

    @Test
    fun `the Refresh button forces a refresh of the next launch`() = runTest {
        val viewModel = viewModel()

        viewModel.refreshNow()

        assertEquals(listOf(true), repository.refreshNextLaunchCalls)
    }

    @Test
    fun `a press the repository ignores as too soon puts back what was showing`() = runTest {
        repository.upcomingLaunches.value = listOf(next)
        val viewModel = viewModel()
        repository.manualRefreshCoolingDown = true

        viewModel.refreshNow()

        assertEquals(emptyList<Boolean>(), repository.refreshNextLaunchCalls)
        assertEquals(TvLaunchUiState.Loaded(next, isRefreshing = false), viewModel.uiState.first())
    }

    @Test
    fun `a press is ignored while a refresh is still running`() = runTest {
        val viewModel = viewModel()
        repository.holdRefreshes()

        viewModel.refreshNow()
        viewModel.refreshNow()

        assertEquals(1, repository.refreshNextLaunchCalls.size)
    }

    @Test
    fun `a failed manual refresh with nothing stored is an error`() = runTest {
        val viewModel = viewModel()
        repository.refreshNextLaunchResult = offline

        viewModel.refreshNow()

        assertEquals(TvLaunchUiState.Error, viewModel.uiState.first())
    }
}
