package uk.co.zac_h.spacex.core.testing

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import uk.co.zac_h.spacex.core.data.NewsRepository
import uk.co.zac_h.spacex.core.model.Article

/** A [NewsRepository] with no articles, which records the launch each request was for. */
class FakeNewsRepository : NewsRepository {

    /** The `launchId` argument of each call, in order. */
    val requestedLaunchIds = mutableListOf<String?>()

    override fun articles(launchId: String?): Flow<PagingData<Article>> {
        requestedLaunchIds += launchId
        return flowOf(PagingData.empty())
    }
}
