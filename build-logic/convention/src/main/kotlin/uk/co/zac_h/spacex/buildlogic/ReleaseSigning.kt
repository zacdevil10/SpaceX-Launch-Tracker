package uk.co.zac_h.spacex.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Project

/**
 * Signs release builds with the Play upload key when it is configured, and with the debug key
 * otherwise, so local release builds keep working without it.
 *
 * Each value is read from an environment variable, or from a Gradle property of the same name
 * (for example in ~/.gradle/gradle.properties). The release workflow sets the environment
 * variables from GitHub Actions secrets. No key material lives in the repository.
 *
 * - SPACEX_UPLOAD_KEYSTORE: path to the upload keystore (.jks)
 * - SPACEX_UPLOAD_KEYSTORE_PASSWORD
 * - SPACEX_UPLOAD_KEY_ALIAS
 * - SPACEX_UPLOAD_KEY_PASSWORD
 */
internal fun Project.configureReleaseSigning(extension: ApplicationExtension) {
    fun value(name: String): String? =
        providers.environmentVariable(name).orElse(providers.gradleProperty(name)).orNull
            ?.takeIf { it.isNotBlank() }

    val storePath = value("SPACEX_UPLOAD_KEYSTORE")
    val storePassword = value("SPACEX_UPLOAD_KEYSTORE_PASSWORD")
    val alias = value("SPACEX_UPLOAD_KEY_ALIAS")
    val keyPassword = value("SPACEX_UPLOAD_KEY_PASSWORD")

    val release = extension.buildTypes.getByName("release")
    if (storePath == null || storePassword == null || alias == null || keyPassword == null) {
        release.signingConfig = extension.signingConfigs.getByName("debug")
        return
    }

    release.signingConfig = extension.signingConfigs.create("upload") {
        storeFile = file(storePath)
        this.storePassword = storePassword
        keyAlias = alias
        this.keyPassword = keyPassword
    }
}
