package uk.co.zac_h.spacex.feature.assets.vehicles

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import uk.co.zac_h.spacex.core.testing.FakeAstronautRepository
import uk.co.zac_h.spacex.core.testing.FakeVehicleRepository
import uk.co.zac_h.spacex.core.testing.MainDispatcherRule
import uk.co.zac_h.spacex.core.testing.testAstronaut
import uk.co.zac_h.spacex.core.testing.testLauncher
import uk.co.zac_h.spacex.core.testing.testRocket
import uk.co.zac_h.spacex.core.testing.testSpacecraft
import uk.co.zac_h.spacex.core.testing.testSpacecraftConfiguration
import uk.co.zac_h.spacex.feature.assets.astronauts.AstronautItem
import uk.co.zac_h.spacex.feature.assets.vehicles.dragon.SecondStageItem
import uk.co.zac_h.spacex.feature.assets.vehicles.launcher.CoreItem
import uk.co.zac_h.spacex.feature.assets.vehicles.rockets.RocketItem
import uk.co.zac_h.spacex.feature.assets.vehicles.spacecraft.SpacecraftItem

/** An asset's detail pane finds the asset of the type it was opened for, by id. */
@OptIn(ExperimentalCoroutinesApi::class)
class VehicleDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val vehicles = FakeVehicleRepository()
    private val astronauts = FakeAstronautRepository()

    private fun viewModel(
        type: VehicleType,
        id: String,
    ) = VehicleDetailViewModel(type, id, vehicles, astronauts)

    /** Stands in for the screen: the state only leaves loading while it is collected. */
    private fun TestScope.observe(viewModel: VehicleDetailViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    private fun TestScope.loaded(
        type: VehicleType,
        id: String,
    ): VehicleDetailUiState {
        val viewModel = viewModel(type, id)
        observe(viewModel)
        return viewModel.uiState.value
    }

    @Test
    fun `the state is loading until the screen observes it`() {
        vehicles.rockets.value = listOf(testRocket(id = 7))

        assertEquals(VehicleDetailUiState.Loading, viewModel(VehicleType.ROCKET, "7").uiState.value)
    }

    @Test
    fun `each type is looked up in its own list`() = runTest {
        val rocket = testRocket(id = 7)
        val design = testSpacecraftConfiguration(id = 7)
        val booster = testLauncher(id = 7)
        val capsule = testSpacecraft(id = 7)
        val astronaut = testAstronaut(id = 7)
        vehicles.rockets.value = listOf(testRocket(id = 1), rocket)
        vehicles.spacecraftConfigurations.value = listOf(design)
        vehicles.storedLaunchers.value = listOf(booster)
        vehicles.storedSpacecraft.value = listOf(capsule)
        astronauts.storedAstronauts.value = listOf(astronaut)

        assertEquals(
            VehicleDetailUiState.Loaded(RocketItem(rocket)),
            loaded(VehicleType.ROCKET, "7"),
        )
        assertEquals(
            VehicleDetailUiState.Loaded(SecondStageItem(design)),
            loaded(VehicleType.SECOND_STAGE, "7"),
        )
        assertEquals(
            VehicleDetailUiState.Loaded(CoreItem(booster)),
            loaded(VehicleType.CORE, "7"),
        )
        assertEquals(
            VehicleDetailUiState.Loaded(SpacecraftItem(capsule)),
            loaded(VehicleType.CAPSULE, "7"),
        )
        assertEquals(
            VehicleDetailUiState.Loaded(AstronautItem(astronaut)),
            loaded(VehicleType.ASTRONAUT, "7"),
        )
    }

    @Test
    fun `an id that is not stored is not found`() = runTest {
        vehicles.rockets.value = listOf(testRocket(id = 1))

        assertEquals(VehicleDetailUiState.NotFound, loaded(VehicleType.ROCKET, "2"))
        assertEquals(VehicleDetailUiState.NotFound, loaded(VehicleType.ASTRONAUT, "1"))
    }

    @Test
    fun `a rocket is not found before the agency is first fetched, then loads`() = runTest {
        val viewModel = viewModel(VehicleType.ROCKET, "7")
        observe(viewModel)
        assertEquals(VehicleDetailUiState.NotFound, viewModel.uiState.value)

        val rocket = testRocket(id = 7)
        vehicles.rockets.value = listOf(rocket)

        assertEquals(VehicleDetailUiState.Loaded(RocketItem(rocket)), viewModel.uiState.value)
    }
}
