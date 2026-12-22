plugins {
    alias(libs.plugins.spacex.android.library)
    alias(libs.plugins.spacex.android.compose)
    alias(libs.plugins.spacex.android.screenshot)
    alias(libs.plugins.spacex.hilt)
}

android {
    namespace = "uk.co.zac_h.spacex.feature.settings"
}

dependencies {
    implementation(libs.androidx.compose.hilt.viewmodel)
    implementation(libs.androidx.compose.lifecycle.runtime)

    implementation(project(":core:common"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:billing"))
    // What Android allows the alert switches to show
    implementation(project(":core:notifications"))
    implementation(libs.androidx.compose.activity)

    testImplementation(project(":core:testing"))
}
