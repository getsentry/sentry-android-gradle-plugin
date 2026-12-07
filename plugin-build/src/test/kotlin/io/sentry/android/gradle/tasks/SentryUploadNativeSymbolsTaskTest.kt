package io.sentry.android.gradle.tasks

import io.sentry.android.gradle.cliExecutableProvider
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Test

class SentryUploadNativeSymbolsTaskTest {

  @Test
  fun `cli-executable is set correctly`() {
    val project = createProject()
    val task =
      createTestTask(project) {
        it.includeNativeSources.set(false)
        it.variantName.set("debug")
        it.autoUploadNativeSymbol.set(true)
      }

    val args = task.computeCommandLineArgs()

    assertTrue(args.any { it.contains("sentry-cli") })
    assertTrue("debug-files" in args)
    assertTrue("upload" in args)
    val path = File(project.buildDir, "intermediates/merged_native_libs/debug").absolutePath
    assertTrue(path in args)
    assertFalse("--include-sources" in args)
    assertFalse("--log-level=debug" in args)
  }

  @Test
  fun `--auto-upload is set correctly`() {
    val project = createProject()
    val task =
      createTestTask(project) {
        it.includeNativeSources.set(false)
        it.variantName.set("debug")
        it.autoUploadNativeSymbol.set(false)
      }

    val args = task.computeCommandLineArgs()

    assertTrue("--no-upload" in args)
  }

  @Test
  fun `--log-level=debug is set correctly`() {
    val project = createProject()
    val task =
      createTestTask(project) {
        it.includeNativeSources.set(false)
        it.variantName.set("debug")
        it.autoUploadNativeSymbol.set(false)
        it.debug.set(true)
      }

    val args = task.computeCommandLineArgs()

    assertTrue("--log-level=debug" in args)
  }

  @Test
  fun `--include-sources is set correctly`() {
    val project = createProject()
    val task =
      createTestTask(project) {
        it.includeNativeSources.set(true)
        it.variantName.set("debug")
        it.autoUploadNativeSymbol.set(true)
      }

    val args = task.computeCommandLineArgs()

    assertTrue("--include-sources" in args)
  }

  @Test
  fun `with sentryOrganization sets SENTRY_ORG`() {
    val project = createProject()
    val task =
      createTestTask(project) {
        it.sentryOrganization.set("dummy-org")
        it.includeNativeSources.set(true)
        it.variantName.set("debug")
        it.autoUploadNativeSymbol.set(true)
      }

    val env = task.cliEnvironment()

    assertEquals("dummy-org", env["SENTRY_ORG"])
  }

  @Test
  fun `with sentryProject sets SENTRY_PROJECT`() {
    val project = createProject()
    val task =
      createTestTask(project) {
        it.sentryProject.set("dummy-proj")
        it.includeNativeSources.set(true)
        it.variantName.set("debug")
        it.autoUploadNativeSymbol.set(true)
      }

    val env = task.cliEnvironment()

    assertEquals("dummy-proj", env["SENTRY_PROJECT"])
  }

  @Test
  fun `with sentryUrl sets SENTRY_URL`() {
    val project = createProject()
    val task =
      createTestTask(project) {
        it.sentryUrl.set("https://some-host.sentry.io")
        it.includeNativeSources.set(true)
        it.variantName.set("debug")
        it.autoUploadNativeSymbol.set(true)
      }

    val env = task.cliEnvironment()

    assertEquals("https://some-host.sentry.io", env["SENTRY_URL"])
  }

  private fun createProject(): Project {
    with(ProjectBuilder.builder().build()) {
      plugins.apply("io.sentry.android.gradle")
      return this
    }
  }

  private fun createTestTask(
    project: Project,
    block: (SentryUploadNativeSymbolsTask) -> Unit = {},
  ): SentryUploadNativeSymbolsTask =
    project.tasks
      .register("testUploadNativeSymbols", SentryUploadNativeSymbolsTask::class.java) {
        it.cliExecutable.set(project.cliExecutableProvider())
        it.buildDirectory.set(project.layout.buildDirectory)
        block(it)
      }
      .get()
}
