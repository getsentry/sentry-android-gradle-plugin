pluginManagement {
  repositories {
    // The root settings.gradle.kts explains the mirror and the exclusion.
    maven(url = "https://maven-central.storage-download.googleapis.com/maven2") {
      content { excludeModuleByRegex(".*", ".*\\.gradle\\.plugin") }
    }
    gradlePluginPortal()
  }
}

rootProject.name = ("sentry-kotlin-compiler-plugin")

dependencyResolutionManagement {
  repositories {
    google {
      content {
        includeGroupAndSubgroups("androidx")
        includeGroupAndSubgroups("com.android")
        includeGroupAndSubgroups("com.google")
      }
    }
    maven(url = "https://maven-central.storage-download.googleapis.com/maven2")
    mavenCentral()
    maven("https://maven.pkg.jetbrains.space/public/p/compose/dev") {
      content { includeGroupAndSubgroups("org.jetbrains.compose") }
    }
  }
  versionCatalogs.create("libs") { from(files("../gradle/libs.versions.toml")) }
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
}
