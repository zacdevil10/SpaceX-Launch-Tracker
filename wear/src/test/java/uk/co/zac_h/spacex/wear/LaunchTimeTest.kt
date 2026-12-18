package uk.co.zac_h.spacex.wear

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

class LaunchTimeTest {

    private val now = Instant.parse("2026-11-28T12:00:00Z").toEpochMilli()

    private fun inFuture(seconds: Long) = now + seconds * 1000

    @Test
    fun `shows days and hours when more than a day away`() {
        assertEquals("T-2d 4h", countdown(inFuture((2 * 24 + 4) * 3600L + 59 * 60), now))
    }

    @Test
    fun `shows hours and minutes within a day`() {
        assertEquals("T-3h 12m", countdown(inFuture(3 * 3600L + 12 * 60 + 30), now))
    }

    @Test
    fun `shows minutes in the last hour, rounding up`() {
        assertEquals("T-45m", countdown(inFuture(45 * 60L), now))
        assertEquals("T-46m", countdown(inFuture(45 * 60L + 1), now))
        assertEquals("T-1m", countdown(inFuture(5), now))
    }

    @Test
    fun `is due once the time has passed`() {
        assertEquals("Due", countdown(now, now))
        assertEquals("Due", countdown(now - 60_000, now))
    }

    @Test
    fun `formats the time in the given zone`() {
        val net = Instant.parse("2026-11-29T04:39:00Z").toEpochMilli()

        assertEquals("Sun 29 Nov, 04:39", formatNet(net, ZoneId.of("Europe/London"), Locale.UK))
        assertEquals("Sat 28 Nov, 23:39", formatNet(net, ZoneId.of("America/New_York"), Locale.UK))
    }

    @Test
    fun `the next launch skips ones whose time has passed`() {
        val slipped = WearLaunch(id = "slipped", name = "A", netEpochMillis = now - 60_000)
        val next = WearLaunch(id = "next", name = "B", netEpochMillis = inFuture(3600))
        val later = WearLaunch(id = "later", name = "C", netEpochMillis = inFuture(7200))

        assertEquals(next, nextLaunch(listOf(slipped, next, later), now))
    }

    @Test
    fun `the next launch can have no time yet`() {
        val noTime = WearLaunch(id = "tbd", name = "A")

        assertEquals(noTime, nextLaunch(listOf(noTime), now))
    }

    @Test
    fun `falls back to a passed launch when nothing else is left`() {
        val slipped = WearLaunch(id = "slipped", name = "A", netEpochMillis = now - 60_000)

        assertEquals(slipped, nextLaunch(listOf(slipped), now))
        assertNull(nextLaunch(emptyList(), now))
    }

    @Test
    fun `formats the launch day and clock time for the tile`() {
        val net = Instant.parse("2026-11-29T04:39:00Z").toEpochMilli()
        assertEquals("Sun 29 Nov", formatLaunchDay(net, ZoneId.of("Europe/London"), Locale.UK))
        assertEquals("04:39", formatLaunchClock(net, ZoneId.of("Europe/London"), Locale.UK))
        assertEquals("23:39", formatLaunchClock(net, ZoneId.of("America/New_York"), Locale.UK))
    }

    @Test
    fun `tile stays fresh until a minute after the launch time`() {
        val inAnHour = WearLaunch(id = "a", name = "A", netEpochMillis = inFuture(3600))
        assertEquals(3_600_000L + 60_000L, tileFreshnessMillis(inAnHour, now))
        val justPassed = WearLaunch(id = "a", name = "A", netEpochMillis = now - 1)
        val noTime = WearLaunch(id = "a", name = "A", netEpochMillis = null)
        assertEquals(0L, tileFreshnessMillis(justPassed, now))
        assertEquals(0L, tileFreshnessMillis(noTime, now))
        assertEquals(0L, tileFreshnessMillis(null, now))
    }
}
