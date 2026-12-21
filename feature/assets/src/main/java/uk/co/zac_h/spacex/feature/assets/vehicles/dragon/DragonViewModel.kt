package uk.co.zac_h.spacex.feature.assets.vehicles.dragon

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.common.filter.FilterOrder
import uk.co.zac_h.spacex.core.common.filter.toFilter
import uk.co.zac_h.spacex.core.common.utils.sortedBy
import uk.co.zac_h.spacex.core.data.VehicleRepository
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.model.Order
import uk.co.zac_h.spacex.feature.assets.vehicles.AgencyVehiclesViewModel
import uk.co.zac_h.spacex.feature.assets.vehicles.VehicleItem
import javax.inject.Inject

@HiltViewModel
class DragonViewModel @Inject constructor(
    repository: VehicleRepository,
) : AgencyVehiclesViewModel<DragonFilterState>(repository, DragonFilterState()) {

    override val vehicles: Flow<ApiResult<List<VehicleItem>>> =
        repository.spacecraftConfigurations
            .map { configurations -> configurations?.map(::SecondStageItem) }
            .filtered { dragons, filter ->
                dragons.sortedBy(filter.order.value) { item -> item.maidenFlightMillis }
            }

    fun updateOrder(order: Order) {
        updateFilter { it.copy(order = order.toFilter()) }
    }
}

data class DragonFilterState(
    val order: FilterOrder = FilterOrder(),
)
