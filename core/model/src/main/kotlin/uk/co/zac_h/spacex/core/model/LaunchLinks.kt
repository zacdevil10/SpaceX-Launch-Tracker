package uk.co.zac_h.spacex.core.model

/**
 * The app's web links, which open the app when tapped. They are built here so everything that
 * hands out a link (sharing, launch alerts) writes the same one, and the app's DeepLinks parses it.
 */
object LaunchLinks {
    const val SCHEME = "https"
    const val HOST = "spacex.zac-h.co.uk"

    /** The link that opens the launch with [launchId]. */
    fun launch(launchId: String): String = "$SCHEME://$HOST/launch/$launchId"

    /** The link that opens the launch list. */
    val launches: String = "$SCHEME://$HOST/launches"
}
