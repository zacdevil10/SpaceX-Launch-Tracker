// The Wear OS app. Same applicationId as the phone app, so Play shows one listing, but its own APK
// with Wear Compose UI. It will get its data from the phone over the Data Layer, so the watch
// makes no Launch Library calls.
plugins {
    alias(libs.plugins.spacex.android.wear.application)
    alias(libs.plugins.spacex.android.compose)
    alias(libs.plugins.spacex.android.screenshot)
}

android {
    namespace = "uk.co.zac_h.spacex.wear"

    defaultConfig {
        applicationId = "uk.co.zac_h.spacex"
    }
    buildTypes {
        release {
            // Shrunk with R8 like the phone app. A watch has little storage, so size matters here.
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
}

dependencies {
    implementation(project(":core:wearsync"))

    implementation(libs.androidx.core)
    implementation(libs.androidx.compose.lifecycle.runtime)
    implementation(libs.androidx.compose.lifecycle.viewmodel)

    // Receives upcoming launches from the phone over the Wear Data Layer
    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.compose.activity)

    // Next-launch tile and countdown complication
    implementation(libs.androidx.wear.tiles)
    implementation(libs.androidx.wear.protolayout)
    implementation(libs.androidx.wear.protolayout.material)
    implementation(libs.androidx.wear.complications.data.source.ktx)
    implementation(libs.androidx.concurrent.futures.ktx)
    // Renders the tile in Android Studio previews
    implementation(libs.androidx.wear.tiles.tooling.preview)
    debugImplementation(libs.androidx.wear.tiles.tooling)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.navigation)
    implementation(libs.androidx.compose.ui.toolingpreview)
    implementation(libs.androidx.wear.tooling.preview)
    debugImplementation(libs.androidx.wear.compose.ui.tooling)

    testImplementation(libs.junit)
}
