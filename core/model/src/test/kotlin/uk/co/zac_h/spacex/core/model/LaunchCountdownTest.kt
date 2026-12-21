package uk.co.zac_h.spacex.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchCountdownTest {

    private val net = 1_795_927_140_000L

    private fun secondsBefore(seconds: Long) = LaunchCountdown.between(net, net - seconds * 1_000)

    private fun secondsAfter(seconds: Long) = LaunchCountdown.between(net, net + seconds * 1_000)

    @Test
    fun `splits the time left into days, hours, minutes and seconds`() {
        assertEquals(
            LaunchCountdown(reached = false, days = 1, hours = 2, minutes = 13, seconds = 4),
            secondsBefore(86_400 + 2 * 3_600 + 13 * 60 + 4),
        )
        assertEquals(
            LaunchCountdown(reached = false, days = 0, hours = 13, minutes = 40, seconds = 12),
            secondsBefore(13 * 3_600 + 40 * 60 + 12),
        )
        assertEquals(
            LaunchCountdown(reached = false, days = 0, hours = 0, minutes = 0, seconds = 9),
            secondsBefore(9),
        )
    }

    @Test
    fun `rolls each part over at its limit`() {
        assertEquals(
            LaunchCountdown(reached = false, days = 0, hours = 23, minutes = 59, seconds = 59),
            secondsBefore(86_400 - 1),
        )
        assertEquals(
            LaunchCountdown(reached = false, days = 1, hours = 0, minutes = 0, seconds = 0),
            secondsBefore(86_400),
        )
        assertEquals(
            LaunchCountdown(reached = false, days = 120, hours = 0, minutes = 1, seconds = 0),
            secondsBefore(120 * 86_400L + 60),
        )
    }

    @Test
    fun `drops a partial second`() {
        assertEquals(
            LaunchCountdown(reached = false, days = 0, hours = 0, minutes = 0, seconds = 1),
            LaunchCountdown.between(net, net - 1_999),
        )
        assertEquals(
            LaunchCountdown(reached = false, days = 0, hours = 0, minutes = 0, seconds = 0),
            LaunchCountdown.between(net, net - 1),
        )
        assertEquals(
            LaunchCountdown(reached = true, days = 0, hours = 0, minutes = 0, seconds = 0),
            LaunchCountdown.between(net, net + 999),
        )
    }

    @Test
    fun `is reached from the launch time onwards`() {
        assertEquals(
            LaunchCountdown(reached = true, days = 0, hours = 0, minutes = 0, seconds = 0),
            LaunchCountdown.between(net, net),
        )
        assertEquals(
            LaunchCountdown(reached = true, days = 0, hours = 0, minutes = 5, seconds = 10),
            secondsAfter(5 * 60 + 10),
        )
        assertEquals(
            LaunchCountdown(reached = true, days = 2, hours = 3, minutes = 0, seconds = 0),
            secondsAfter(2 * 86_400 + 3 * 3_600),
        )
    }
}
