package uk.co.zac_h.spacex.feature.assets.vehicles

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import uk.co.zac_h.spacex.core.common.UiState
import uk.co.zac_h.spacex.core.common.filter.toFilter
import uk.co.zac_h.spacex.core.model.Order
import uk.co.zac_h.spacex.core.model.RocketFamily
import uk.co.zac_h.spacex.core.model.RocketType
import uk.co.zac_h.spacex.core.testing.FakeVehicleRepository
import uk.co.zac_h.spacex.core.testing.MainDispatcherRule
import uk.co.zac_h.spacex.core.testing.testRocket
import uk.co.zac_h.spacex.feature.assets.vehicles.rockets.RocketViewModel
import uk.co.zac_h.spacex.feature.assets.vehicles.rockets.RocketsFilterState
import java.time.LocalDate

/**
 * The rockets list: its filters and order, and what it shows while the agency refreshes. Rockets
 * that haven't flown yet sort as the newest: last when oldest first, first when newest first.
 */
class RocketViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeVehicleRepository()
    private val offline = IllegalStateException("offline")

    private val falconNine = testRocket(
        id = 1,
        type = RocketType.FALCON_NINE,
        maidenFlight = LocalDate.of(2010, 6, 4),
    )
    private val falconHeavy = testRocket(
        id = 2,
        type = RocketType.FALCON_HEAVY,
        maidenFlight = LocalDate.of(2018, 2, 6),
    )
    private val falconOne = testRocket(
        id = 3,
        type = RocketType.FALCON_ONE,
        maidenFlight = LocalDate.of(2006, 3, 24),
    )
    private val starship = testRocket(
        id = 4,
        type = RocketType.STARSHIP,
        family = RocketFamily.STARSHIP,
        maidenFlight = LocalDate.of(2023, 4, 20),
    )
    private val unflown = testRocket(
        id = 5,
        type = RocketType.STARSHIP,
        family = RocketFamily.STARSHIP,
        maidenFlight = null,
    )

    private fun viewModel() = RocketViewModel(repository)

    private fun storeAll() {
        repository.rockets.value = listOf(falconNine, falconHeavy, falconOne, starship, unflown)
    }

    /** The ids of the rockets the list shows, in order. */
    private suspend fun RocketViewModel.shownIds(): List<Any> {
        val result = vehicles.first()
        assertTrue("expected rockets but was $result", result is UiState.Success)
        return (result as UiState.Success).data.map { it.id }
    }

    // Refreshing the agency

    @Test
    fun `opening the list refreshes the agency once, unforced`() {
        viewModel()

        assertEquals(listOf(false), repository.refreshAgencyCalls)
    }

    @Test
    fun `refresh asks for the agency again`() {
        val viewModel = viewModel()

        viewModel.refresh()

        assertEquals(listOf(false, false), repository.refreshAgencyCalls)
    }

    @Test
    fun `nothing stored is loading while the first refresh runs`() = runTest {
        repository.holdRefreshes()

        assertEquals(UiState.Loading, viewModel().vehicles.first())
    }

    @Test
    fun `nothing stored after a failed refresh is an error`() = runTest {
        repository.refreshAgencyFailure = offline

        assertEquals(UiState.Error(offline), viewModel().vehicles.first())
    }

    @Test
    fun `stored rockets are shown after a failed refresh`() = runTest {
        storeAll()
        repository.refreshAgencyFailure = offline

        assertEquals(listOf(3, 1, 2, 4, 5), viewModel().shownIds())
    }

    @Test
    fun `retrying after a failure goes back to loading`() = runTest {
        repository.refreshAgencyFailure = offline
        val viewModel = viewModel()
        assertEquals(UiState.Error(offline), viewModel.vehicles.first())

        repository.holdRefreshes()
        viewModel.refresh()

        assertEquals(UiState.Loading, viewModel.vehicles.first())
    }

    // Order

    @Test
    fun `rockets are oldest first by default, with unflown rockets last`() = runTest {
        storeAll()

        assertEquals(listOf(3, 1, 2, 4, 5), viewModel().shownIds())
    }

    @Test
    fun `newest first puts unflown rockets at the top`() = runTest {
        storeAll()
        val viewModel = viewModel()

        viewModel.updateOrder(Order.DESCENDING)

        assertEquals(listOf(5, 4, 2, 1, 3), viewModel.shownIds())
    }

    // Filters

    @Test
    fun `choosing a family shows only that family`() = runTest {
        storeAll()
        val viewModel = viewModel()

        viewModel.filterByRocketFamily(RocketFamily.FALCON)

        assertEquals(listOf(3, 1, 2), viewModel.shownIds())
    }

    @Test
    fun `choosing the selected family again clears it`() = runTest {
        storeAll()
        val viewModel = viewModel()

        viewModel.filterByRocketFamily(RocketFamily.FALCON)
        viewModel.filterByRocketFamily(RocketFamily.FALCON)

        assertEquals(RocketFamily.NONE, viewModel.filter.value.family.value)
        assertEquals(listOf(3, 1, 2, 4, 5), viewModel.shownIds())
    }

    @Test
    fun `types narrow a family, and choosing a type again removes it`() = runTest {
        storeAll()
        val viewModel = viewModel()

        viewModel.filterByRocketFamily(RocketFamily.FALCON)
        viewModel.filterByRocketType(RocketType.FALCON_HEAVY)
        viewModel.filterByRocketType(RocketType.FALCON_ONE)
        assertEquals(listOf(3, 2), viewModel.shownIds())

        viewModel.filterByRocketType(RocketType.FALCON_HEAVY)
        assertEquals(listOf(3), viewModel.shownIds())
    }

    @Test
    fun `choosing Falcon again keeps the chosen types`() = runTest {
        val viewModel = viewModel()

        viewModel.filterByRocketType(RocketType.FALCON_NINE)
        viewModel.filterByRocketFamily(RocketFamily.FALCON)

        assertEquals(listOf(RocketType.FALCON_NINE), viewModel.filter.value.type.value)
    }

    @Test
    fun `choosing another family clears the Falcon types`() = runTest {
        storeAll()
        val viewModel = viewModel()

        viewModel.filterByRocketFamily(RocketFamily.FALCON)
        viewModel.filterByRocketType(RocketType.FALCON_NINE)
        viewModel.filterByRocketFamily(RocketFamily.STARSHIP)

        assertEquals(emptyList<RocketType>(), viewModel.filter.value.type.value)
        assertEquals(listOf(4, 5), viewModel.shownIds())
    }

    @Test
    fun `filters and order apply together`() = runTest {
        storeAll()
        val viewModel = viewModel()

        viewModel.filterByRocketFamily(RocketFamily.FALCON)
        viewModel.updateOrder(Order.DESCENDING)

        assertEquals(listOf(2, 1, 3), viewModel.shownIds())
    }

    @Test
    fun `newly stored rockets are filtered too`() = runTest {
        val viewModel = viewModel()
        viewModel.filterByRocketFamily(RocketFamily.STARSHIP)

        storeAll()

        assertEquals(listOf(4, 5), viewModel.shownIds())
    }

    @Test
    fun `resetting the filter shows everything oldest first again`() = runTest {
        storeAll()
        val viewModel = viewModel()
        viewModel.filterByRocketFamily(RocketFamily.FALCON)
        viewModel.filterByRocketType(RocketType.FALCON_NINE)
        viewModel.updateOrder(Order.DESCENDING)

        viewModel.resetFilter()

        assertEquals(RocketsFilterState(), viewModel.filter.value)
        assertEquals(listOf(3, 1, 2, 4, 5), viewModel.shownIds())
    }

    @Test
    fun `the filter state reports what is chosen`() {
        val viewModel = viewModel()

        viewModel.filterByRocketFamily(RocketFamily.FALCON)
        viewModel.filterByRocketType(RocketType.FALCON_HEAVY)
        viewModel.updateOrder(Order.DESCENDING)

        assertEquals(
            RocketsFilterState(
                family = RocketFamily.FALCON.toFilter(),
                type = listOf(RocketType.FALCON_HEAVY).toFilter(),
                order = Order.DESCENDING.toFilter(),
            ),
            viewModel.filter.value,
        )
    }
}
