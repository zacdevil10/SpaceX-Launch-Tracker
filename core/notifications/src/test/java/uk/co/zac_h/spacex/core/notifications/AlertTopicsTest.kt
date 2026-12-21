package uk.co.zac_h.spacex.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.co.zac_h.spacex.core.model.AlertPreferences

class AlertTopicsTest {

    @Test
    fun `each setting maps to its topic`() {
        assertEquals(emptySet<String>(), AlertTopics.wanted(AlertPreferences(), ""))
        assertEquals(setOf("all-t1h"), AlertTopics.wanted(AlertPreferences(reminders = true), ""))
        assertEquals(setOf("all-changes"), AlertTopics.wanted(AlertPreferences(changes = true), ""))
        assertEquals(
            setOf("all-t1h", "all-changes"),
            AlertTopics.wanted(AlertPreferences(true, true), ""),
        )
    }

    @Test
    fun `dev builds only ever get staging topics`() {
        val topics = AlertTopics.wanted(AlertPreferences(true, true), AlertTopics.STAGING_PREFIX)
        assertEquals(setOf("staging-all-t1h", "staging-all-changes"), topics)
        assertTrue(topics.none { it == AlertTopics.REMINDERS || it == AlertTopics.CHANGES })
    }

    @Test
    fun `changes are the difference between subscribed and wanted`() {
        val changes = TopicChanges.between(subscribed = setOf("a", "b"), wanted = setOf("b", "c"))
        assertEquals(setOf("c"), changes.subscribe)
        assertEquals(setOf("a"), changes.unsubscribe)
        assertTrue(TopicChanges.between(setOf("a"), setOf("a")).isEmpty)
    }
}
