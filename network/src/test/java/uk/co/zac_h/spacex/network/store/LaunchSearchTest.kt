package uk.co.zac_h.spacex.network.store

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.co.zac_h.spacex.network.dto.spacex.LaunchLibraryPaginatedResponse
import uk.co.zac_h.spacex.network.launchlibrary.model.LaunchDetailedDto
import uk.co.zac_h.spacex.network.retrofit.networkJson

class LaunchSearchTest {

    /** Real upcoming launches captured from Launch Library (src/test/resources). */
    private val fixture: List<LaunchDetailedDto> by lazy {
        val resource = javaClass.classLoader?.getResource("launchlibrary/upcoming.json")
        val text = checkNotNull(resource).readText()
        networkJson
            .decodeFromString<LaunchLibraryPaginatedResponse<LaunchDetailedDto>>(text)
            .results
    }

    @Test
    fun `a query is split into lower case words`() {
        assertEquals(listOf("starlink", "10-12"), LaunchSearch.terms("  Starlink   10-12 "))
    }

    @Test
    fun `a blank query has no words`() {
        assertEquals(emptyList<String>(), LaunchSearch.terms("   "))
        assertEquals(emptyList<String>(), LaunchSearch.terms(""))
    }

    @Test
    fun `words past the fourth stay with the last one`() {
        assertEquals(
            listOf("a", "b", "c", "d e f"),
            LaunchSearch.terms("a b c d e f"),
        )
    }

    @Test
    fun `unused arguments match everything`() {
        assertEquals(listOf("falcon", "heavy", "", ""), LaunchSearch.likeArguments("Falcon Heavy"))
        assertEquals(listOf("", "", "", ""), LaunchSearch.likeArguments(""))
    }

    @Test
    fun `wildcards in a query are looked for as written`() {
        assertEquals(
            listOf("100\\%", "a\\_b", "c\\\\d", ""),
            LaunchSearch.likeArguments("100% a_b c\\d"),
        )
    }

    @Test
    fun `a launch can be found by its name, rocket and launch site`() {
        val launch = fixture.first()
        val text = launch.searchText()

        assertEquals(text.lowercase(), text)
        val searchable = listOfNotNull(
            launch.name,
            launch.rocket?.configuration?.name,
            launch.pad?.name,
            launch.pad?.location?.name,
        )
        assertTrue("the fixture has a name, rocket or pad", searchable.isNotEmpty())
        searchable.forEach { assertTrue("$it is searchable", it.lowercase() in text) }
    }

    @Test
    fun `the search text is stored with the launch`() {
        val launch = fixture.first()

        assertEquals(launch.searchText(), launch.toEntity(upcoming = true).searchText)
    }
}
