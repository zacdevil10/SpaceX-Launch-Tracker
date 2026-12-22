package uk.co.zac_h.spacex.feature.launch

import androidx.core.net.toUri
import uk.co.zac_h.spacex.core.common.Header
import uk.co.zac_h.spacex.core.common.ListItem
import uk.co.zac_h.spacex.core.common.utils.formatCrewDate
import uk.co.zac_h.spacex.core.common.utils.orUnknown
import uk.co.zac_h.spacex.core.model.CoreType
import uk.co.zac_h.spacex.core.model.CrewMember
import uk.co.zac_h.spacex.core.model.CrewStatus
import uk.co.zac_h.spacex.core.model.FirstStage
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.TimelineEvent
import uk.co.zac_h.spacex.core.model.Webcast
import java.time.Duration
import java.util.Locale

data class LaunchItem(
    val id: String,
    val upcoming: Boolean,
    val missionPatch: String?,
    val missionName: String,
    val rocket: String?,
    val launchDate: String?,
    val launchDateUnix: Long?,
    val launchLocation: String?,
    val launchLocationMap: String?,
    val launchLocationMapUrl: String?,
    val status: Status,
    val failReason: String?,
    val description: String?,
    val type: String?,
    val orbit: String?,
    val webcast: List<VideoItem>?,
    val webcastLive: Boolean,
    val firstStage: List<FirstStageItem>?,
    val crew: List<CrewItem>?,
    /**
     * False when [launchDate] is a placeholder, such as a month, so there is no time to count down
     * to.
     */
    val exactNet: Boolean = true,
    /** Launch window in epoch millis, only when [exactNet]. */
    val windowStart: Long? = null,
    val windowEnd: Long? = null,
    /** Percent chance of favourable weather. */
    val weatherProbability: Int? = null,
    val weatherConcerns: String? = null,
    val timeline: List<TimelineItem> = emptyList(),
) : ListItem {

    constructor(
        launch: Launch,
    ) : this(
        id = launch.id,
        upcoming = launch.isUpcoming,
        missionPatch = launch.missionPatchUrl,
        missionName = launch.name,
        rocket = launch.rocket,
        launchDate = launch.net?.let { formatNet(it, launch.netPrecision) },
        launchDateUnix = launch.net?.toEpochMilli(),
        launchLocation = launch.pad?.name,
        launchLocationMap = launch.pad?.mapImageUrl,
        launchLocationMapUrl = launch.pad?.mapUrl,
        status = Status(launch.status.id, launch.status.name, launch.status.description),
        failReason = launch.failReason,
        description = launch.mission?.description,
        type = launch.mission?.type,
        orbit = launch.mission?.orbit,
        webcast = launch.webcasts
            .groupBy { it.title }.values
            .map { videos -> videos.minBy { it.priority ?: Int.MAX_VALUE } }
            .map { VideoItem(launch.name, launch.imageUrl, it) }
            .ifEmpty { null },
        webcastLive = launch.webcastLive,
        firstStage = launch.firstStages.map { FirstStageItem(it) }.ifEmpty { null },
        crew = launch.crew.map { CrewItem(it) }.ifEmpty { null },
        exactNet = launch.hasExactNet,
        windowStart = launch.windowStart?.toEpochMilli()?.takeIf { launch.hasExactNet },
        windowEnd = launch.windowEnd?.toEpochMilli()?.takeIf { launch.hasExactNet },
        weatherProbability = launch.weatherProbability,
        weatherConcerns = launch.weatherConcerns,
        timeline = launch.timeline.map { TimelineItem(it) },
    )

    data class Status(
        val type: Int?,
        val name: String?,
        val description: String?,
    )

    val cores: List<ListItem>
        get() = firstStage?.let { firstStageList ->
            if (firstStageList.size > 1) {
                firstStageList.groupBy { firstStageItem ->
                    firstStageItem.type
                }.flatMap { firstStageItem ->
                    listOf(Header(firstStageItem.key.type)) + firstStageItem.value
                }
            } else {
                firstStageList
            }
        } ?: emptyList()
}

data class FirstStageItem(
    val id: String,
    val serial: String,
    val type: CoreType,
    val reused: Boolean,
    val totalFlights: Int?,
    val landingAttempt: Boolean,
    val launcherDetails: String?,
    val landingDetails: String?,
    val landingType: String?,
    val landingLocation: String?,
    val landingLocationFull: String?,
    val previousFlight: String?,
    val turnAroundTimeDays: Int?,
) : ListItem {

    constructor(
        stage: FirstStage,
    ) : this(
        id = stage.id.toString(),
        serial = stage.serial.orUnknown(),
        type = stage.type,
        reused = stage.reused,
        totalFlights = stage.totalFlights,
        landingAttempt = stage.landing?.attempt ?: false,
        launcherDetails = stage.launcherDetails,
        landingDetails = stage.landing?.description,
        landingType = stage.landing?.type,
        landingLocation = stage.landing?.location,
        landingLocationFull = stage.landing?.locationName,
        previousFlight = stage.previousFlight,
        turnAroundTimeDays = stage.turnAroundTime?.toDays()?.toInt()?.takeUnless {
            it == 0 && (stage.totalFlights ?: 0) < 2
        },
    )
}

data class CrewItem(
    val id: String,
    val name: String?,
    val status: CrewStatus,
    val agency: String?,
    val bio: String?,
    val image: String?,
    val role: String?,
    val firstFlight: String?,
) : ListItem {

    constructor(
        member: CrewMember,
    ) : this(
        id = member.id.toString(),
        name = member.astronaut.name,
        status = member.astronaut.status,
        agency = member.astronaut.agency,
        bio = member.astronaut.bio,
        image = member.astronaut.imageUrl,
        role = member.role,
        firstFlight = member.astronaut.firstFlight?.toString()?.formatCrewDate(),
    )
}

data class VideoItem(
    val title: String?,
    val description: String?,
    val imageUrl: String?,
    val url: String,
    val source: String?,
) : ListItem {

    constructor(
        missionName: String,
        image: String?,
        webcast: Webcast,
    ) : this(
        title = if (webcast.type != null) {
            "${if (webcast.title.isNullOrEmpty()) missionName else webcast.title} - ${webcast.type}"
        } else {
            if (webcast.title.isNullOrEmpty()) missionName else webcast.title
        },
        description = webcast.description,
        imageUrl = webcast.imageUrl ?: image,
        url = webcast.url,
        source = (webcast.source ?: webcast.url.toUri().host)
            ?.replace("www.", "")
            ?.replace(".com", "")
            ?.replaceFirstChar { it.titlecase(Locale.getDefault()) },
    )
}
data class TimelineItem(
    val name: String,
    val description: String?,
    /** Such as "T-38:00" or "T+2:28". */
    val time: String,
    /** Time from T-0: negative before liftoff. */
    val relativeTime: Duration,
) {

    constructor(event: TimelineEvent) : this(
        name = event.name,
        description = event.description,
        time = formatRelativeTime(event.relativeTime),
        relativeTime = event.relativeTime,
    )
}

/**
 * The index of the event a launch should have reached at [now]: the last one whose time has come
 * if the launch lifts off at [launchTime]. Null before the first event, or with no launch time.
 * Both times are epoch millis, and [timeline] is in time order.
 */
internal fun currentTimelineIndex(
    timeline: List<TimelineItem>,
    launchTime: Long?,
    now: Long,
): Int? {
    if (launchTime == null) return null
    return timeline
        .indexOfLast { launchTime + it.relativeTime.toMillis() <= now }
        .takeIf { it >= 0 }
}
