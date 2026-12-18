import com.android.build.api.variant.ResValue

plugins {
    alias(libs.plugins.spacex.android.application)
    alias(libs.plugins.spacex.android.compose)
    alias(libs.plugins.spacex.android.screenshot)
    alias(libs.plugins.spacex.hilt)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "uk.co.zac_h.spacex"

    defaultConfig {
        applicationId = "uk.co.zac_h.spacex"
        // versionCode and versionName come from appVersion in the version catalog.
    }
    buildTypes {
        release {
            // R8 shrinks, optimises and renames the code, then unused resources are dropped.
            // Keep rules live in proguard-rules.pro and in each library's consumer-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            setProguardFiles(
                listOf(
                    getDefaultProguardFile("proguard-android-optimize.txt"),
                    "proguard-rules.pro"
                )
            )
        }
    }

    flavorDimensions.add("firebaseEnv")

    productFlavors {
        create("prod") {
            dimension = "firebaseEnv"
            buildConfigField("boolean", "STAGING_ALERTS", "false")
        }
        create("dev") {
            dimension = "firebaseEnv"
            // Subscribes to the staging Worker's topics instead of the real ones.
            buildConfigField("boolean", "STAGING_ALERTS", "true")
        }
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }
}

baselineProfile {
    // One profile for both flavours, kept in src/main/generated/baselineProfiles and committed, so
    // release builds and CI never need a device. See docs/BASELINE_PROFILE.md.
    mergeIntoMain = true
}

androidComponents {
    // The baseline profile plugin adds two copies of the release build type: nonMinifiedRelease,
    // which the profile is recorded on, and benchmarkRelease, which the benchmarks measure. Both
    // start the app over and over, so they call the Launch Library development server instead of
    // spending the 15 calls an hour production allows.
    onVariants { variant ->
        if (variant.buildType == "nonMinifiedRelease" || variant.buildType == "benchmarkRelease") {
            variant.resValues.put(
                variant.makeResValueKey("bool", "launch_library_development_server"),
                ResValue("true")
            )
        }
    }
}

dependencies {

    implementation(libs.androidx.core)

    implementation(libs.androidx.compose.activity)
    implementation(libs.androidx.compose.materialWindow)
    implementation(libs.androidx.compose.lifecycle.runtime)

    implementation(project(":feature:launch"))
    implementation(project(":feature:news"))
    implementation(project(":feature:assets"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:starlink"))
    implementation(project(":feature:starlink:xr"))
    implementation(project(":feature:tv"))
    implementation(project(":feature:widget"))

    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    implementation(project(":network"))
    implementation(project(":core:wearsync"))
    implementation(project(":core:notifications"))

    // Sends upcoming launches to the watch app over the Wear Data Layer
    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.play.services)

    // Refreshes upcoming launches in the background so the watch stays current
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)

    // Navigation 3
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.navigationevent.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.compose.material3.adaptive.navigation3)

    // Installs the baseline profile on devices and stores that don't do it themselves
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    testImplementation(libs.junit)
    testImplementation(project(":core:testing"))
    // The Play Store screenshots hand sample lists to screens that page.
    testImplementation(libs.androidx.compose.paging)

    //Debug tools menu (debug builds only)
    debugImplementation(libs.androidx.compose.hilt.viewmodel)
    debugImplementation(libs.androidx.compose.lifecycle.runtime)
}
