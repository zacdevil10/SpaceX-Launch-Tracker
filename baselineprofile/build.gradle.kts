plugins {
    alias(libs.plugins.spacex.android.test)
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "uk.co.zac_h.spacex.baselineprofile"

    defaultConfig {
        // Baseline profiles can only be collected on Android 9 and later.
        minSdk = 28

        // The journeys are the same for both flavours, so they only ever run against dev, which
        // listens to the staging alert topics. The profile they produce is used by both.
        missingDimensionStrategy("firebaseEnv", "dev")
    }

    targetProjectPath = ":app"
}

baselineProfile {
    // Runs on whichever emulator or device adb can see. See docs/BASELINE_PROFILE.md.
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
