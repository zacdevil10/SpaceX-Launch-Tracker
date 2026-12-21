package uk.co.zac_h.spacex.core.data.mapper

import uk.co.zac_h.spacex.core.model.Article
import uk.co.zac_h.spacex.core.model.Company
import uk.co.zac_h.spacex.network.dto.news.ArticleResponse
import uk.co.zac_h.spacex.network.launchlibrary.model.AgencyEndpointDetailedDto

internal fun ArticleResponse.toArticle() = Article(
    id = id,
    title = title,
    url = url,
    imageUrl = imageUrl,
    site = newsSite,
    summary = summary,
    published = publishedAt.toInstantOrNull(),
    updated = updatedAt.toInstantOrNull(),
)

internal fun AgencyEndpointDetailedDto.toCompany() = Company(
    id = id,
    name = name,
    description = description,
    administrator = administrator,
    foundingYear = foundingYear,
    totalLaunchCount = totalLaunchCount,
    websiteUrl = infoUrl,
    wikiUrl = wikiUrl,
)
