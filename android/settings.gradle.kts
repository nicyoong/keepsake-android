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

rootProject.name = "keepsake"

include(":app")
include(":core:common")
include(":core:model")
include(":core:ui")
include(":core:database")
include(":core:processing")
include(":core:reminders")
include(":core:local")
include(":core:network")
include(":domain")
include(":features:ingest")
include(":features:search")
include(":features:answer")
include(":features:graph")
include(":features:library")
include(":features:sync")
include(":features:timeline")
