package uk.co.zac_h.feature.news.articles

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import uk.co.zac_h.spacex.core.common.NetworkContent
import uk.co.zac_h.spacex.core.common.pagingFooter
import uk.co.zac_h.spacex.core.common.utils.convertDate
import uk.co.zac_h.spacex.core.ui.Article

private val ArticleMinWidth = 360.dp

private const val PULL_REFRESH_TIMEOUT_MILLIS = 15_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticlesScreen(
    viewModel: ArticlesViewModel = hiltViewModel()
) {
    val articles = viewModel.articlesLiveData.collectAsLazyPagingItems()

    val articlesLazyListState = rememberLazyStaggeredGridState()

    // Pulling down reloads the articles. Spaceflight News has no tight call limit, so a pull
    // needs no cooldown. The indicator shows only for a pull, not for the first load.
    var pulled by remember { mutableStateOf(false) }
    LaunchedEffect(pulled) {
        if (!pulled) return@LaunchedEffect
        // Wait for the reload to start and then finish, giving up if it never reports either.
        withTimeoutOrNull(PULL_REFRESH_TIMEOUT_MILLIS) {
            snapshotFlow { articles.loadState.refresh }
                .dropWhile { it !is LoadState.Loading }
                .first { it !is LoadState.Loading }
        }
        pulled = false
    }

    PullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        isRefreshing = pulled,
        onRefresh = {
            pulled = true
            articles.refresh()
        }
    ) {
        NetworkContent(
            result = articles
        ) {
            LazyVerticalStaggeredGrid(
                // One column on phones, more as the window widens.
                columns = StaggeredGridCells.Adaptive(minSize = ArticleMinWidth),
                state = articlesLazyListState
            ) {
                items(
                    count = articles.itemCount,
                    key = articles.itemKey { it.id }
                ) { index ->
                    val article = articles[index]

                    article?.let {
                        Article(
                            title = article.title,
                            url = article.url,
                            image = article.image,
                            site = article.site,
                            published = article.published?.convertDate()
                        )
                    }
                }

                pagingFooter(
                    loadState = articles.loadState.append,
                    retry = articles::retry
                )
            }
        }
    }
}
