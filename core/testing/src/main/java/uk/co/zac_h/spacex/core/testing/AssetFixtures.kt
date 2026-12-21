package uk.co.zac_h.spacex.core.testing

import uk.co.zac_h.spacex.core.model.Astronaut
import uk.co.zac_h.spacex.core.model.CrewStatus
import uk.co.zac_h.spacex.core.model.Launcher
import uk.co.zac_h.spacex.core.model.Rocket
import uk.co.zac_h.spacex.core.model.RocketFamily
import uk.co.zac_h.spacex.core.model.RocketType
import uk.co.zac_h.spacex.core.model.Spacecraft
import uk.co.zac_h.spacex.core.model.SpacecraftConfiguration
import java.time.LocalDate

/** A rocket with only the fields a test cares about filled in. */
fun testRocket(
    id: Int = 1,
    name: String = "Falcon 9 Block 5",
    type: RocketType? = RocketType.FALCON_NINE,
    family: RocketFamily = RocketFamily.FALCON,
    maidenFlight: LocalDate? = LocalDate.parse("2018-05-11"),
) = Rocket(
    id = id,
    name = name,
    fullName = name,
    type = type,
    family = family,
    description = null,
    imageUrl = null,
    maxStages = null,
    length = null,
    diameter = null,
    maidenFlight = maidenFlight,
    launchMass = null,
    leoCapacity = null,
    gtoCapacity = null,
    takeoffThrust = null,
    consecutiveSuccessfulLaunches = null,
    successfulLaunches = null,
    failedLaunches = null,
    pendingLaunches = null,
)

/** A spacecraft design with only the fields a test cares about filled in. */
fun testSpacecraftConfiguration(
    id: Int = 1,
    name: String = "Crew Dragon",
    maidenFlight: LocalDate? = LocalDate.parse("2019-03-02"),
) = SpacecraftConfiguration(
    id = id,
    name = name,
    inUse = true,
    capability = null,
    history = null,
    details = null,
    maidenFlight = maidenFlight,
    height = null,
    diameter = null,
    humanRated = null,
    crewCapacity = null,
    payloadCapacity = null,
    flightLife = null,
    imageUrl = null,
    wikiUrl = null,
    infoUrl = null,
)

/** A booster with only the fields a test cares about filled in. */
fun testLauncher(
    id: Int = 1,
    serial: String = "B1062",
) = Launcher(
    id = id,
    serial = serial,
    status = "active",
    details = null,
    configuration = "Falcon 9 Block 5",
    imageUrl = null,
    flights = null,
    firstLaunch = null,
    lastLaunch = null,
)

/** A spacecraft with only the fields a test cares about filled in. */
fun testSpacecraft(
    id: Int = 1,
    name: String = "Dragon C206 Endeavour",
) = Spacecraft(
    id = id,
    name = name,
    serial = null,
    status = "active",
    description = null,
    configuration = "Crew Dragon",
    imageUrl = null,
)

/** An astronaut with only the fields a test cares about filled in. */
fun testAstronaut(
    id: Int = 1,
    name: String = "Bob Behnken",
) = Astronaut(
    id = id,
    name = name,
    status = CrewStatus.ACTIVE,
    agency = "NASA",
    nationalities = emptyList(),
    bio = null,
    imageUrl = null,
    firstFlight = null,
)
