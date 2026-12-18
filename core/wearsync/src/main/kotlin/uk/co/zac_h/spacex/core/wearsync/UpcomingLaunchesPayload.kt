package uk.co.zac_h.spacex.core.wearsync

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import uk.co.zac_h.spacex.core.model.Launch

/** The Data Layer item that holds the phone's upcoming launches for the watch. */
object UpcomingLaunchesItem {
    const val PATH = "/upcoming-launches"

    /** The DataMap key whose value is [UpcomingLaunchesPayload.encode]'s bytes. */
    const val KEY_PAYLOAD = "payload"

    /**
     * How many launches the phone sends. A Data Layer item holds at most 100 KB, and the watch
     * only needs the next few for its list, tile and complication.
     */
    const val MAX_LAUNCHES = 20
}

/** One upcoming launch, with only what the watch shows. */
@Serializable
data class WearLaunch(
    val id: String,
    val name: String,
    /** The launch time in milliseconds since the epoch, or null if there is none yet. */
    @SerialName("net") val netEpochMillis: Long? = null,
    /** Launch Library's short status, such as "Go" or "TBD". */
    val status: String? = null,
    val rocket: String? = null,
    val pad: String? = null,
    val webcastLive: Boolean = false,
)

/** Everything the phone sends the watch about upcoming launches, soonest first. */
@Serializable
data class UpcomingLaunchesPayload(
    /** When the phone built this payload, in milliseconds since the epoch. */
    val sentAtEpochMillis: Long,
    val launches: List<WearLaunch>,
) {
    fun encode(): ByteArray = json.encodeToString(serializer(), this).encodeToByteArray()

    companion object {
        // Unknown fields are ignored, so an older watch app can read what a newer phone sends.
        private val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

        /**
         * The payload in [bytes], or null if they aren't one (for example from a future format).
         */
        fun decode(bytes: ByteArray): UpcomingLaunchesPayload? =
            runCatching { json.decodeFromString(serializer(), bytes.decodeToString()) }.getOrNull()

        /** The first [UpcomingLaunchesItem.MAX_LAUNCHES] of [launches], as the watch needs them. */
        fun from(
            launches: List<Launch>,
            sentAtEpochMillis: Long,
        ) = UpcomingLaunchesPayload(
            sentAtEpochMillis = sentAtEpochMillis,
            launches = launches.take(UpcomingLaunchesItem.MAX_LAUNCHES).map { it.toWearLaunch() },
        )
    }
}

internal fun Launch.toWearLaunch() = WearLaunch(
    id = id,
    name = name,
    netEpochMillis = net?.toEpochMilli(),
    status = status.abbreviation,
    rocket = rocket,
    pad = pad?.name,
    webcastLive = webcastLive,
)
