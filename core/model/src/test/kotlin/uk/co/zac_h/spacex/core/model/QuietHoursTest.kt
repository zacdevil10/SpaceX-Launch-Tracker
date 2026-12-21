package uk.co.zac_h.spacex.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class QuietHoursTest {

    private val overnight = QuietHours(enabled = true)

    @Test
    fun `defaults to 11pm until 7am and off`() {
        val defaults = QuietHours()
        assertFalse(defaults.enabled)
        assertEquals(LocalTime.of(23, 0), defaults.start)
        assertEquals(LocalTime.of(7, 0), defaults.end)
    }

    @Test
    fun `off is never quiet`() {
        assertFalse(QuietHours(enabled = false).isQuietAt(LocalTime.of(2, 0)))
    }

    @Test
    fun `an overnight window covers both sides of midnight`() {
        assertTrue(overnight.isQuietAt(LocalTime.of(23, 0)))
        assertTrue(overnight.isQuietAt(LocalTime.of(23, 59, 59)))
        assertTrue(overnight.isQuietAt(LocalTime.MIDNIGHT))
        assertTrue(overnight.isQuietAt(LocalTime.of(6, 59)))
    }

    @Test
    fun `an overnight window stops at its end and is loud through the day`() {
        assertFalse(overnight.isQuietAt(LocalTime.of(7, 0)))
        assertFalse(overnight.isQuietAt(LocalTime.NOON))
        assertFalse(overnight.isQuietAt(LocalTime.of(22, 59)))
    }

    @Test
    fun `a daytime window covers only the hours between`() {
        val afternoon =
            QuietHours(enabled = true, startMinutes = 13 * 60, endMinutes = 14 * 60 + 30)
        assertFalse(afternoon.isQuietAt(LocalTime.of(12, 59)))
        assertTrue(afternoon.isQuietAt(LocalTime.of(13, 0)))
        assertTrue(afternoon.isQuietAt(LocalTime.of(14, 29)))
        assertFalse(afternoon.isQuietAt(LocalTime.of(14, 30)))
        assertFalse(afternoon.isQuietAt(LocalTime.of(2, 0)))
    }

    @Test
    fun `the same start and end is never quiet`() {
        val empty = QuietHours(enabled = true, startMinutes = 600, endMinutes = 600)
        assertFalse(empty.isQuietAt(LocalTime.of(10, 0)))
        assertFalse(empty.isQuietAt(LocalTime.of(3, 0)))
    }

    @Test
    fun `stored minutes outside a day are clamped`() {
        val odd = QuietHours(enabled = true, startMinutes = -5, endMinutes = 5000)
        assertEquals(LocalTime.MIDNIGHT, odd.start)
        assertEquals(LocalTime.of(23, 59), odd.end)
        assertTrue(odd.isQuietAt(LocalTime.NOON))
    }

    @Test
    fun `minutesOf turns a picked time into minutes`() {
        assertEquals(0, QuietHours.minutesOf(0, 0))
        assertEquals(23 * 60 + 15, QuietHours.minutesOf(23, 15))
    }
}
