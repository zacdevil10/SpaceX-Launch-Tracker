package uk.co.zac_h.spacex.feature.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.LaunchStatus
import uk.co.zac_h.spacex.core.model.NetPrecision
import uk.co.zac_h.spacex.core.model.Pad
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class NextLaunchWidgetStateTest {

    private val net = Instant.parse("2026-12-03T14:20:00Z")
    private val london = ZoneId.of("Europe/London")

    private fun launch(
        id: String = "a",
        net: Instant? = this.net,
        precision: NetPrecision? = NetPrecision.MINUTE,
        status: String? = "Go for Launch"
    ) = Launch(
        id = id,
        name = "Starlink Group 10-12",
        net = net,
        netPrecision = precision,
        windowStart = null,
        windowEnd = null,
        weatherProbability = null,
        weatherConcerns = null,
        status = LaunchStatus(id = 1, name = status, abbreviation = null, description = null),
        rocket = "Falcon 9",
        missionPatchUrl = null,
        imageUrl = null,
        pad = Pad(name = "SLC-40", mapImageUrl = null, mapUrl = null),
        mission = null,
        failReason = null,
        webcasts = emptyList(),
        webcastLive = false,
        firstStages = emptyList(),
        crew = emptyList(),
        timeline = emptyList(),
        lastUpdated = null
    )

    private fun before(duration: Duration) = net.minus(duration).toEpochMilli()

    private fun stateAt(now: Long, launch: Launch = launch()) =
        nextLaunchWidgetState(listOf(launch), now, london) as NextLaunchWidgetState.NextLaunch

    @Test
    fun `nothing stored shows the empty state`() {
        assertEquals(NextLaunchWidgetState.NoLaunch, nextLaunchWidgetState(emptyList(), 0, london))
    }

    @Test
    fun `shows the first stored launch`() {
        val state = nextLaunchWidgetState(
            listOf(launch(id = "first"), launch(id = "second")),
            before(Duration.ofDays(3)),
            london
        ) as NextLaunchWidgetState.NextLaunch

        assertEquals("first", state.id)
        assertEquals("Starlink Group 10-12", state.name)
        assertEquals("Falcon 9", state.rocket)
        assertEquals("SLC-40", state.site)
        assertEquals("Thu 3 Dec, 14:20", state.date)
    }

    @Test
    fun `more than a day out shows days and hours`() {
        assertEquals(
            WidgetCountdown.Label("T-2d 4h"),
            stateAt(before(Duration.ofDays(2).plusHours(4).plusMinutes(30))).countdown
        )
        assertEquals(
            WidgetCountdown.Label("T-1d 0h"),
            stateAt(before(Duration.ofDays(1))).countdown
        )
    }

    @Test
    fun `within a day the system counts down to the launch time`() {
        assertEquals(
            WidgetCountdown.Ticking(net.toEpochMilli()),
            stateAt(before(Duration.ofDays(1).minusSeconds(1))).countdown
        )
        assertEquals(
            WidgetCountdown.Ticking(net.toEpochMilli()),
            stateAt(before(Duration.ofSeconds(1))).countdown
        )
    }

    @Test
    fun `from the launch time it shows the status`() {
        assertEquals(WidgetCountdown.Status("Go for Launch"), stateAt(net.toEpochMilli()).countdown)
        assertEquals(
            WidgetCountdown.Status(null),
            stateAt(net.plusSeconds(60).toEpochMilli(), launch(status = " ")).countdown
        )
    }

    @Test
    fun `a rough time has no countdown and reads as no earlier than`() {
        val month = stateAt(before(Duration.ofDays(3)), launch(precision = NetPrecision.MONTH))
        assertEquals(WidgetCountdown.None, month.countdown)
        assertEquals("NET Dec 2026", month.date)

        assertEquals("NET 3 Dec 2026", stateAt(0, launch(precision = NetPrecision.DAY)).date)
        assertEquals("NET 2026", stateAt(0, launch(precision = NetPrecision.QUARTER_4)).date)
    }

    @Test
    fun `a launch with no time says so`() {
        val state = stateAt(0, launch(net = null))

        assertEquals(WidgetCountdown.None, state.countdown)
        assertEquals("Date to be announced", state.date)
    }

    @Test
    fun `more than a day out the next redraw is just after the hour changes`() {
        val now = before(Duration.ofDays(2).plusHours(4).plusMinutes(30))

        assertEquals(
            Duration.ofMinutes(30).plusSeconds(1).toMillis(),
            nextRedrawDelayMillis(listOf(launch()), now)
        )
    }

    @Test
    fun `within a day the next redraw is at the launch time`() {
        assertEquals(
            Duration.ofHours(5).toMillis(),
            nextRedrawDelayMillis(listOf(launch()), before(Duration.ofHours(5)))
        )
    }

    @Test
    fun `no redraw is booked when only new data changes the text`() {
        assertNull(nextRedrawDelayMillis(emptyList(), 0))
        assertNull(nextRedrawDelayMillis(listOf(launch()), net.toEpochMilli()))
        assertNull(nextRedrawDelayMillis(listOf(launch(precision = NetPrecision.MONTH)), 0))
        assertNull(nextRedrawDelayMillis(listOf(launch(net = null)), 0))
    }
}
