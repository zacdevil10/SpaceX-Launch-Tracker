package uk.co.zac_h.spacex.feature.launch

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import uk.co.zac_h.spacex.core.testing.FakeLaunchRepository
import uk.co.zac_h.spacex.core.testing.FakeNewsRepository
import uk.co.zac_h.spacex.core.testing.MainDispatcherRule
import uk.co.zac_h.spacex.core.testing.testLaunch

@OptIn(ExperimentalCoroutinesApi::class)
class LaunchDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val launchRepository = FakeLaunchRepository()
    private val newsRepository = FakeNewsRepository()
    private val launch = testLaunch(id = "crew-12", name = "Crew-12")

    private fun viewModel(
        launchId: String = launch.id,
    ) = LaunchDetailViewModel(launchId, launchRepository, newsRepository)

    /** Stands in for the screen: the state only leaves loading while something collects it. */
    private fun TestScope.observe(viewModel: LaunchDetailViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    @Test
    fun `the state is loading until the screen observes it`() {
        launchRepository.storedLaunches.value = listOf(launch)

        assertEquals(LaunchDetailUiState.Loading, viewModel().uiState.value)
    }

    @Test
    fun `a stored launch is loaded`() = runTest {
        launchRepository.storedLaunches.value = listOf(launch, testLaunch(id = "other"))
        val viewModel = viewModel()

        observe(viewModel)

        assertEquals(LaunchDetailUiState.Loaded(LaunchItem(launch)), viewModel.uiState.value)
    }

    @Test
    fun `a launch that is not stored is not found, then loads once it is stored`() = runTest {
        val viewModel = viewModel()

        observe(viewModel)
        assertEquals(LaunchDetailUiState.NotFound, viewModel.uiState.value)

        launchRepository.storedLaunches.value = listOf(launch)
        assertEquals(LaunchDetailUiState.Loaded(LaunchItem(launch)), viewModel.uiState.value)
    }

    @Test
    fun `a change to the stored launch reaches the screen`() = runTest {
        launchRepository.storedLaunches.value = listOf(launch)
        val viewModel = viewModel()
        observe(viewModel)

        val renamed = launch.copy(name = "Crew-12 (delayed)")
        launchRepository.storedLaunches.value = listOf(renamed)

        assertEquals(LaunchDetailUiState.Loaded(LaunchItem(renamed)), viewModel.uiState.value)
    }

    @Test
    fun `articles are asked for by this launch's id`() {
        viewModel()

        assertEquals(listOf<String?>(launch.id), newsRepository.requestedLaunchIds)
    }
}
