// The Wear OS app. Same applicationId as the phone app, so Play shows one listing, but its own APK
// with Wear Compose UI. It will get its data from the phone over the Data Layer, so the watch
// makes no Launch Library calls.
plugins {
    alias(libs.plugins.spacex.android.wear.application)
    alias(libs.plugins.spacex.android.compose)
}

android {
    namespace = "uk.co.zac_h.spacex.wear"

    defaultConfig {
        applicationId = "uk.co.zac_h.spacex"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

dependencies {
    implementation(libs.androidx.core)
    implementation(libs.androidx.compose.activity)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.compose.ui.toolingpreview)
    implementation(libs.androidx.wear.tooling.preview)
    debugImplementation(libs.androidx.wear.compose.ui.tooling)

    testImplementation(libs.junit)
}
