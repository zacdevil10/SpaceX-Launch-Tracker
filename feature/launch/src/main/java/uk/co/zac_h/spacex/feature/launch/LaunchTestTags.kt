package uk.co.zac_h.spacex.feature.launch

/**
 * Test tags the baseline profile journeys and benchmarks find the launch screens by. The
 * `:baselineprofile` module runs in its own process and repeats these strings in its
 * `Journeys.kt`, so change them in both places.
 */
internal object LaunchTestTags {
    const val UPCOMING_LIST = "launches:upcoming"
    const val PREVIOUS_LIST = "launches:previous"
    const val LAUNCH_ITEM = "launch:item"
    const val LAUNCH_DETAILS = "launch:details"
}
