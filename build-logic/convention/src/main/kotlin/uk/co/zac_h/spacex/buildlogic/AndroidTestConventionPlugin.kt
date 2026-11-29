package uk.co.zac_h.spacex.buildlogic

import com.android.build.api.dsl.TestExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * A test module that runs on a device against another module's app, as the baseline profile
 * journeys and benchmarks do. The module itself still names the app it targets.
 */
class AndroidTestConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.test")

        extensions.configure<TestExtension> {
            configureKotlinAndroid(this)
            configureLint(lint)
            defaultConfig.targetSdk = libs.intVersion("targetSdk")
        }

        configureDetekt()
    }
}
