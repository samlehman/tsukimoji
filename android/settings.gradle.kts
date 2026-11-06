pluginManagement {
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

rootProject.name = "tsukimoji-android"

// core: the moon-phase maths, plain Kotlin with no Android dependency.
// app: the home-screen widgets and the settings page.
include(":core", ":app")
