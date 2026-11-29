package uk.co.zac_h.spacex.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Measures a cold start, with and without the baseline profile, so the two can be compared.
 *
 * "Time to initial display" is the first frame. "Time to full display" is when the upcoming
 * launches are on screen, which the app reports itself (see LaunchesScreen).
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class StartupBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    /** The worst case: nothing compiled ahead of time, as on an install without a profile. */
    @Test
    fun startupWithoutProfile() = startup(CompilationMode.None())

    /** What a user gets after installing from Play: the baseline profile compiled. */
    @Test
    fun startupWithBaselineProfile() =
        startup(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun startup(compilationMode: CompilationMode) = rule.measureRepeated(
        packageName = TARGET_PACKAGE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compilationMode,
        startupMode = StartupMode.COLD,
        iterations = 10,
        setupBlock = {
            pressHome()
            // Once, before measuring: answer the alerts question and load the launches, so every
            // measured start shows the list from the database, as a returning user's does.
            if (iteration == 0) {
                startActivityAndWait()
                waitForLaunches()
                pressHome()
            }
        }
    ) {
        startActivityAndWait()
        waitForLaunches()
    }
}
