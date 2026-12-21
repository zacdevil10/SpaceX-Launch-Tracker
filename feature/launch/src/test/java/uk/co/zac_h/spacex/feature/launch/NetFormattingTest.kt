package uk.co.zac_h.spacex.feature.launch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uk.co.zac_h.spacex.core.model.NetPrecision
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class NetFormattingTest {

    private val net = Instant.parse("2026-12-01T00:00:00Z")
    private val newYork = ZoneId.of("America/New_York")

    @Test
    fun `an exact net shows the time in the local zone`() {
        assertEquals("30 Nov 26 - 19:00", formatNet(net, NetPrecision.MINUTE, newYork))
        assertEquals("01 Dec 26 - 00:00", formatNet(net, null, ZoneOffset.UTC))
    }

    @Test
    fun `a coarse net is read in UTC so it stays in its own month`() {
        assertEquals("01 Dec 26", formatNet(net, NetPrecision.DAY, newYork))
        assertEquals("Dec 2026", formatNet(net, NetPrecision.MONTH, newYork))
        assertEquals("01 Dec 26 (morning)", formatNet(net, NetPrecision.MORNING, newYork))
    }

    @Test
    fun `quarters, halves, years and decades`() {
        assertEquals("Q4 2026", formatNet(net, NetPrecision.QUARTER_4))
        assertEquals("H2 2026", formatNet(net, NetPrecision.HALF_2))
        assertEquals("2026", formatNet(net, NetPrecision.YEAR))
        assertEquals("FY 2026", formatNet(net, NetPrecision.FISCAL_YEAR))
        assertEquals("2020s", formatNet(net, NetPrecision.DECADE))
    }

    @Test
    fun `a week starts on its Monday`() {
        // 3 Dec 2026 is a Thursday.
        assertEquals(
            "Week of 30 Nov 26",
            formatNet(Instant.parse("2026-12-03T00:00:00Z"), NetPrecision.WEEK),
        )
    }

    @Test
    fun `search coverage names the month of the oldest stored launch`() {
        assertEquals("December 2026", formatSearchCoverage(net, ZoneOffset.UTC))
        assertEquals("November 2026", formatSearchCoverage(net, newYork))
    }

    @Test
    fun `relative times read like a countdown clock`() {
        assertEquals("T-38:00", formatRelativeTime(Duration.ofMinutes(-38)))
        assertEquals("T+2:28", formatRelativeTime(Duration.parse("PT2M28S")))
        assertEquals("T+0:00", formatRelativeTime(Duration.ZERO))
        assertEquals("T-1:05:00", formatRelativeTime(Duration.parse("-PT1H5M")))
    }

    @Test
    fun `a window shows its times, with dates when it crosses midnight`() {
        val start = Instant.parse("2026-11-29T04:39:00Z").toEpochMilli()
        val end = Instant.parse("2026-11-29T08:39:00Z").toEpochMilli()
        assertEquals("04:39 - 08:39", formatWindow(start, end, ZoneOffset.UTC))
        assertEquals("28 Nov 23:39 - 29 Nov 03:39", formatWindow(start, end, newYork))
        assertNull(formatWindow(start, start, ZoneOffset.UTC))
    }
}
