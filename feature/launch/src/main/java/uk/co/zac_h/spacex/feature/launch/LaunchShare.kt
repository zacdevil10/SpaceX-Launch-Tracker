package uk.co.zac_h.spacex.feature.launch

import android.content.Context
import android.content.Intent
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.LaunchLinks
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The text shared for a launch: one line saying what flies and when, then the app's link to it,
 * such as
 *
 * ```
 * Starlink Group 10-12 on Falcon 9, 3 Dec 2026 14:20 GMT
 * https://spacex.zac-h.co.uk/launch/…
 * ```
 *
 * An exact time is given in [zone] with the zone's name, because whoever reads it may be somewhere
 * else. A time Launch Library only knows roughly reads "NET Dec 2026", never as a made-up hour.
 */
internal fun launchShareText(
    launch: Launch,
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val rocket = launch.rocket?.takeIf { it.isNotBlank() }
    val what = if (rocket != null) "${launch.name} on $rocket" else launch.name
    val whenText = launch.net?.let { net ->
        if (launch.hasExactNet) {
            SHARE_TIME.format(net.atZone(zone))
        } else {
            "NET ${formatNet(net, launch.netPrecision, zone)}"
        }
    }
    val summary = if (whenText != null) "$what, $whenText" else what
    return "$summary\n${LaunchLinks.launch(launch.id)}"
}

/** Opens the system share sheet with a launch's [text], titled with its [missionName]. */
internal fun shareLaunch(
    context: Context,
    missionName: String,
    text: String,
) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, missionName)
        putExtra(Intent.EXTRA_TITLE, missionName)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, null))
}

private val SHARE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm z", Locale.ENGLISH)
