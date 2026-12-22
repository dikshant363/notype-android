pluginManagement {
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
        flatDir {
            dirs(rootDir.resolve("core/asr/libs"))
        }
    }
}

rootProject.name = "NoTypeAndroid"

include(
    ":app",
    ":core:common",
    ":core:audio",
    ":core:asr",
    ":core:text",
    ":core:database",
    ":core:security",
    ":core:designsystem",
    ":feature:dictation",
    ":feature:keyboard",
    ":feature:history",
    ":feature:vocabulary",
    ":feature:models",
    ":feature:settings",
)
