pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "SpaceX"
include(":app")
include(":wear")
include(":baselineprofile")
include(":feature:launch")
include(":feature:news")
include(":feature:assets")
include(":feature:settings")
include(":feature:starlink")
include(":feature:starlink:xr")
include(":feature:tv")
include(":feature:widget")
include(":core:ui")
include(":core:common")
include(":core:database")
include(":core:model")
include(":core:data")
include(":core:orbit")
include(":core:testing")
include(":core:wearsync")
include(":core:notifications")
include(":network")
