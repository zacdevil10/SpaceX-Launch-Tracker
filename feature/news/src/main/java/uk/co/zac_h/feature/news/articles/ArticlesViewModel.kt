package uk.co.zac_h.feature.news.articles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.data.NewsRepository
import javax.inject.Inject

@HiltViewModel
class ArticlesViewModel @Inject constructor(
    private val repository: NewsRepository
) : ViewModel() {

    val articlesLiveData: Flow<PagingData<ArticleItem>> = repository.articles()
        .map { page -> page.map(::ArticleItem) }
        .cachedIn(viewModelScope)
}