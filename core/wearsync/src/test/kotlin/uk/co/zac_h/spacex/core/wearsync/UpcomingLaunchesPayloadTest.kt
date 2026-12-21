package uk.co.zac_h.spacex.core.wearsync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.LaunchStatus
import uk.co.zac_h.spacex.core.model.Pad
import java.time.Instant

class UpcomingLaunchesPayloadTest {

    private fun launch(
        id: String,
        net: Instant? = Instant.parse("2026-11-29T04:39:00Z"),
    ) = Launch(
        id = id,
        name = "Crew-12",
        net = net,
        netPrecision = null,
        windowStart = null,
        windowEnd = null,
        weatherProbability = null,
        weatherConcerns = null,
        status = LaunchStatus(
            id = 1,
            name = "Go for Launch",
            abbreviation = "Go",
            description = null,
        ),
        rocket = "Falcon 9",
        missionPatchUrl = null,
        imageUrl = null,
        pad = Pad(name = "Space Launch Complex 40", mapImageUrl = null, mapUrl = null),
        mission = null,
        failReason = null,
        webcasts = emptyList(),
        webcastLive = true,
        firstStages = emptyList(),
        crew = emptyList(),
        timeline = emptyList(),
        lastUpdated = null,
    )

    @Test
    fun `keeps only what the watch shows`() {
        val payload = UpcomingLaunchesPayload.from(listOf(launch("a")), sentAtEpochMillis = 42)

        assertEquals(42, payload.sentAtEpochMillis)
        assertEquals(
            WearLaunch(
                id = "a",
                name = "Crew-12",
                netEpochMillis = Instant.parse("2026-11-29T04:39:00Z").toEpochMilli(),
                status = "Go",
                rocket = "Falcon 9",
                pad = "Space Launch Complex 40",
                webcastLive = true,
            ),
            payload.launches.single(),
        )
    }

    @Test
    fun `sends at most the first twenty, in order`() {
        val launches = (1..30).map { launch("l$it") }

        val sent = UpcomingLaunchesPayload.from(launches, sentAtEpochMillis = 0).launches

        assertEquals(UpcomingLaunchesItem.MAX_LAUNCHES, sent.size)
        assertEquals((1..20).map { "l$it" }, sent.map { it.id })
    }

    @Test
    fun `round trips through bytes, including missing times`() {
        val payload = UpcomingLaunchesPayload.from(
            listOf(launch("a"), launch("b", net = null)),
            sentAtEpochMillis = 1_000,
        )

        assertEquals(payload, UpcomingLaunchesPayload.decode(payload.encode()))
    }

    @Test
    fun `reads a payload with fields it doesn't know`() {
        val bytes = """
            {"sentAtEpochMillis": 5, "launches": [{"id": "a", "name": "X", "orbit": "LEO"}], "v": 2}
        """.trimIndent().encodeToByteArray()

        val payload = UpcomingLaunchesPayload.decode(bytes)

        assertEquals(WearLaunch(id = "a", name = "X"), payload?.launches?.single())
    }

    @Test
    fun `garbage decodes to null`() {
        assertNull(UpcomingLaunchesPayload.decode("not json".encodeToByteArray()))
    }
}
