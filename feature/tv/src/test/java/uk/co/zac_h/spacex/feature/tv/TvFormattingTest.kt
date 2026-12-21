package uk.co.zac_h.spacex.feature.tv

import org.junit.Assert.assertEquals
import org.junit.Test
import uk.co.zac_h.spacex.core.model.NetPrecision
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class TvFormattingTest {

    private val net = Instant.parse("2026-11-29T04:39:00Z")

    @Test
    fun `counts down with days, then a clock`() {
        assertEquals(
            "T-1d 02:13:04",
            countdown(net, net.minusSeconds(86_400 + 2 * 3600 + 13 * 60 + 4)),
        )
        assertEquals("T-13:40:12", countdown(net, net.minusSeconds(13 * 3600 + 40 * 60 + 12)))
        assertEquals("T-00:00:09", countdown(net, net.minusSeconds(9)))
    }

    @Test
    fun `counts up once the time has passed`() {
        assertEquals("T+00:05:10", countdown(net, net.plusSeconds(5 * 60 + 10)))
        assertEquals("T+00:00:00", countdown(net, net))
        assertEquals("T-00:00:00", countdown(net, net.minusMillis(1)))
    }

    @Test
    fun `shows an exact time in the local zone`() {
        val london = ZoneId.of("Europe/London")
        assertEquals("Sun 29 Nov, 04:39", launchTime(net, null, london, Locale.UK))
        assertEquals("Sun 29 Nov, 04:39", launchTime(net, NetPrecision.MINUTE, london, Locale.UK))
        assertEquals(
            "Sat 28 Nov, 23:39",
            launchTime(net, NetPrecision.SECOND, ZoneId.of("America/New_York"), Locale.UK),
        )
    }

    @Test
    fun `reads coarse dates in UTC`() {
        val midnight = Instant.parse("2026-12-01T00:00:00Z")
        val newYork = ZoneId.of("America/New_York")
        assertEquals("December 2026", launchTime(midnight, NetPrecision.MONTH, newYork, Locale.UK))
        assertEquals("Tue 1 Dec", launchTime(midnight, NetPrecision.DAY, newYork, Locale.UK))
        assertEquals("Q4 2026", launchTime(midnight, NetPrecision.QUARTER_4, newYork, Locale.UK))
        assertEquals("2020s", launchTime(midnight, NetPrecision.DECADE, newYork, Locale.UK))
    }
}
