package uk.co.zac_h.spacex

import androidx.navigation3.runtime.NavKey
import uk.co.zac_h.spacex.core.model.LaunchLinks
import java.net.URI
import java.net.URISyntaxException
import java.util.UUID

/**
 * Deep links into the app. Navigation 3 leaves deep links to the app: a link is parsed into the
 * [NavKey] it points at, and [DeepLink.backStack] says which keys to put on which destination's
 * back stack, so Back from a linked page goes where it would have had the user tapped their way
 * there.
 *
 * Links:
 * - `https://spacex.zac-h.co.uk/launch/{id}` opens a launch. Launch alerts and shared launches
 *   use it.
 * - `https://spacex.zac-h.co.uk/launches` opens the launch list.
 */
object DeepLinks {
    const val HOST = LaunchLinks.HOST
    private const val SCHEME = LaunchLinks.SCHEME

    /** The link that opens the launch with [launchId], built by [LaunchLinks]. */
    fun launch(launchId: String): String = LaunchLinks.launch(launchId)

    /** The link that opens the launch list. */
    val launches: String = LaunchLinks.launches

    /** Parses [link], or returns null when it isn't one of this app's links. */
    fun parse(link: String?): DeepLink? {
        val uri = link?.toUriOrNull()?.takeIf { it.isAppLink() } ?: return null
        val segments = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
        return when {
            segments == listOf("launches") -> DeepLink(TopLevelNavigation.Launches, emptyList())

            // Launch Library ids are UUIDs. Anything else, such as the alert Worker's test id,
            // opens the list rather than an empty page.
            segments.size == 2 && segments[0] == "launch" ->
                if (segments[1].isUuid()) {
                    DeepLink(TopLevelNavigation.Launches, listOf(LaunchDetailKey(segments[1])))
                } else {
                    DeepLink(TopLevelNavigation.Launches, emptyList())
                }

            else -> null
        }
    }

    private fun String.toUriOrNull(): URI? = try {
        URI(this)
    } catch (_: URISyntaxException) {
        null
    }

    private fun URI.isAppLink(): Boolean =
        SCHEME.equals(scheme, ignoreCase = true) && HOST.equals(host, ignoreCase = true)

    private fun String.isUuid(): Boolean = try {
        UUID.fromString(this)
        true
    } catch (_: IllegalArgumentException) {
        false
    }
}

/**
 * Where a deep link leads: the top-level [destination] to select, and the [backStack] to show on
 * top of that destination's root, oldest first.
 */
data class DeepLink(
    val destination: TopLevelNavigation,
    val backStack: List<NavKey>,
)
