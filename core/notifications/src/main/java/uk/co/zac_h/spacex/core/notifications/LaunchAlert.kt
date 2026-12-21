package uk.co.zac_h.spacex.core.notifications

import java.time.Instant
import java.time.format.DateTimeParseException

/** The kinds of alert the Worker sends, by their `type` value in the payload. */
enum class AlertType(
    val wire: String,
) {
    REMINDER("reminder"),
    SCRUB("scrub"),
    NEW_DATE("new_date"),
    ;

    /** True for a scrub or a new date, which change the launch time. */
    val isChange: Boolean get() = this != REMINDER

    companion object {
        fun fromWire(value: String?): AlertType? = entries.firstOrNull { it.wire == value }
    }
}

/**
 * One alert from the Worker, parsed from an FCM data message. The format is PAYLOAD.md in the
 * spacex-launch-alerts repo, and the samples there are kept as test fixtures here.
 */
data class LaunchAlert(
    val type: AlertType,
    val launchId: String,
    /** As Launch Library gives it, for example `Falcon 9 Block 5 | USSF-380`. */
    val name: String,
    val net: Instant,
    /** The launch time before a scrub or new date; null for a reminder. */
    val oldNet: Instant?,
    val sentAt: Instant,
) {

    /** Identifies this alert, so a repeat delivery is shown once. */
    val key: String get() = "$launchId|${type.wire}|$net"

    /**
     * Shared by the phone's notification and its copy on a paired watch, so dismissing one
     * dismisses the other. One per launch and type, like the notification itself, so a second
     * scrub takes over from the first.
     */
    val dismissalId: String get() = "$launchId|${type.wire}"

    /** The mission, the part of [name] after the `|`, or the whole name when there isn't one. */
    val mission: String get() = name.substringAfter(" | ", name).trim()

    /** The rocket, the part of [name] before the `|`, or null when there isn't one. */
    val rocket: String? get() = if (" | " in name) name.substringBefore(" | ").trim() else null

    companion object {
        /** The only payload version this app understands. */
        const val PAYLOAD_VERSION = "1"

        /**
         * Parses an FCM data message, or returns null for anything this app can't show: another
         * payload version, an unknown type, or a missing or malformed field.
         */
        fun parse(data: Map<String, String>): LaunchAlert? {
            val type = AlertType.fromWire(data["type"])
            val launchId = data["launch_id"]?.takeIf { it.isNotBlank() }
            val name = data["name"]?.takeIf { it.isNotBlank() }
            val net = data["net"].toInstant()
            val sentAt = data["sent_at"].toInstant()
            val oldNet = data["old_net"].toInstant()

            return when {
                data["v"] != PAYLOAD_VERSION -> null

                type == null || launchId == null || name == null -> null

                net == null || sentAt == null -> null

                type.isChange && oldNet == null -> null

                else -> LaunchAlert(
                    type = type,
                    launchId = launchId,
                    name = name,
                    net = net,
                    oldNet = if (type.isChange) oldNet else null,
                    sentAt = sentAt,
                )
            }
        }

        private fun String?.toInstant(): Instant? = this?.let {
            try {
                Instant.parse(it)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
}
