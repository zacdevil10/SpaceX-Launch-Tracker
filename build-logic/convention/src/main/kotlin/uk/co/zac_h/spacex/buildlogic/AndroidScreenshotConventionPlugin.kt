package uk.co.zac_h.spacex.buildlogic

import com.android.build.api.dsl.CommonExtension
import io.github.takahirom.roborazzi.RoborazziExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType

/**
 * Screenshot tests for every `@Preview` in an Android module, private previews included. Apply it
 * after the application or library plugin and the Compose plugin.
 *
 * Roborazzi generates one Robolectric test per preview into `build/`, so a module needs no test
 * code of its own. `recordRoborazziDebug` writes the images to `build/outputs/roborazzi`, and
 * `verifyRoborazziDebug` and `compareRoborazziDebug` check against images already there. In `:app`
 * the tasks carry its flavour too, as in `recordRoborazziDevDebug`. The
 * images are never committed: CI keeps the latest set from `dev` as an artifact and puts it in
 * place before comparing (see `.github/workflows/ci.yml`).
 *
 * A module can also have a `PlayStoreScreenshots` test class, which saves full screens at the sizes
 * Google Play takes. Those only run when Gradle is given `-PplayStoreScreenshots`, and then they
 * are the only tests that run. They save to `build/play-store-screenshots` in the root project.
 */
class AndroidScreenshotConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("io.github.takahirom.roborazzi")

        val android = extensions.getByType<CommonExtension>()
        android.testOptions.unitTests.isIncludeAndroidResources = true
        android.sourceSets.getByName("test").kotlin.srcDir(rootDir.resolve(TESTER_SOURCES))

        extensions.configure<RoborazziExtension> {
            generateComposePreviewRobolectricTests.apply {
                enable.set(true)
                // The module's namespace is set in its own build file, after this plugin runs.
                packages.set(provider { listOfNotNull(android.namespace) })
                includePrivatePreviews.set(true)
                // Robolectric renders with the SDK named here rather than compileSdk, which it
                // may not support yet. Each preview's own device spec sets the screen size.
                robolectricConfig.set(mapOf("sdk" to "[$ROBOLECTRIC_SDK]"))
                testerQualifiedClassName.set(TESTER_CLASS)
                // Lets the tester, which scans like the default one, see includePrivatePreviews.
                useScanOptionParametersInTester.set(true)
            }
        }

        configurePlayStoreScreenshots()

        dependencies {
            add("testImplementation", platform(libs.findLibrary("androidx.compose.bom").get()))
            TEST_LIBRARIES.forEach { add("testImplementation", libs.findLibrary(it).get()) }
            add("debugImplementation", libs.findLibrary("androidx.compose.ui.test.manifest").get())
        }
    }

    /**
     * Play Store screenshots are made for a release, not checked on every build, so the ordinary
     * test and Roborazzi tasks leave them out.
     */
    private fun Project.configurePlayStoreScreenshots() {
        val enabled = providers.gradleProperty(PLAY_STORE_PROPERTY).isPresent
        val outputDir = rootDir.resolve(PLAY_STORE_OUTPUT_DIR).absolutePath
        tasks.withType<Test>().configureEach {
            if (enabled) {
                filter.includeTestsMatching(PLAY_STORE_TESTS)
                // :app has a test task per variant, and not every module has these tests.
                filter.isFailOnNoMatchingTests = false
                systemProperty(PLAY_STORE_DIR_PROPERTY, outputDir)
                // The screenshots show launches relative to now, so they're never up to date.
                outputs.upToDateWhen { false }
            } else {
                filter.excludeTestsMatching(PLAY_STORE_TESTS)
            }
        }
    }

    private companion object {
        const val PLAY_STORE_PROPERTY = "playStoreScreenshots"
        const val PLAY_STORE_TESTS = "*.PlayStoreScreenshots"
        const val PLAY_STORE_OUTPUT_DIR = "build/play-store-screenshots"
        // Read by savePlayStoreScreenshot in build-logic/screenshot/src.
        const val PLAY_STORE_DIR_PROPERTY = "spacex.playStoreScreenshots.dir"

        // The newest SDK Robolectric 4.18 supports. SDK 35 and later need Gradle on JDK 21.
        const val ROBOLECTRIC_SDK = 36

        // Shared by every module with screenshot tests. It lives outside the modules so that CI
        // runs every module's screenshot tests when it changes.
        const val TESTER_SOURCES = "build-logic/screenshot/src"
        const val TESTER_CLASS = "uk.co.zac_h.spacex.screenshot.InspectionModePreviewTester"

        val TEST_LIBRARIES = listOf(
            "junit",
            "robolectric",
            "roborazzi",
            "roborazzi.compose",
            "roborazzi.compose.preview.scanner.support",
            "composable.preview.scanner",
            "androidx.compose.ui.test.junit4",
        )
    }
}
