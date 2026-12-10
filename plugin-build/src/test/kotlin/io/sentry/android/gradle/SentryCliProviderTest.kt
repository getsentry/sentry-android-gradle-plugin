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
      .containsAtLeastElementsIn(TARGETS.map { "sentry-$it.gz" })
  }

  @Test
  fun `every target has a Maven classifier`() {
    assertThat(TARGETS.map(SentryCliProvider::getCliClassifier))
      .containsExactly(
        "osx-aarch_64",
        "osx-x86_64",
        "linux-aarch_64",
        "linux-aarch_64-musl",
        "linux-x86_64",
        "linux-x86_64-musl",
        "windows-aarch_64",
        "windows-x86_64",
      )
      .inOrder()
  }

  @Test
  fun `the CLI archive resolves from the project's repositories without adding one`() {
    val project = ProjectBuilder.builder().build()

    val dependency = project.cliArchive("linux-x64-musl").dependencies.single()

    assertThat(dependency).isInstanceOf(ExternalModuleDependency::class.java)
    dependency as ExternalModuleDependency
    assertThat("${dependency.group}:${dependency.name}:${dependency.version}")
      .isEqualTo("io.sentry:sentry-cli:${BuildConfig.CliVersion}")
    assertThat(dependency.artifacts.map { "${it.classifier}@${it.extension}" })
      .containsExactly("linux-x86_64-musl@gz")
    assertThat(project.repositories).isEmpty()
    assertThat(project.buildscript.repositories).isEmpty()
  }

  companion object {
    private val TARGETS =
      listOf(
        "darwin-arm64",
        "darwin-x64",
        "linux-arm64",
        "linux-arm64-musl",
        "linux-x64",
        "linux-x64-musl",
        "windows-arm64.exe",
        "windows-x64.exe",
      )
  }
}
