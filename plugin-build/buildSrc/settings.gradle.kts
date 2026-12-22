apply(from = "../../gradle/repositories.settings.gradle.kts")

dependencyResolutionManagement {
  repositories {
    exclusiveContent {
      forRepository { maven(url = "https://repo.gradle.org/gradle/libs-releases") }
      filter { includeGroup("org.gradle.experimental") }
    }
  }
  versionCatalogs { create("libs") { from(files("../../gradle/libs.versions.toml")) } }
}
