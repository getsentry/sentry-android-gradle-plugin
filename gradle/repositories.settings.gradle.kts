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
    // it first. Plugin markers are excluded because the Plugin Portal serves different ones than
    // Maven Central, and the verification metadata pins the Portal's.
    maven(url = "https://maven-central.storage-download.googleapis.com/maven2") {
      content { excludeModuleByRegex(".*", ".*\\.gradle\\.plugin") }
    }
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
