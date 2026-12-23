// Shared by every build in this repo. Each settings.gradle.kts applies it.

pluginManagement {
  repositories {
    google {
      content {
        includeGroupAndSubgroups("androidx")
        includeGroupAndSubgroups("com.android")
        includeGroupAndSubgroups("com.google")
      }
    }
    // Maven Central answers shared CI IPs, such as Renovate's, with 429s, so try Google's mirror of
    // it first. That includes plugin markers, because the Plugin Portal redirects to Maven Central
    // for the ones it doesn't host.
    maven(url = "https://maven-central.storage-download.googleapis.com/maven2")
    gradlePluginPortal()
    maven(url = "https://storage.googleapis.com/r8-releases/raw") {
      content { includeGroup("com.android.tools") }
    }
  }
}

dependencyResolutionManagement {
  repositories {
    google {
      content {
        includeGroupAndSubgroups("androidx")
        includeGroupAndSubgroups("com.android")
        includeGroupAndSubgroups("com.google")
        // Maven Central hosts a different build of this artifact, and plugin-build's verification
        // metadata pins it.
        excludeModule("com.android.tools.build", "transform-api")
      }
    }
    maven(url = "https://maven-central.storage-download.googleapis.com/maven2")
    mavenCentral()
  }
}
