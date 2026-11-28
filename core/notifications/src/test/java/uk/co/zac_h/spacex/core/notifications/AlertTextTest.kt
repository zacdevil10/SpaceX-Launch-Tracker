package uk.co.zac_h.spacex.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class AlertTextTest {

    private val net = Instant.parse("2026-11-29T04:39:00Z")
    private val london = ZoneId.of("Europe/London")
    private val newYork = ZoneId.of("America/New_York")

    private fun alert(type: AlertType, net: Instant = this.net, oldNet: Instant? = null) =
        LaunchAlert(type, "id", "Falcon 9 Block 5 | USSF-380", net, oldNet, net.minusSeconds(3_600))

    @Test
    fun `reminder uses the phone's zone and 24 hour clock`() {
        val text = alertText(alert(AlertType.REMINDER), london, true, Locale.UK, net.minusSeconds(3_600))
        assertEquals("USSF-380 launches in an hour", text.title)
        assertEquals("Falcon 9 Block 5 lifts off at 04:39", text.body)
    }

    @Test
    fun `reminder uses a 12 hour clock`() {
        val text = alertText(alert(AlertType.REMINDER), newYork, false, Locale.US, net.minusSeconds(3_600))
        assertEquals("Falcon 9 Block 5 lifts off at 11:39 PM", text.body)
    }

    @Test
    fun `scrub to the next day reads as tomorrow`() {
        val next = Instant.parse("2026-11-30T04:15:00Z")
        val text = alertText(alert(AlertType.SCRUB, next, net), london, true, Locale.UK, net.minusSeconds(60))
        assertEquals("USSF-380 scrubbed", text.title)
        assertEquals("Next attempt tomorrow at 04:15", text.body)
    }

    @Test
    fun `new date gives both dates`() {
        val later = Instant.parse("2026-12-07T18:00:00Z")
        val text = alertText(alert(AlertType.NEW_DATE, later, net), london, true, Locale.UK, Instant.parse("2026-11-28T12:00:00Z"))
        assertEquals("USSF-380 has a new date", text.title)
        assertEquals("Now Mon 7 Dec at 18:00, was tomorrow at 04:39", text.body)
    }

    @Test
    fun `today and tomorrow follow the phone's zone, not UTC`() {
        // 04:39 UTC on the 29th is still the 28th in New York.
        val text = alertText(alert(AlertType.SCRUB, net, net), newYork, true, Locale.US, Instant.parse("2026-11-28T20:00:00Z"))
        assertEquals("Next attempt today at 23:39", text.body)
    }
}
