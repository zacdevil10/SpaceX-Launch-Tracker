package uk.co.zac_h.spacex.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Measures frame times while scrolling the launch lists and opening a launch's details, with and
 * without the baseline profile. Slow frames here are what a user sees as stutter the first time
 * they use the app after an install or update.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class LaunchesBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun launchesWithoutProfile() = launches(CompilationMode.None())

    @Test
    fun launchesWithBaselineProfile() =
        launches(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun launches(compilationMode: CompilationMode) = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = compilationMode,
        iterations = 5,
        setupBlock = {
            // A fresh process each time, so code compiled while running the last iteration does
            // not hide what the profile saves.
            killProcess()
            pressHome()
            startActivityAndWait()
            waitForLaunches()
        }
    ) {
        scrollUpcomingLaunches()
        openLaunchDetails()
        scrollPreviousLaunches()
        showUpcomingLaunches()
    }
}
