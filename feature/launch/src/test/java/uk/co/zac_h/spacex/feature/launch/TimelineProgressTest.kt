package uk.co.zac_h.spacex.feature.launch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class TimelineProgressTest {

    private val liftoff = Instant.parse("2026-12-01T00:00:00Z").toEpochMilli()

    private val timeline = listOf(
        event("GO for Prop Load", Duration.ofMinutes(-38)),
        event("Liftoff", Duration.ZERO),
        event("MECO", Duration.ofSeconds(148)),
    )

    @Test
    fun `no event is current before the first one`() {
        assertNull(currentTimelineIndex(timeline, liftoff, at(Duration.ofMinutes(-39))))
    }

    @Test
    fun `an event is current from its own time until the next one`() {
        assertEquals(0, currentTimelineIndex(timeline, liftoff, at(Duration.ofMinutes(-38))))
        assertEquals(0, currentTimelineIndex(timeline, liftoff, at(Duration.ofSeconds(-1))))
        assertEquals(1, currentTimelineIndex(timeline, liftoff, at(Duration.ZERO)))
        assertEquals(1, currentTimelineIndex(timeline, liftoff, at(Duration.ofSeconds(147))))
    }

    @Test
    fun `the last event stays current after it`() {
        assertEquals(2, currentTimelineIndex(timeline, liftoff, at(Duration.ofHours(1))))
    }

    @Test
    fun `no event is current without a launch time or events`() {
        assertNull(currentTimelineIndex(timeline, null, liftoff))
        assertNull(currentTimelineIndex(emptyList(), liftoff, liftoff))
    }

    private fun at(fromLiftoff: Duration): Long = liftoff + fromLiftoff.toMillis()

    private fun event(
        name: String,
        relativeTime: Duration,
    ) = TimelineItem(name, null, formatRelativeTime(relativeTime), relativeTime)
}
