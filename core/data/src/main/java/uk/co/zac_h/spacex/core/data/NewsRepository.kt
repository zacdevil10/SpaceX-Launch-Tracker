package uk.co.zac_h.spacex.core.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.data.mapper.toArticle
import uk.co.zac_h.spacex.core.model.Article
import uk.co.zac_h.spacex.network.datasource.remote.news.SpaceflightNewsPagingSource
import uk.co.zac_h.spacex.network.retrofit.SpaceflightNewsClient
import uk.co.zac_h.spacex.network.retrofit.SpaceflightNewsService
import javax.inject.Inject

/** Spaceflight News articles. An interface so ViewModel tests can use a fake. */
interface NewsRepository {

    /** Articles about SpaceX, or only those about the launch with [launchId] when it is given. */
    fun articles(
        launchId: String? = null,
    ): Flow<PagingData<Article>>
}

/** [NewsRepository] that fetches articles live, page by page. Not cached. */
internal class SpaceflightNewsRepository @Inject constructor(
    @SpaceflightNewsClient private val httpService: SpaceflightNewsService,
) : NewsRepository {

    override fun articles(launchId: String?): Flow<PagingData<Article>> =
        Pager(PagingConfig(pageSize = PAGE_SIZE)) {
            SpaceflightNewsPagingSource(httpService = httpService, launch = launchId)
        }.flow.map { page -> page.map { it.toArticle() } }

    private companion object {
        const val PAGE_SIZE = 10
    }
}
