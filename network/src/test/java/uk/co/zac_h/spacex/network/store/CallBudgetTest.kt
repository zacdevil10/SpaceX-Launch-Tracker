package uk.co.zac_h.spacex.network.store

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class CallBudgetTest {

    private var now = 0L
    private val budget = CallBudget { now }

    @Test
    fun `counts calls in the last hour`() {
        repeat(3) { budget.record() }

        assertEquals(12, budget.remaining())
    }

    @Test
    fun `calls older than an hour no longer count`() {
        repeat(3) { budget.record() }
        now += 30.minutes.inWholeMilliseconds
        budget.record()
        now += 30.minutes.inWholeMilliseconds

        assertEquals(14, budget.remaining())
        now += 1.hours.inWholeMilliseconds
        assertEquals(15, budget.remaining())
    }

    @Test
    fun `automatic refresh keeps the last calls for screens`() {
        repeat(CallBudget.LIMIT - CallBudget.RESERVED_FOR_SCREENS - 1) { budget.record() }
        assertTrue(budget.allowsAutomaticRefresh())

        budget.record()
        assertFalse(budget.allowsAutomaticRefresh())
    }

    @Test
    fun `no wait while enough calls are left`() {
        repeat(CallBudget.LIMIT - 3) { budget.record() }

        assertNull(budget.millisUntilRemaining(3))
    }

    @Test
    fun `the wait for more calls ends when the oldest ones turn an hour old`() {
        budget.record()
        now += 10.minutes.inWholeMilliseconds
        budget.record()
        now += 10.minutes.inWholeMilliseconds
        repeat(CallBudget.LIMIT - 2) { budget.record() }

        // None left. One comes back 40 minutes from now, a second 10 minutes after that.
        assertEquals(40.minutes.inWholeMilliseconds, budget.millisUntilRemaining(1))
        assertEquals(50.minutes.inWholeMilliseconds, budget.millisUntilRemaining(2))

        now += 40.minutes.inWholeMilliseconds
        assertNull(budget.millisUntilRemaining(1))
    }
}
