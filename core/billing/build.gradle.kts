// Google Play Billing, kept behind the TipJar interface so no other module touches the Play
// Billing Library directly.
plugins {
    alias(libs.plugins.spacex.android.library)
    alias(libs.plugins.spacex.hilt)
}

android {
    namespace = "uk.co.zac_h.spacex.core.billing"
}

dependencies {
    implementation(libs.play.billing.ktx)

    testImplementation(libs.junit)
}
