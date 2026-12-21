package uk.co.zac_h.spacex.feature.assets.vehicles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.data.VehicleRepository
import uk.co.zac_h.spacex.feature.assets.vehicles.launcher.CoreItem
import uk.co.zac_h.spacex.feature.assets.vehicles.spacecraft.SpacecraftItem
import javax.inject.Inject

/**
 * The vehicle lists that are loaded a page at a time: boosters and spacecraft. Neither list is
 * loaded until its tab first collects it.
 */
@HiltViewModel
class PagedVehiclesViewModel @Inject constructor(
    repository: VehicleRepository,
) : ViewModel() {

    val launchers: Flow<PagingData<CoreItem>> =
        repository.launchers().map { page -> page.map(::CoreItem) }.cachedIn(viewModelScope)

    val spacecraft: Flow<PagingData<SpacecraftItem>> =
        repository.spacecraft().map { page -> page.map(::SpacecraftItem) }.cachedIn(viewModelScope)
}
