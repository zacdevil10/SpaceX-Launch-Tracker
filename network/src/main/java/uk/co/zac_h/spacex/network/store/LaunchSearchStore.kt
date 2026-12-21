package uk.co.zac_h.spacex.network.store

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.flatMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.database.LaunchDao
import uk.co.zac_h.spacex.network.PREVIOUS_LAUNCHES_PAGE_SIZE
import uk.co.zac_h.spacex.network.launchlibrary.model.LaunchDetailedDto
import javax.inject.Inject

/**
 * Search over the launches [LaunchStore] keeps in the database. It makes no calls, so it only
 * finds launches already on the device: [LaunchStore.oldestPreviousNet] says how far back those go.
 */
class LaunchSearchStore @Inject constructor(
    private val launchDao: LaunchDao,
) {

    /**
     * Stored launches matching [query], upcoming first and then most recent first, paged from the
     * database. A blank query matches nothing.
     */
    fun searchLaunches(
        query: String,
        pageSize: Int = PREVIOUS_LAUNCHES_PAGE_SIZE,
    ): Flow<PagingData<LaunchDetailedDto>> {
        if (LaunchSearch.terms(query).isEmpty()) return flowOf(PagingData.empty())
        val terms = LaunchSearch.likeArguments(query)
        val (term1, term2, term3) = terms
        return Pager(config = PagingConfig(pageSize = pageSize)) {
            launchDao.searchPagingSource(term1, term2, term3, terms.last())
        }.flow.map { page ->
            page.flatMap { listOfNotNull(it.decode()) }
        }
    }
}
