package io.sentry.android.gradle

import com.google.common.truth.Truth.assertThat
import io.sentry.BuildConfig
import io.sentry.android.gradle.SentryCliProvider.getCliTarget
import io.sentry.android.gradle.SentryCliProvider.getSentryPropertiesPath
import io.sentry.android.gradle.SentryCliProvider.searchCliInPropertiesFile
import io.sentry.android.gradle.util.SystemPropertyRule
import io.sentry.android.gradle.util.WithSystemProperty
import java.io.File
import java.util.Properties
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.artifacts.verification.DependencyVerificationMode
import org.gradle.api.file.DirectoryProperty
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SentryCliProviderTest {

  @get:Rule val testProjectDir = TemporaryFolder()

  @get:Rule val systemPropertyRule = SystemPropertyRule()

  private fun dirProp(dir: File): DirectoryProperty {
    val project = ProjectBuilder.builder().build()
    return project.objects.directoryProperty().apply { set(dir) }
  }

  @Test
  fun `getSentryPropertiesPath returns local properties file`() {
    val project = ProjectBuilder.builder().withProjectDir(testProjectDir.root).build()

    testProjectDir.newFile("sentry.properties")

    assertEquals(
      project.file("sentry.properties").path,
      getSentryPropertiesPath(dirProp(project.projectDir), dirProp(project.rootDir)),
    )
  }

  @Test
  fun `getSentryPropertiesPath fallbacks to top level properties file`() {
    val topLevelProject = ProjectBuilder.builder().withProjectDir(testProjectDir.root).build()

    val project = ProjectBuilder.builder().withParent(topLevelProject).build()

    testProjectDir.newFile("sentry.properties")

    assertEquals(
      topLevelProject.file("sentry.properties").path,
      getSentryPropertiesPath(dirProp(project.projectDir), dirProp(project.rootDir)),
    )
  }

  @Test
  fun `getSentryPropertiesPath returns null if no properties file is found`() {
    val project = ProjectBuilder.builder().withProjectDir(testProjectDir.root).build()

    assertNull(getSentryPropertiesPath(dirProp(project.projectDir), dirProp(project.rootDir)))
  }

  @Test
  fun `searchCliInPropertiesFile returns cli-executable correctly`() {
    val project = ProjectBuilder.builder().withProjectDir(testProjectDir.root).build()

    testProjectDir.newFile("sentry.properties").apply { writeText("cli.executable=vim") }

    assertEquals(
      "vim",
      searchCliInPropertiesFile(dirProp(project.projectDir), dirProp(project.rootDir)),
    )
  }

  @Test
  fun `searchCliInPropertiesFile ignores other fields`() {
    val project = ProjectBuilder.builder().withProjectDir(testProjectDir.root).build()

    testProjectDir.newFile("sentry.properties").apply { writeText("another=field") }

    assertNull(searchCliInPropertiesFile(dirProp(project.projectDir), dirProp(project.rootDir)))
  }

  @Test
  fun `searchCliInPropertiesFile returns null for empty file`() {
    val project = ProjectBuilder.builder().withProjectDir(testProjectDir.root).build()

    testProjectDir.newFile("sentry.properties")

    assertNull(searchCliInPropertiesFile(dirProp(project.projectDir), dirProp(project.rootDir)))
  }

  @Test
  fun `searchCliInPropertiesFile returns null for missing file`() {
    val project = ProjectBuilder.builder().withProjectDir(testProjectDir.root).build()

    assertNull(searchCliInPropertiesFile(dirProp(project.projectDir), dirProp(project.rootDir)))
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["mac", "aarch64"])
  fun `getCliTarget on mac aarch64 returns darwin-arm64`() {
    assertThat(getCliTarget()).isEqualTo("darwin-arm64")
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["mac", "x86_64"])
  fun `getCliTarget on mac x86_64 returns darwin-x64`() {
    assertThat(getCliTarget()).isEqualTo("darwin-x64")
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["linux", "amd64"])
  fun `getCliTarget on linux amd64 returns linux-x64`() {
    assertThat(getCliTarget(testProjectDir.newFolder())).isEqualTo("linux-x64")
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["linux", "aarch64"])
  fun `getCliTarget on linux aarch64 returns linux-arm64`() {
    assertThat(getCliTarget(testProjectDir.newFolder())).isEqualTo("linux-arm64")
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["linux", "amd64"])
  fun `getCliTarget on musl linux returns the musl build`() {
    val libDir =
      testProjectDir.newFolder().apply { File(this, "ld-musl-x86_64.so.1").createNewFile() }

    assertThat(getCliTarget(libDir)).isEqualTo("linux-x64-musl")
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["linux", "armV7"])
  fun `getCliTarget on linux armV7 returns null`() {
    assertThat(getCliTarget()).isNull()
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["Windows 11", "amd64"])
  fun `getCliTarget on windows amd64 returns windows-x64`() {
    assertThat(getCliTarget()).isEqualTo("windows-x64.exe")
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["Windows 11", "aarch64"])
  fun `getCliTarget on windows aarch64 returns windows-arm64`() {
    assertThat(getCliTarget()).isEqualTo("windows-arm64.exe")
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["Windows 11", "x86"])
  fun `getCliTarget on 32-bit windows returns null`() {
    assertThat(getCliTarget()).isNull()
  }

  @Test
  @WithSystemProperty(["os.name", "os.arch"], ["¯\\_(ツ)_/¯", "amd64"])
  fun `getCliTarget on an unknown platform returns null`() {
    assertThat(getCliTarget()).isNull()
  }

  @Test
  fun `every target has a pinned checksum`() {
    val properties = Properties()
    SentryCliProvider::class.java.getResourceAsStream("sentry-cli.properties")!!.use {
      properties.load(it)
    }

    assertThat(properties.stringPropertyNames())
      .containsAtLeastElementsIn(CLASSIFIERS.keys.map { "sentry-$it.gz" })
  }

  @Test
  fun `the CLI archive resolves from the project's repositories without adding one`() {
    val project = ProjectBuilder.builder().build()

    val dependency = project.cliArchive("linux-x64-musl").dependencies.single()

    assertThat(dependency).isInstanceOf(ExternalModuleDependency::class.java)
    dependency as ExternalModuleDependency
    assertThat("${dependency.group}:${dependency.name}:${dependency.version}")
      .isEqualTo("io.sentry:sentry-cli:${BuildConfig.CliVersion}")
    assertThat(dependency.artifacts).isEmpty()
    assertThat(project.repositories).isEmpty()
    assertThat(project.buildscript.repositories).isEmpty()
  }

  @Test
  fun `the CLI archive of each target resolves to its variant in the module metadata`() {
    val repository = publishCli(testProjectDir.newFolder())

    val resolved =
      CLASSIFIERS.keys.associateWith { target ->
        val project = ProjectBuilder.builder().build()
        // ProjectBuilder inherits plugin-build's dependency verification, which can't know the
        // test CLI.
        project.gradle.startParameter.dependencyVerificationMode = DependencyVerificationMode.OFF
        project.repositories.maven { it.url = repository.toURI() }
        project.cliArchive(target).singleFile.name
      }

    assertThat(resolved)
      .containsExactlyEntriesIn(
        CLASSIFIERS.mapValues { "sentry-cli-${BuildConfig.CliVersion}-${it.value}.gz" }
      )
  }

  /** Writes the CLI in the layout getsentry/toolkit publishes to Maven Central. */
  private fun publishCli(repository: File): File {
    val version = BuildConfig.CliVersion
    val dir = File(repository, "io/sentry/sentry-cli/$version").apply { mkdirs() }
    File(dir, "sentry-cli-$version.pom")
      .writeText(
        "<project><!-- do_not_remove: published-with-gradle-metadata -->" +
          "<modelVersion>4.0.0</modelVersion><groupId>io.sentry</groupId>" +
          "<artifactId>sentry-cli</artifactId><version>$version</version>" +
          "<packaging>pom</packaging></project>"
      )
    val variants =
      CLASSIFIERS.entries.joinToString(",") { (target, classifier) ->
        val name = "sentry-cli-$version-$classifier.gz"
        File(dir, name).writeText(classifier)
        val parts = target.removeSuffix(".exe").split("-")
        val os = if (parts[0] == "darwin") "macos" else parts[0]
        val arch = if (parts[1] == "x64") "x86-64" else "aarch64"
        val libc = parts.getOrNull(2)?.let { ""","io.sentry.cli.libc":"$it"""" }.orEmpty()
        """{"name":"$classifier","attributes":{"org.gradle.native.operatingSystem":"$os",""" +
          """"org.gradle.native.architecture":"$arch"$libc},""" +
          """"files":[{"name":"$name","url":"$name"}]}"""
      }
    File(dir, "sentry-cli-$version.module")
      .writeText(
        """{"formatVersion":"1.1","component":{"group":"io.sentry","module":"sentry-cli",""" +
          """"version":"$version"},"variants":[$variants]}"""
      )
    return repository
  }

  companion object {
    /** The Maven classifier of each target, as getsentry/toolkit publishes them. */
    private val CLASSIFIERS =
      mapOf(
        "darwin-arm64" to "osx-aarch_64",
        "darwin-x64" to "osx-x86_64",
        "linux-arm64" to "linux-aarch_64",
        "linux-arm64-musl" to "linux-aarch_64-musl",
        "linux-x64" to "linux-x86_64",
        "linux-x64-musl" to "linux-x86_64-musl",
        "windows-arm64.exe" to "windows-aarch_64",
        "windows-x64.exe" to "windows-x86_64",
      )
  }
}
