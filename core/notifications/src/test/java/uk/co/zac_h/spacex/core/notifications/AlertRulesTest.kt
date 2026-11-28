package uk.co.zac_h.spacex.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class AlertRulesTest {

    private val net = Instant.parse("2026-11-29T04:39:00Z")

    private fun alert(type: AlertType) = LaunchAlert(
        type = type,
        launchId = "b0d27def-0a88-44c3-a947-1fd5b8503e2c",
        name = "Falcon 9 Block 5 | USSF-380",
        net = net,
        oldNet = if (type.isChange) net.minusSeconds(86_400) else null,
        sentAt = net.minusSeconds(3_600),
    )

    @Test
    fun `a reminder is stale from launch time`() {
        assertFalse(AlertRules.isStale(alert(AlertType.REMINDER), net.minusSeconds(1)))
        assertTrue(AlertRules.isStale(alert(AlertType.REMINDER), net))
    }

    @Test
    fun `a change is never stale`() {
        assertFalse(AlertRules.isStale(alert(AlertType.SCRUB), net.plusSeconds(3_600)))
    }

    @Test
    fun `remembers a new key and refuses a repeat`() {
        assertEquals(listOf("a", "b"), AlertRules.remember(listOf("a"), "b"))
        assertNull(AlertRules.remember(listOf("a", "b"), "a"))
    }

    @Test
    fun `keeps only the most recent keys`() {
        val seen = (1..AlertRules.SEEN_LIMIT).map { "k$it" }
        val next = AlertRules.remember(seen, "new")!!
        assertEquals(AlertRules.SEEN_LIMIT, next.size)
        assertEquals("k2", next.first())
        assertEquals("new", next.last())
    }

    @Test
    fun `only a UUID opens a launch`() {
        assertTrue(AlertRules.isLaunchLibraryId("b0d27def-0a88-44c3-a947-1fd5b8503e2c"))
        assertFalse(AlertRules.isLaunchLibraryId("test-launch"))
    }

    @Test
    fun `staging topics carry the prefix`() {
        assertEquals(listOf("staging-all-t1h", "staging-all-changes"), AlertTopics.staging)
        assertTrue(AlertTopics.staging.none { it == AlertTopics.REMINDERS || it == AlertTopics.CHANGES })
    }
}
