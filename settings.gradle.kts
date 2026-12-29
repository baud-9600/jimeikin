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
        // Each asked only for its own: when one is down, it cannot stand in the way of the others.
        maven {
            url = uri("https://mudita.jfrog.io/artifactory/mmd-release")
            content { includeGroupByRegex("com\\.mudita.*") }
        }
        maven {
            url = uri("https://jitpack.io")
            content { includeGroupByRegex("com\\.github.*") }
        }
    }
}

rootProject.name = "jimeikin"
include(":app")
