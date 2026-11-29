// App-owned models shared by every form factor. Pure Kotlin: no Android or Compose, so phone, Wear,
// TV and XR code can all depend on it.
plugins {
    alias(libs.plugins.spacex.kotlin.jvm)
}

dependencies {
    testImplementation(libs.junit)
}
