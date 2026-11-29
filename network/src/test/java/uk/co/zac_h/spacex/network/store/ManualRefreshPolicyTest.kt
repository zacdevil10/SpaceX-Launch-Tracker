package uk.co.zac_h.spacex.network.store

import org.junit.Assert.assertEquals
import org.junit.Test
import uk.co.zac_h.spacex.network.store.ManualRefreshPolicy.Decision
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class ManualRefreshPolicyTest {

    private var now = 1_000_000L
    private val budget = CallBudget { now }
    private val policy = ManualRefreshPolicy(budget) { now }

    @Test
    fun `the first refresh is allowed`() {
        assertEquals(Decision.Allowed, policy.request())
    }

    @Test
    fun `a second refresh within the cooldown is ignored`() {
        policy.request()
        now += 29.seconds.inWholeMilliseconds

        assertEquals(Decision.CoolingDown, policy.request())

        now += 1.seconds.inWholeMilliseconds
        assertEquals(Decision.Allowed, policy.request())
    }

    @Test
    fun `an ignored refresh does not restart the cooldown`() {
        policy.request()
        now += 20.seconds.inWholeMilliseconds
        policy.request()
        now += 10.seconds.inWholeMilliseconds

        assertEquals(Decision.Allowed, policy.request())
    }

    @Test
    fun `the last calls of the hour are kept for opening screens`() {
        repeat(CallBudget.LIMIT - ManualRefreshPolicy.RESERVED_FOR_SCREENS - 1) { budget.record() }
        assertEquals(Decision.Allowed, policy.request())

        budget.record()
        now += 1.minutes.inWholeMilliseconds

        // The oldest call was made a minute ago, so it is counted for another 59 minutes.
        assertEquals(Decision.LowBudget(waitSeconds = 59 * 60), policy.request())
    }

    @Test
    fun `a refresh refused for the budget does not start the cooldown`() {
        repeat(CallBudget.LIMIT) { budget.record() }
        policy.request()

        now += 61.minutes.inWholeMilliseconds
        assertEquals(Decision.Allowed, policy.request())
    }
}
