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
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "lumio"

// Application entrypoint
include(":app")

// Core modules
include(":core:common")
include(":core:model")
include(":core:coroutine")
include(":core:logging")
include(":core:platform")
include(":core:designsystem")

// Media modules
include(":media:playback-api")
include(":media:playback-media3")
include(":media:playback-libvlc")
include(":media:decoder-api")
include(":media:metadata")
include(":media:subtitles")
include(":media:network")

// Data modules
include(":data:database")
include(":data:datastore")
include(":data:media-store")
include(":data:thumbnail")
include(":data:repository")

// Feature modules
include(":feature:library")
include(":feature:player")
include(":feature:playlists")
include(":feature:favorites")
include(":feature:history")
include(":feature:settings")
include(":feature:diagnostics")

// Native modules
include(":native:ffmpeg")
include(":native:libass")

// Benchmarking
include(":benchmark")
