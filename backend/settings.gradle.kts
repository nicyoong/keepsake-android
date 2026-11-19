pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

rootProject.name = "keepsake-server"

include(":server:api")
include(":server:domain")
include(":server:ingest")
include(":server:sync")
include(":server:persistence")
include(":server:security")
include(":server:common")
include(":server:app")
