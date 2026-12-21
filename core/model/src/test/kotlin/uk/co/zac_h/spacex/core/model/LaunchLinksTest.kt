package uk.co.zac_h.spacex.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchLinksTest {

    @Test
    fun `a launch link carries the launch id`() {
        assertEquals(
            "https://spacex.zac-h.co.uk/launch/9d576892-dc3c-4b2c-8b1e-4b9d3f0a2c11",
            LaunchLinks.launch("9d576892-dc3c-4b2c-8b1e-4b9d3f0a2c11"),
        )
    }

    @Test
    fun `the launches link opens the list`() {
        assertEquals("https://spacex.zac-h.co.uk/launches", LaunchLinks.launches)
    }
}
