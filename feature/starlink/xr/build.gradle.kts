plugins {
    alias(libs.plugins.spacex.android.library)
    alias(libs.plugins.spacex.android.compose)
}

// The Starlink screen on Android XR: a 3D globe in Full Space beside the satellite list. Everything
// that needs androidx.xr lives here, so :feature:starlink stays the same on every form factor.
android {
    namespace = "uk.co.zac_h.spacex.feature.starlink.xr"
}

dependencies {
    implementation(project(":feature:starlink"))
    implementation(project(":core:orbit"))
    implementation(project(":core:ui"))

    implementation(libs.androidx.xr.compose)
    implementation(libs.androidx.xr.scenecore)
    implementation(libs.androidx.compose.lifecycle.runtime)
    implementation(libs.androidx.compose.hilt.viewmodel)

    testImplementation(libs.junit)
}
