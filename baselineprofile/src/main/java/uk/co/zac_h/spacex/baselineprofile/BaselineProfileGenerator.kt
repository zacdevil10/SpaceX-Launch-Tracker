package uk.co.zac_h.spacex.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code the app runs on its most common paths, so Android can compile it ahead of time
 * on install. Run it with `./gradlew :app:generateBaselineProfile`: see docs/BASELINE_PROFILE.md.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    /**
     * Cold start until the launch list shows. This also goes into the startup profile, which R8
     * uses to put the classes needed at startup together in the first dex file.
     */
    @Test
    fun startup() = rule.collect(
        packageName = TARGET_PACKAGE,
        includeInStartupProfile = true
    ) {
        pressHome()
        startActivityAndWait()
        waitForLaunches()
    }

    /** Scrolling both launch lists and opening a launch's details. */
    @Test
    fun launches() = rule.collect(packageName = TARGET_PACKAGE) {
        pressHome()
        startActivityAndWait()
        waitForLaunches()

        scrollUpcomingLaunches()
        openLaunchDetails()
        scrollPreviousLaunches()
        showUpcomingLaunches()
    }
}
