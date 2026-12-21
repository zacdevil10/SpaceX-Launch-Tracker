package uk.co.zac_h.spacex.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TooManyRequestsExceptionTest {

    @Test
    fun `counts down the wait in whole seconds, rounding up`() {
        var now = 1_000_000L
        val exception = TooManyRequestsException(time = 60, clock = { now })

        assertEquals(60L, exception.secondsRemaining())
        now += 30_500
        assertEquals(30L, exception.secondsRemaining())
        now += 60_000
        assertEquals(0L, exception.secondsRemaining())
    }

    @Test
    fun `an unknown wait has no countdown`() {
        assertNull(TooManyRequestsException().secondsRemaining())
    }
}
