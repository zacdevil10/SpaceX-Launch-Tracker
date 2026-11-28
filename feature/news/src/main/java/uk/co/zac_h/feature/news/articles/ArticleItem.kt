package uk.co.zac_h.feature.news.articles

import uk.co.zac_h.spacex.core.common.recyclerview.RecyclerViewItem
import uk.co.zac_h.spacex.core.model.Article

data class ArticleItem(
    val id: Int,
    val title: String,
    val url: String,
    val image: String,
    val site: String,
    val summary: String,
    /** Milliseconds since the epoch, or null if the date was missing or malformed. */
    val published: Long?,
    val updated: Long?
) : RecyclerViewItem {

    constructor(article: Article) : this(
        id = article.id,
        title = article.title,
        url = article.url,
        image = article.imageUrl,
        site = article.site,
        summary = article.summary,
        published = article.published?.toEpochMilli(),
        updated = article.updated?.toEpochMilli()
    )
}