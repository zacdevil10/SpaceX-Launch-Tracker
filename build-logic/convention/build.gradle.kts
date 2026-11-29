import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "uk.co.zac_h.spacex.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.android.gradleApi)
    compileOnly(libs.kotlin.gradlePluginApi)
    compileOnly(libs.detekt.gradlePlugin)
    compileOnly(libs.roborazzi.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = libs.plugins.spacex.android.application.get().pluginId
            implementationClass = "uk.co.zac_h.spacex.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidWearApplication") {
            id = libs.plugins.spacex.android.wear.application.get().pluginId
            implementationClass = "uk.co.zac_h.spacex.buildlogic.AndroidWearApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = libs.plugins.spacex.android.library.get().pluginId
            implementationClass = "uk.co.zac_h.spacex.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidTest") {
            id = libs.plugins.spacex.android.test.get().pluginId
            implementationClass = "uk.co.zac_h.spacex.buildlogic.AndroidTestConventionPlugin"
        }
        register("kotlinJvm") {
            id = libs.plugins.spacex.kotlin.jvm.get().pluginId
            implementationClass = "uk.co.zac_h.spacex.buildlogic.KotlinJvmConventionPlugin"
        }
        register("androidCompose") {
            id = libs.plugins.spacex.android.compose.get().pluginId
            implementationClass = "uk.co.zac_h.spacex.buildlogic.AndroidComposeConventionPlugin"
        }
        register("androidScreenshot") {
            id = libs.plugins.spacex.android.screenshot.get().pluginId
            implementationClass = "uk.co.zac_h.spacex.buildlogic.AndroidScreenshotConventionPlugin"
        }
        register("hilt") {
            id = libs.plugins.spacex.hilt.get().pluginId
            implementationClass = "uk.co.zac_h.spacex.buildlogic.HiltConventionPlugin"
        }
    }
}
