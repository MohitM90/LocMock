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
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Mapbox Maps SDK. Public releases need no download credentials.
        maven {
            url = uri("https://api.mapbox.com/downloads/v2/releases/maven")
            content {
                includeGroupByRegex("com\\.mapbox.*")
            }
        }
    }
}

rootProject.name = "LocMock"
include(":app:shell")
include(":app:mapbox")

include(":feature:onboarding")
include(":feature:simulations")
include(":feature:editor")
include(":feature:settings")
include(":feature:remote-control")
include(":feature:mapbox-setup")

include(":core:common")
include(":core:framework")
include(":core:ui")
include(":core:simulation")
include(":core:map:api")
include(":core:map:mapbox")

include(":data:simulations")
include(":data:settings")
include(":data:setup")
include(":data:mock-location")
include(":data:routing:api")
include(":data:routing:mapbox")
include(":data:mapbox-token")
