plugins {
    alias(libs.plugins.spacex.android.library)
    alias(libs.plugins.spacex.android.compose)
    alias(libs.plugins.spacex.android.screenshot)
    alias(libs.plugins.spacex.hilt)
}

android {
    namespace = "uk.co.zac_h.spacex.feature.tv"
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:model"))

    implementation(platform(libs.androidx.compose.bom))
    // Compose for TV. TV screens use its MaterialTheme, never the phone's from :core:ui.
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.compose.ui.toolingpreview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.viewmodel)
    implementation(libs.androidx.compose.lifecycle.runtime)
    implementation(libs.androidx.compose.hilt.viewmodel)
    implementation(libs.coil.compose)

    testImplementation(project(":core:testing"))
}
