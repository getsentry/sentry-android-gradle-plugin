apply(from = "../gradle/repositories.settings.gradle.kts")

rootProject.name = ("sentry-kotlin-compiler-plugin")

dependencyResolutionManagement {
  repositories {
    maven("https://maven.pkg.jetbrains.space/public/p/compose/dev") {
      content { includeGroupAndSubgroups("org.jetbrains.compose") }
    }
  }
  versionCatalogs.create("libs") { from(files("../gradle/libs.versions.toml")) }
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
}
