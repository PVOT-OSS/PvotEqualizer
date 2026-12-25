pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://pvot-oss.github.io/PvotCloud/maven") {
            content { includeGroup("org.prauga.cloud") }
        }
    }
}

rootProject.name = "PvotEqualizer"

include(":app")

include(":core:model")

include(":core:dsp")

include(":quality:konsist")

// PvotLib builds from the submodule with its own build-logic and version catalog;
// com.prauga.pvot:design-system resolves to its :design-system project.
includeBuild("PvotLib")
