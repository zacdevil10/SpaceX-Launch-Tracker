package uk.co.zac_h.spacex.core.testing

import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.LaunchStatus
import java.time.Instant

/** A launch with only the fields a test cares about filled in. Status 1 is "Go", so upcoming. */
fun testLaunch(
    id: String = "launch-1",
    name: String = "Starlink Group 17-1",
    net: Instant? = Instant.parse("2026-12-01T12:00:00Z"),
    statusId: Int = 1,
) = Launch(
    id = id,
    name = name,
    net = net,
    netPrecision = null,
    windowStart = null,
    windowEnd = null,
    weatherProbability = null,
    weatherConcerns = null,
    status = LaunchStatus(id = statusId, name = null, abbreviation = null, description = null),
    rocket = "Falcon 9",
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
