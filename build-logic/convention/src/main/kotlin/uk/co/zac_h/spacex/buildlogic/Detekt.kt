package uk.co.zac_h.spacex.buildlogic

import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Adds detekt to a module. `detekt` checks everything under the module's `src` against detekt's
 * defaults plus `config/detekt/detekt.yml`. No module has a baseline, so every finding fails the
 * build.
 *
 * It runs without type resolution, on source files alone, so it needs no compilation and behaves
 * the same in Android and plain Kotlin modules.
 */
internal fun Project.configureDetekt() {
    pluginManager.apply("dev.detekt")

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.layout.projectDirectory.file("config/detekt/detekt.yml"))

        // Every source set and flavour in one pass. Generated code lives in build/, outside src.
        source.setFrom(layout.projectDirectory.dir("src"))

        // Report only. Rewriting files would conflict with whatever else is being worked on.
        autoCorrect.set(false)
    }

    dependencies {
        // The ktlint formatting rules, run as part of detekt.
        add("detektPlugins", libs.findLibrary("detekt.ktlint").get())
    }
}
