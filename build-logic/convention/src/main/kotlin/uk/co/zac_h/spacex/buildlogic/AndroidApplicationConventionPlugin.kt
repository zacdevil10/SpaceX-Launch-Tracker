package uk.co.zac_h.spacex.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * An Android app module, with its versionName and versionCode from the catalog's appVersion and
 * its release build signed by the upload key when one is configured (see [configureReleaseSigning]).
 * The module itself still sets its id, build types and flavors.
 */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            defaultConfig.targetSdk = libs.intVersion("targetSdk")
            defaultConfig.versionName = appVersion
            defaultConfig.versionCode = versionCode(libs.intVersion("minSdk"), appVersion)
            configureReleaseSigning(this)
            configureLint(lint)
        }

        configureDetekt()
    }
}
