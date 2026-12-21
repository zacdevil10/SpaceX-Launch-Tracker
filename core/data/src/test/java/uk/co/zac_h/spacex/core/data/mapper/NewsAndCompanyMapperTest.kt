package uk.co.zac_h.spacex.core.data.mapper

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uk.co.zac_h.spacex.network.dto.news.ArticleResponse
import uk.co.zac_h.spacex.network.launchlibrary.model.AgencyEndpointDetailedDto
import java.time.Instant

class NewsAndCompanyMapperTest {

    // The same settings as the app's API clients.
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun article(publishedAt: String) = json.decodeFromString<ArticleResponse>(
        """
        {
          "id": 31000,
          "title": "Starship flies again",
          "url": "https://example.com/starship",
          "image_url": "https://example.com/starship.jpg",
          "news_site": "Example News",
          "summary": "A summary.",
          "published_at": "$publishedAt",
          "updated_at": "2026-11-27T13:00:00Z",
          "featured": false,
          "launches": [{"launch_id": "b0d27def", "provider": "Launch Library 2"}]
        }
        """,
    )

    @Test
    fun `maps an article`() {
        val article = article("2026-11-27T12:30:15.123456Z").toArticle()

        assertEquals(31000, article.id)
        assertEquals("Starship flies again", article.title)
        assertEquals("https://example.com/starship", article.url)
        assertEquals("https://example.com/starship.jpg", article.imageUrl)
        assertEquals("Example News", article.site)
        assertEquals("A summary.", article.summary)
        assertEquals(Instant.parse("2026-11-27T12:30:15.123456Z"), article.published)
        assertEquals(Instant.parse("2026-11-27T13:00:00Z"), article.updated)
    }

    @Test
    fun `an article with a malformed date has no date`() {
        assertNull(article("yesterday").toArticle().published)
    }

    @Test
    fun `maps the agency to the company`() {
        val company = json.decodeFromString<AgencyEndpointDetailedDto>(
            """
            {
              "id": 121,
              "name": "SpaceX",
              "description": "Space Exploration Technologies Corp.",
              "administrator": "CEO: Elon Musk",
              "founding_year": 2002,
              "total_launch_count": 600,
              "info_url": "https://www.spacex.com",
              "wiki_url": "https://en.wikipedia.org/wiki/SpaceX"
            }
            """,
        ).toCompany()

        assertEquals(121, company.id)
        assertEquals("SpaceX", company.name)
        assertEquals("Space Exploration Technologies Corp.", company.description)
        assertEquals("CEO: Elon Musk", company.administrator)
        assertEquals(2002, company.foundingYear)
        assertEquals(600, company.totalLaunchCount)
        assertEquals("https://www.spacex.com", company.websiteUrl)
        assertEquals("https://en.wikipedia.org/wiki/SpaceX", company.wikiUrl)
    }
}
