package uk.co.zac_h.spacex.buildlogic

import org.gradle.api.Project

/**
 * The versionCode for [version] ("major.minor.patch") on an app with [minSdk]: the minSdk, then
 * major in 3 digits, minor in 2 and patch in 2. 2.0.0 with minSdk 26 is 260020000. Apps for
 * different form factors have different minSdks, so their codes never collide on Play.
 */
internal fun versionCode(minSdk: Int, version: String): Int {
    val parts = version.split(".").map { it.toInt() }
    require(parts.size == 3) { "appVersion must be major.minor.patch, was $version" }
    val (major, minor, patch) = parts
    require(major in 0..999 && minor in 0..99 && patch in 0..99) {
        "appVersion $version does not fit the version code format"
    }
    return "$minSdk${major.toString().padStart(3, '0')}${minor.toString().padStart(2, '0')}${
        patch.toString().padStart(2, '0')
    }".toInt()
}

internal val Project.appVersion: String
    get() = libs.findVersion("appVersion").get().requiredVersion
