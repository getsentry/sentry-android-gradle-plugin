apply(from = "../gradle/repositories.settings.gradle.kts")

rootProject.name = ("sentry-snapshots-runtime")

dependencyResolutionManagement {
  versionCatalogs.create("libs") { from(files("../gradle/libs.versions.toml")) }
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
}
