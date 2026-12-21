// Spatial UI for Android XR headsets. This is the only module that depends on the XR libraries:
// feature modules stay the same on every form factor, and the app picks the phone or the spatial
// layout at runtime from what this module reports.
plugins {
    alias(libs.plugins.spacex.android.library)
    alias(libs.plugins.spacex.android.compose)
}

android {
    namespace = "uk.co.zac_h.spacex.core.xr"
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)

    // Navigation 3 entries, for showing a list and its detail in separate panels
    implementation(libs.androidx.navigation3.runtime)

    testImplementation(libs.junit)

    implementation(libs.androidx.xr.compose)
    implementation(libs.androidx.xr.compose.material3)
}
