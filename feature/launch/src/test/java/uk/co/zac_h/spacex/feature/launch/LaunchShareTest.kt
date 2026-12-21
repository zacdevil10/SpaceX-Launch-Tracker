package uk.co.zac_h.spacex.feature.launch

import org.junit.Assert.assertEquals
import org.junit.Test
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.LaunchStatus
import uk.co.zac_h.spacex.core.model.NetPrecision
import java.time.Instant
import java.time.ZoneId

class LaunchShareTest {

    private val id = "9d576892-dc3c-4b2c-8b1e-4b9d3f0a2c11"
    private val link = "https://spacex.zac-h.co.uk/launch/$id"
    private val london = ZoneId.of("Europe/London")

    private fun launch(
        rocket: String? = "Falcon 9",
        net: Instant? = Instant.parse("2026-12-03T14:20:00Z"),
        precision: NetPrecision? = NetPrecision.MINUTE,
    ) = Launch(
        id = id,
        name = "Starlink Group 10-12",
        net = net,
        netPrecision = precision,
        windowStart = null,
        windowEnd = null,
        weatherProbability = null,
        weatherConcerns = null,
        status = LaunchStatus(id = 1, name = "Go", abbreviation = "Go", description = null),
        rocket = rocket,
        missionPatchUrl = null,
        imageUrl = null,
        pad = null,
        mission = null,
        failReason = null,
        webcasts = emptyList(),
        webcastLive = false,
        firstStages = emptyList(),
        crew = emptyList(),
        timeline = emptyList(),
        lastUpdated = null,
    )

    @Test
    fun `an exact time is shared with its zone`() {
        assertEquals(
            "Starlink Group 10-12 on Falcon 9, 3 Dec 2026 14:20 GMT\n$link",
            launchShareText(launch(), london),
        )
        assertEquals(
            "Starlink Group 10-12 on Falcon 9, 3 Dec 2026 09:20 EST\n$link",
            launchShareText(launch(), ZoneId.of("America/New_York")),
        )
    }

    @Test
    fun `a missing precision is treated as exact`() {
        assertEquals(
            "Starlink Group 10-12 on Falcon 9, 3 Dec 2026 14:20 GMT\n$link",
            launchShareText(launch(precision = null), london),
        )
    }

    @Test
    fun `a rough time is shared as no earlier than, without an hour`() {
        assertEquals(
            "Starlink Group 10-12 on Falcon 9, NET Dec 2026\n$link",
            launchShareText(launch(precision = NetPrecision.MONTH), london),
        )
        assertEquals(
            "Starlink Group 10-12 on Falcon 9, NET 03 Dec 26\n$link",
            launchShareText(launch(precision = NetPrecision.DAY), london),
        )
    }

    @Test
    fun `a launch with no rocket or time is shared by name`() {
        assertEquals(
            "Starlink Group 10-12\n$link",
            launchShareText(launch(rocket = null, net = null), london),
        )
        assertEquals(
            "Starlink Group 10-12, 3 Dec 2026 14:20 GMT\n$link",
            launchShareText(launch(rocket = " "), london),
        )
    }
}
