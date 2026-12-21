package uk.co.zac_h.spacex

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uk.co.zac_h.spacex.core.notifications.AlertNotifier

class DeepLinksTest {

    private val id = "b0d27def-0a88-44c3-a947-1fd5b8503e2c"

    @Test
    fun `a launch link opens the launch above the launch list`() {
        assertEquals(
            DeepLink(TopLevelNavigation.Launches, listOf(LaunchDetailKey(id))),
            DeepLinks.parse("https://spacex.zac-h.co.uk/launch/$id"),
        )
    }

    @Test
    fun `builds the link it parses`() {
        assertEquals(
            listOf(LaunchDetailKey(id)),
            DeepLinks.parse(DeepLinks.launch(id))?.backStack,
        )
    }

    @Test
    fun `the link in a launch alert is one the app opens`() {
        assertEquals(DeepLinks.launch(id), AlertNotifier.launchLink(id))
    }

    @Test
    fun `a launch id that isn't a UUID opens the list`() {
        assertEquals(
            DeepLink(TopLevelNavigation.Launches, emptyList()),
            DeepLinks.parse("https://spacex.zac-h.co.uk/launch/test-launch"),
        )
    }

    @Test
    fun `the launches link opens the list`() {
        assertEquals(
            DeepLink(TopLevelNavigation.Launches, emptyList()),
            DeepLinks.parse(DeepLinks.launches),
        )
        assertEquals(
            DeepLink(TopLevelNavigation.Launches, emptyList()),
            DeepLinks.parse("https://spacex.zac-h.co.uk/launches/"),
        )
    }

    @Test
    fun `anything else is not a deep link`() {
        assertNull(DeepLinks.parse(null))
        assertNull(DeepLinks.parse("https://spacex.zac-h.co.uk"))
        assertNull(DeepLinks.parse("https://spacex.zac-h.co.uk/launch"))
        assertNull(DeepLinks.parse("https://spacex.zac-h.co.uk/launch/$id/extra"))
        assertNull(DeepLinks.parse("https://example.com/launch/$id"))
        assertNull(DeepLinks.parse("http://spacex.zac-h.co.uk/launch/$id"))
        assertNull(DeepLinks.parse("not a link"))
    }
}
