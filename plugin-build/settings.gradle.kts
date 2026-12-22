pluginManagement {
  repositories {
    // The root settings.gradle.kts explains the mirror and the exclusion.
    maven(url = "https://maven-central.storage-download.googleapis.com/maven2") {
      content { excludeModuleByRegex(".*", ".*\\.gradle\\.plugin") }
    }
    gradlePluginPortal()
  }
}

rootProject.name = ("sentry-android-gradle-plugin")

dependencyResolutionManagement {
  repositories {
    google {
      content {
        includeGroupAndSubgroups("androidx")
        includeGroupAndSubgroups("com.android")
        includeGroupAndSubgroups("com.google")
        // Maven Central hosts a different build of this artifact, and the verification metadata
        // pins it.
        excludeModule("com.android.tools.build", "transform-api")
      }
    }
    maven(url = "https://maven-central.storage-download.googleapis.com/maven2")
    mavenCentral()
    exclusiveContent {
      forRepository { maven(url = "https://repo.gradle.org/gradle/libs-releases") }
      filter { includeGroup("org.gradle.experimental") }
    }
  }
  versionCatalogs.create("libs") { from(files("../gradle/libs.versions.toml")) }

  repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
}
