package uk.co.zac_h.feature.news.articles

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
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
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import uk.co.zac_h.spacex.core.common.NetworkContent
import uk.co.zac_h.spacex.core.common.pagingFooter
import uk.co.zac_h.spacex.core.common.utils.convertDate
import uk.co.zac_h.spacex.core.ui.Article
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.SpaceXTheme

private val ArticleMinWidth = 360.dp

private const val PULL_REFRESH_TIMEOUT_MILLIS = 15_000L

@Composable
fun ArticlesScreen(
    viewModel: ArticlesViewModel = hiltViewModel(),
) {
    ArticlesContent(articles = viewModel.articles.collectAsLazyPagingItems())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArticlesContent(articles: LazyPagingItems<ArticleItem>) {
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
        isRefreshing = pulled,
        onRefresh = {
            pulled = true
            articles.refresh()
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        NetworkContent(
            result = articles,
        ) {
            LazyVerticalStaggeredGrid(
                // One column on phones, more as the window widens.
                columns = StaggeredGridCells.Adaptive(minSize = ArticleMinWidth),
                state = articlesLazyListState,
            ) {
                items(
                    count = articles.itemCount,
                    key = articles.itemKey { it.id },
                ) { index ->
                    val article = articles[index]

                    article?.let {
                        Article(
                            title = article.title,
                            url = article.url,
                            image = article.image,
                            site = article.site,
                            published = article.published?.convertDate(),
                        )
                    }
                }

                pagingFooter(
                    loadState = articles.loadState.append,
                    retry = articles::retry,
                )
            }
        }
    }
}

@DevicePreviews
@Composable
private fun ArticlesContentPreview() {
    // No published dates: they are shown relative to now, which would change every day.
    val articles = List(6) { index ->
        ArticleItem(
            id = index,
            title = "Launch roundup, week ${index + 1}: Starlink, Starship and Dragon",
            url = "https://example.com/article/$index",
            image = "",
            site = if (index % 2 == 0) "SpaceNews" else "Spaceflight Now",
            summary = "",
            published = null,
            updated = null,
        )
    }
    // LazyPagingItems shows the first page straight away only when it can read it from a
    // SharedFlow's replay cache. From a plain flow it starts empty and loading, and a screenshot
    // taken on the first frame shows only the progress bar.
    val pagingData = MutableStateFlow(PagingData.from(articles))
    SpaceXTheme {
        // The app shows the list on its scaffold's background, which the preview has to supply.
        Surface {
            ArticlesContent(articles = pagingData.collectAsLazyPagingItems())
        }
    }
}
