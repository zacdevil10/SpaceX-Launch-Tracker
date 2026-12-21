// Sample content is a list of times, counts and serials, which read best written out in place.
@file:Suppress("MagicNumber")

package uk.co.zac_h.spacex.core.testing

import uk.co.zac_h.spacex.core.model.Article
import uk.co.zac_h.spacex.core.model.CoreType
import uk.co.zac_h.spacex.core.model.FirstStage
import uk.co.zac_h.spacex.core.model.Landing
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.LaunchStatus
import uk.co.zac_h.spacex.core.model.Mission
import uk.co.zac_h.spacex.core.model.NetPrecision
import uk.co.zac_h.spacex.core.model.Pad
import uk.co.zac_h.spacex.core.model.TimelineEvent
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * The launches and articles the Play Store screenshots show.
 *
 * Times are relative to [now], so the screenshots always show launches still to come and
 * countdowns still running, whenever they are made. The phone, tablet and TV screenshots all
 * draw from here, so they show the same launches. The Wear screenshots keep their own copy, since
 * `:wear` doesn't depend on this module.
 */
class PlayStoreSamples(
    now: Instant = Instant.now(),
) {

    // Whole minutes, so launch times read like real ones.
    private val now: Instant = now.truncatedTo(ChronoUnit.MINUTES)

    /** Soonest first, as the app lists them. */
    val upcoming: List<Launch> = listOf(
        launch(
            id = "store-upcoming-1",
            name = "Starlink Group 12-7",
            net = this.now + Duration.ofHours(30).plusMinutes(42),
            status = GO,
            pad = "Space Launch Complex 40",
            mission = Mission(
                name = "Starlink Group 12-7",
                description = "A batch of 28 Starlink V2 Mini satellites for the low Earth orbit " +
                    "broadband constellation. The first stage will land on a droneship in the " +
                    "Atlantic Ocean.",
                type = "Communications",
                orbit = "Low Earth Orbit",
            ),
            weatherProbability = 90,
            weatherConcerns = "Cumulus Clouds",
            windowLength = Duration.ofHours(4),
            booster = booster(id = 1, serial = "B1080", flights = 23, landing = "ASOG"),
            timeline = TIMELINE,
        ),
        launch(
            id = "store-upcoming-2",
            name = "Transporter-16",
            net = this.now + Duration.ofDays(4).plusHours(5),
            status = GO,
            pad = "Space Launch Complex 4E",
            mission = Mission(
                name = "Transporter-16",
                description = "A dedicated rideshare mission carrying dozens of small satellites " +
                    "to sun-synchronous orbit.",
                type = "Dedicated Rideshare",
                orbit = "Sun-Synchronous Orbit",
            ),
            booster = booster(id = 2, serial = "B1071", flights = 30, landing = "LZ-4"),
        ),
        launch(
            id = "store-upcoming-3",
            name = "Starlink Group 11-20",
            net = this.now + Duration.ofDays(6).plusHours(14),
            status = TBC,
            pad = "Space Launch Complex 4E",
            mission = Mission(
                name = "Starlink Group 11-20",
                description = "A batch of Starlink V2 Mini satellites for the low Earth orbit " +
                    "broadband constellation.",
                type = "Communications",
                orbit = "Low Earth Orbit",
            ),
            booster = booster(id = 3, serial = "B1082", flights = 16, landing = "OCISLY"),
        ),
        launch(
            id = "store-upcoming-4",
            name = "CRS-34",
            net = this.now + Duration.ofDays(12).plusHours(3),
            status = TBC,
            pad = "Launch Complex 39A",
            mission = Mission(
                name = "CRS-34",
                description = "A Cargo Dragon resupply mission to the International Space " +
                    "Station.",
                type = "Resupply",
                orbit = "Low Earth Orbit",
            ),
            booster = booster(id = 4, serial = "B1092", flights = 7, landing = "LZ-40"),
        ),
        launch(
            id = "store-upcoming-5",
            name = "Starship Flight 12",
            net = this.now + Duration.ofDays(40),
            status = TBD,
            precision = NetPrecision.MONTH,
            rocket = "Starship",
            pad = "Orbital Launch Mount B",
            mission = Mission(
                name = "Starship Flight 12",
                description = "A suborbital test flight of Starship and its Super Heavy booster.",
                type = "Test Flight",
                orbit = "Suborbital",
            ),
        ),
    )

    /** Latest first, as the app lists them. */
    val previous: List<Launch> = listOf(
        previousLaunch("store-previous-1", "Starlink Group 10-30", hoursAgo = 19, "SLC-40").copy(
            mission = Mission(
                name = "Starlink Group 10-30",
                description = "A batch of 28 Starlink V2 Mini satellites for the low Earth orbit " +
                    "broadband constellation.",
                type = "Communications",
                orbit = "Low Earth Orbit",
            ),
        ),
        previousLaunch("store-previous-2", "SES O3b mPOWER 11 & 12", hoursAgo = 70, "LC-39A"),
        previousLaunch("store-previous-3", "Bandwagon-5", hoursAgo = 141, "SLC-40"),
        previousLaunch("store-previous-4", "Starlink Group 6-90", hoursAgo = 196, "SLC-40"),
        previousLaunch("store-previous-5", "Starlink Group 17-4", hoursAgo = 238, "SLC-4E"),
        previousLaunch("store-previous-6", "NROL-145", hoursAgo = 309, "SLC-4E"),
    )

    /** Newest first, with no images, since none are bundled with the app. */
    val articles: List<Article> = listOf(
        article(1, "Falcon 9 booster flies for a record time", Duration.ofHours(2)),
        article(2, "Starship stacks for its next flight test", Duration.ofHours(5)),
        article(3, "Rideshare mission carries small satellites to orbit", Duration.ofHours(9)),
        article(4, "Cargo Dragon heads back to the space station", Duration.ofHours(20)),
        article(5, "Starlink launches continue from both coasts", Duration.ofDays(1)),
        article(6, "What to watch for in this week's launches", Duration.ofDays(2)),
    )

    private fun previousLaunch(
        id: String,
        name: String,
        hoursAgo: Long,
        pad: String,
    ) = launch(
        id = id,
        name = name,
        net = now - Duration.ofHours(hoursAgo).plusMinutes(hoursAgo % 47),
        status = SUCCESS,
        pad = pad,
        booster = booster(
            id = id.hashCode(),
            serial = "B10${70 + hoursAgo % 23}",
            flights = 5 + (hoursAgo % 19).toInt(),
            landing = if (hoursAgo % 2 == 0L) "ASOG" else "OCISLY",
        ),
    )

    private fun article(
        id: Int,
        title: String,
        age: Duration,
    ) = Article(
        id = id,
        title = title,
        url = "https://example.com/articles/$id",
        imageUrl = "",
        site = "Spaceflight News",
        summary = "",
        published = now - age,
        updated = null,
    )

    private companion object {
        val GO = LaunchStatus(1, "Go for Launch", "Go", "T-0 confirmed by official sources.")
        val TBD = LaunchStatus(
            2,
            "To Be Determined",
            "TBD",
            "Current date is a 'No Earlier Than' estimation.",
        )
        val TBC = LaunchStatus(8, "To Be Confirmed", "TBC", "Awaiting official confirmation.")
        val SUCCESS = LaunchStatus(
            3,
            "Launch Successful",
            "Success",
            "The launch vehicle successfully inserted its payload(s) into the target orbit(s).",
        )

        val TIMELINE = listOf(
            TimelineEvent("Prop load", "Rocket propellant loading begins", Duration.ofMinutes(-35)),
            TimelineEvent("Engine chill", "Engines chill before launch", Duration.ofMinutes(-7)),
            TimelineEvent("Liftoff", null, Duration.ZERO),
            TimelineEvent("Max Q", "Maximum aerodynamic pressure", Duration.ofSeconds(72)),
            TimelineEvent("MECO", "Main engine cutoff", Duration.ofSeconds(148)),
            TimelineEvent("Landing", "First stage landing", Duration.ofSeconds(510)),
        )

        fun booster(
            id: Int,
            serial: String,
            flights: Int,
            landing: String? = null,
        ) = FirstStage(
            id = id,
            serial = serial,
            type = CoreType.CORE,
            reused = flights > 1,
            totalFlights = flights,
            launcherDetails = null,
            landing = landing?.let {
                Landing(
                    attempt = true,
                    description = null,
                    type = if (it.startsWith("LZ")) "RTLS" else "ASDS",
                    location = it,
                    locationName = null,
                )
            },
            previousFlight = null,
            turnAroundTime = null,
        )

        fun launch(
            id: String,
            name: String,
            net: Instant,
            status: LaunchStatus,
            pad: String,
            mission: Mission? = null,
            precision: NetPrecision? = null,
            rocket: String = "Falcon 9",
            weatherProbability: Int? = null,
            weatherConcerns: String? = null,
            windowLength: Duration? = null,
            booster: FirstStage? = null,
            timeline: List<TimelineEvent> = emptyList(),
        ) = Launch(
            id = id,
            name = name,
            net = net,
            netPrecision = precision,
            windowStart = windowLength?.let { net },
            windowEnd = windowLength?.let { net + it },
            weatherProbability = weatherProbability,
            weatherConcerns = weatherConcerns,
            status = status,
            rocket = rocket,
            missionPatchUrl = null,
            imageUrl = null,
            pad = Pad(name = pad, mapImageUrl = null, mapUrl = null),
            mission = mission,
            failReason = null,
            webcasts = emptyList(),
            webcastLive = false,
            firstStages = listOfNotNull(booster),
            crew = emptyList(),
            timeline = timeline,
            lastUpdated = null,
        )
    }
}
