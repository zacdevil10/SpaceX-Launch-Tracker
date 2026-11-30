// Launch alerts pushed by the spacex-launch-alerts Worker through FCM topics: parsing the
// payload, dropping stale and repeat alerts, and posting the notification.
plugins {
    alias(libs.plugins.spacex.android.library)
    alias(libs.plugins.spacex.hilt)
}

android {
    namespace = "uk.co.zac_h.spacex.core.notifications"

    // The code logs failures with android.util.Log, which the JVM tests can't run otherwise.
    testOptions.unitTests.isReturnDefaultValues = true
}

dependencies {
    // Refreshes upcoming launches when a change alert arrives
    implementation(project(":core:data"))

    implementation(libs.androidx.core)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
}
