package uk.co.zac_h.spacex.buildlogic

import com.android.build.api.dsl.Lint
import org.gradle.api.Project

/**
 * Android lint settings every module shares: errors fail the build, warnings are only reported.
 *
 * A module whose code already had errors when lint was turned on keeps them in `lint-baseline.xml`.
 * The baseline is only set when that file exists, because naming a missing one makes lint create
 * it and fail the run.
 */
internal fun Project.configureLint(lint: Lint) {
    lint.abortOnError = true
    lint.warningsAsErrors = false

    val baseline = layout.projectDirectory.file("lint-baseline.xml").asFile
    if (baseline.exists()) {
        lint.baseline = baseline
    }
}
