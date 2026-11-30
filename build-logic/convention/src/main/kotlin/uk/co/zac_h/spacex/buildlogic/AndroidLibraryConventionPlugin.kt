package uk.co.zac_h.spacex.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * An Android library module. A module that needs keep rules adds a `consumer-rules.pro`, which is
 * passed on to the app that minifies it. Libraries are not minified themselves.
 */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")

        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
            configureLint(lint)

            val consumerRules = file("consumer-rules.pro")
            if (consumerRules.exists()) defaultConfig.consumerProguardFiles(consumerRules)
        }

        configureDetekt()
    }
}
