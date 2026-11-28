import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Satellite orbit maths (SGP4, frames, ground tracks) shared by every form factor. Pure Kotlin: no
// Android, so the phone, Wear, TV and XR globes can all depend on it.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}
