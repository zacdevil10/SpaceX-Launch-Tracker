package uk.co.zac_h.spacex.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** A Wear OS app module: an app module with the Wear minSdk and the version code that follows. */
class AndroidWearApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("spacex.android.application")

        extensions.configure<ApplicationExtension> {
            val wearMinSdk = libs.intVersion("wearMinSdk")
            defaultConfig.minSdk = wearMinSdk
            defaultConfig.versionCode = versionCode(wearMinSdk, appVersion)
        }
    }
}
