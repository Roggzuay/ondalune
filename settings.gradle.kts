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

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
    // GitHub build only, as app/build.gradle.kts decides it: NewPipe Extractor is published on
    // JitPack. Nothing else may resolve from there, and the F-Droid and Play builds don't see the
    // repository at all.
    fun flag(name: String) = providers.gradleProperty("ondalune.$name").orNull?.toBoolean()
    val selfUpdate = flag("playStore") != true && (flag("selfUpdate") ?: true)
    if (flag("ytm") ?: selfUpdate) {
      exclusiveContent {
        forRepository { maven("https://jitpack.io") }
        filter { includeGroup("com.github.TeamNewPipe") }
      }
    }
  }
}

rootProject.name = "Ondalune"

include(":app")
