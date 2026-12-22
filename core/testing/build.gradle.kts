// Helpers for unit tests in other modules: a main dispatcher rule, fake repositories and model
// fixtures. Only ever a testImplementation dependency, so nothing here ships in the app.
plugins {
    alias(libs.plugins.spacex.android.library)
}

android {
    namespace = "uk.co.zac_h.spacex.core.testing"
}

dependencies {
    api(project(":core:billing"))
    api(project(":core:data"))
    api(project(":core:notifications"))

    // The real SettingsRepository runs over a DataStore in a temporary file.
    implementation(libs.androidx.datastore.preferences)

    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
}
