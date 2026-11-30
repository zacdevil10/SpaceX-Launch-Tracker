// What the phone sends the watch over the Wear Data Layer: the paths and the payload format. Pure
// Kotlin so both apps share one definition and it can be tested on the JVM.
plugins {
    alias(libs.plugins.spacex.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(project(":core:model"))
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
}
