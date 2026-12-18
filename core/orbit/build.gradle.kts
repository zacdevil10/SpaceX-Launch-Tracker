// Satellite orbit maths (SGP4, frames, ground tracks) shared by every form factor. Pure Kotlin: no
// Android, so the phone, Wear, TV and XR globes can all depend on it.
plugins {
    alias(libs.plugins.spacex.kotlin.jvm)
}

dependencies {
    testImplementation(libs.junit)
}
