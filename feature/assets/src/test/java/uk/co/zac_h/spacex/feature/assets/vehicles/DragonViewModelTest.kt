package uk.co.zac_h.spacex.feature.assets.vehicles

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.model.Order
import uk.co.zac_h.spacex.core.testing.FakeVehicleRepository
import uk.co.zac_h.spacex.core.testing.MainDispatcherRule
import uk.co.zac_h.spacex.core.testing.testSpacecraftConfiguration
import uk.co.zac_h.spacex.feature.assets.vehicles.dragon.DragonFilterState
import uk.co.zac_h.spacex.feature.assets.vehicles.dragon.DragonViewModel
import java.time.LocalDate

/** The Dragon designs list: its order, and what it shows while the agency refreshes. */
class DragonViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeVehicleRepository()

    private val cargo = testSpacecraftConfiguration(
        id = 1,
        name = "Cargo Dragon",
        maidenFlight = LocalDate.of(2010, 12, 8),
    )
    private val crew = testSpacecraftConfiguration(
        id = 2,
        name = "Crew Dragon",
        maidenFlight = LocalDate.of(2019, 3, 2),
    )
    private val unflown = testSpacecraftConfiguration(id = 3, name = "Next", maidenFlight = null)

    private fun viewModel() = DragonViewModel(repository)

    private suspend fun DragonViewModel.shownIds(): List<Any> =
        (vehicles.first() as ApiResult.Success).result.map { it.id }

    @Test
    fun `opening the list refreshes the agency once, unforced`() {
        viewModel()

        assertEquals(listOf(false), repository.refreshAgencyCalls)
    }

    @Test
    fun `nothing stored after a failed refresh is an error`() = runTest {
        val offline = ApiResult.Failure(IllegalStateException("offline"))
        repository.refreshAgencyResult = offline

        assertEquals(offline, viewModel().vehicles.first())
    }

    @Test
    fun `designs are oldest first by default, with unflown designs last`() = runTest {
        repository.spacecraftConfigurations.value = listOf(crew, unflown, cargo)

        assertEquals(listOf(1, 2, 3), viewModel().shownIds())
    }

    @Test
    fun `newest first puts unflown designs at the top, and reset goes back`() = runTest {
        repository.spacecraftConfigurations.value = listOf(crew, unflown, cargo)
        val viewModel = viewModel()

        viewModel.updateOrder(Order.DESCENDING)
        assertEquals(listOf(3, 2, 1), viewModel.shownIds())

        viewModel.resetFilter()
        assertEquals(DragonFilterState(), viewModel.filter.value)
        assertEquals(listOf(1, 2, 3), viewModel.shownIds())
    }
}
