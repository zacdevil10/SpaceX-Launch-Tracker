package uk.co.zac_h.spacex.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.data.mapper.toCompany
import uk.co.zac_h.spacex.core.model.ApiResult
import uk.co.zac_h.spacex.core.model.Company
import uk.co.zac_h.spacex.network.store.AssetStore
import javax.inject.Inject

/** SpaceX itself, from the stored Launch Library agency that [AssetStore] keeps current. */
class CompanyRepository @Inject constructor(
    private val assetStore: AssetStore,
) {

    /** The stored company, or null until the agency has been fetched once. */
    val company: Flow<Company?> = assetStore.agency.map { it?.toCompany() }

    /** Fetches the agency if it is out of date, or always when [force]. */
    suspend fun refreshAgency(
        force: Boolean = false,
    ): ApiResult<Unit> =
        assetStore.refreshAgency(force)
}
