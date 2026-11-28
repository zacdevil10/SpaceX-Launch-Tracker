package uk.co.zac_h.spacex.core.model

import java.time.Duration
import java.time.Instant

/**
 * One launch, upcoming or previous. Values are as Launch Library gives them, not formatted for
 * display: each form factor formats dates, units and titles in its own UI.
 */
data class Launch(
    val id: String,
    /** The mission name, or the launch name when there is no mission. */
    val name: String,
    /** No earlier than: the launch time, or null if Launch Library has none. */
    val net: Instant?,
    /** How exact [net] is. Null when Launch Library doesn't say, which is treated as exact. */
    val netPrecision: NetPrecision?,
    /** The launch window, when [net] is exact. Start and end are equal for an instantaneous window. */
    val windowStart: Instant?,
    val windowEnd: Instant?,
    /** Percent chance of weather that allows launch, or null if no forecast has been published. */
    val weatherProbability: Int?,
    /** The forecast's concerns, such as "Cumulus Clouds, Flight Through Precipitation". */
    val weatherConcerns: String?,
    val status: LaunchStatus,
    /** The rocket's configuration name, such as "Falcon 9". */
    val rocket: String?,
    val missionPatchUrl: String?,
    val imageUrl: String?,
    val pad: Pad?,
    val mission: Mission?,
    val failReason: String?,
    val webcasts: List<Webcast>,
    val webcastLive: Boolean,
    val firstStages: List<FirstStage>,
    val crew: List<CrewMember>,
    /** Notes Launch Library's editors post as the launch approaches, newest first. */
    val updates: List<LaunchUpdate>,
    /** Planned events relative to T-0, in order, such as prop load or MECO. */
    val timeline: List<TimelineEvent>,
    /** When Launch Library last changed this launch. */
    val lastUpdated: Instant?,
) {
    val isUpcoming: Boolean get() = status.isUpcoming

    /** True when [net] is a real launch time rather than a placeholder for a day, month or more. */
    val hasExactNet: Boolean get() = netPrecision?.isExact ?: true
}

data class LaunchStatus(
    val id: Int?,
    val name: String?,
    val abbreviation: String?,
    val description: String?,
) {
    /** Go, TBD, hold, in flight or TBC: still to happen, or happening now. */
    val isUpcoming: Boolean get() = id in UPCOMING_IDS

    private companion object {
        val UPCOMING_IDS = setOf(1, 2, 5, 6, 8)
    }
}

data class Pad(
    val name: String?,
    val mapImageUrl: String?,
    val mapUrl: String?,
)

data class Mission(
    val name: String?,
    val description: String?,
    val type: String?,
    val orbit: String?,
)

/** A video link for a launch, usually a YouTube or X stream. */
data class Webcast(
    val url: String,
    val title: String?,
    /** The kind of video, such as "Official Webcast". */
    val type: String?,
    val description: String?,
    val imageUrl: String?,
    /** The site's own name, if Launch Library has one. */
    val source: String?,
    /** Lower is better; Launch Library ranks duplicates of the same stream by this. */
    val priority: Int?,
)

data class FirstStage(
    val id: Int,
    val serial: String?,
    val type: CoreType,
    val reused: Boolean,
    /** Flights this booster had flown, including this one. */
    val totalFlights: Int?,
    val launcherDetails: String?,
    val landing: Landing?,
    val previousFlight: String?,
    /** Time since this booster's previous flight. */
    val turnAroundTime: Duration?,
)

data class Landing(
    val attempt: Boolean,
    val description: String?,
    /** Short landing type, such as "ASDS" or "RTLS". */
    val type: String?,
    /** Short landing location, such as "OCISLY". */
    val location: String?,
    val locationName: String?,
)

data class CrewMember(
    val id: Int,
    val role: String?,
    val astronaut: Astronaut,
)

/** A note from Launch Library's editors, such as "Static fire complete". */
data class LaunchUpdate(
    val id: Int,
    val comment: String,
    val author: String?,
    val infoUrl: String?,
    val createdOn: Instant?,
)

/** One step of a launch's countdown or flight, such as "MECO" at T+2:28. */
data class TimelineEvent(
    /** Short name, such as "MECO". */
    val name: String,
    val description: String?,
    /** Time from T-0: negative before liftoff. */
    val relativeTime: Duration,
)
