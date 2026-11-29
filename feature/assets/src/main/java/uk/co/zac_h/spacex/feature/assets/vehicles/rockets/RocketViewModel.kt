package uk.co.zac_h.spacex.feature.assets.vehicles.rockets

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.common.filter.FilterOrder
import uk.co.zac_h.spacex.core.common.filter.RocketFamilyFilter
import uk.co.zac_h.spacex.core.common.filter.RocketTypeFilter
import uk.co.zac_h.spacex.core.common.filter.toFilter
import uk.co.zac_h.spacex.core.common.utils.filterAll
import uk.co.zac_h.spacex.core.common.utils.sortedBy
import uk.co.zac_h.spacex.core.data.VehicleRepository
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.model.Order
import uk.co.zac_h.spacex.core.model.RocketFamily
import uk.co.zac_h.spacex.core.model.RocketType
import uk.co.zac_h.spacex.feature.assets.vehicles.AgencyVehiclesViewModel
import uk.co.zac_h.spacex.feature.assets.vehicles.VehicleItem
import javax.inject.Inject

@HiltViewModel
class RocketViewModel @Inject constructor(
    repository: VehicleRepository
) : AgencyVehiclesViewModel<RocketsFilterState>(repository, RocketsFilterState()) {

    override val vehicles: Flow<ApiResult<List<VehicleItem>>> =
        repository.rockets
            .map { rockets -> rockets?.map(::RocketItem) }
            .filtered { rockets, filter ->
                rockets.filterAll(
                    if (filter.family.isFiltered) { rocket ->
                        rocket.family == filter.family.value
                    } else null,
                    if (filter.type.isFiltered) { rocket ->
                        rocket.type in filter.type.value
                    } else null
                ).sortedBy(filter.order.value) { rocket -> rocket.maidenFlightMillis }
            }

    fun filterByRocketFamily(family: RocketFamily) {
        updateFilter {
            it.copy(
                family = if (it.family.value == family) {
                    RocketFamily.NONE.toFilter()
                } else {
                    family.toFilter()
                },
                type = if (family != RocketFamily.FALCON) RocketTypeFilter() else it.type
            )
        }
    }

    fun filterByRocketType(type: RocketType) {
        updateFilter {
            val list = it.type.value.toMutableList()
            if (type in list) list.remove(type) else list.add(type)

            it.copy(type = list.toFilter())
        }
    }

    fun updateOrder(order: Order) {
        updateFilter { it.copy(order = order.toFilter()) }
    }
}

data class RocketsFilterState(
    val family: RocketFamilyFilter = RocketFamilyFilter(),
    val type: RocketTypeFilter = RocketTypeFilter(),
    val order: FilterOrder = FilterOrder()
)
