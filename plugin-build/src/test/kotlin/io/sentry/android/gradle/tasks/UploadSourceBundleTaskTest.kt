package io.sentry.android.gradle.tasks

import io.sentry.android.gradle.cliExecutableProvider
import io.sentry.android.gradle.sourcecontext.UploadSourceBundleTask
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.gradle.api.Project
import org.gradle.api.tasks.TaskProvider
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UploadSourceBundleTaskTest {

  @get:Rule val tempDir = TemporaryFolder()

  @Test
  fun `cli-executable is set correctly`() {
    val project = createProject()

    val sourceBundleDir = File(project.buildDir, "dummy/folder")
    val task: TaskProvider<UploadSourceBundleTask> =
      project.tasks.register("testUploadSourceBundle", UploadSourceBundleTask::class.java) {
        it.configureCliPaths(project)
        it.sourceBundleDir.set(sourceBundleDir)
        it.autoUploadSourceContext.set(true)
      }

    val args = task.get().computeCommandLineArgs()

    assertTrue(args.any { it.contains("sentry-cli") })
    assertTrue("debug-files" in args)
    assertTrue("upload" in args)
    assertTrue("--type=jvm" in args)
    assertTrue(sourceBundleDir.absolutePath in args)

    assertFalse("--no-upload" in args)
    assertFalse("--org" in args)
    assertFalse("--project" in args)
    assertFalse("--log-level=debug" in args)
  }

  @Test
  fun `--auto-upload is set correctly`() {
    val project = createProject()

    val sourceBundleDir = File(project.buildDir, "dummy/folder")
    val task: TaskProvider<UploadSourceBundleTask> =
      project.tasks.register("testUploadSourceBundle", UploadSourceBundleTask::class.java) {
        it.configureCliPaths(project)
        it.sourceBundleDir.set(sourceBundleDir)
        it.autoUploadSourceContext.set(false)
      }

    val args = task.get().computeCommandLineArgs()

    assertTrue("--no-upload" in args)
  }

  @Test
  fun `--log-level=debug is set correctly`() {
    val project = createProject()

    val sourceBundleDir = File(project.buildDir, "dummy/folder")
    val task: TaskProvider<UploadSourceBundleTask> =
      project.tasks.register("testUploadSourceBundle", UploadSourceBundleTask::class.java) {
        it.configureCliPaths(project)
        it.sourceBundleDir.set(sourceBundleDir)
        it.autoUploadSourceContext.set(true)
        it.debug.set(true)
      }

    val args = task.get().computeCommandLineArgs()

    assertTrue("--log-level=debug" in args)
  }

  @Test
  fun `with sentryAuthToken sets SENTRY_AUTH_TOKEN`() {
    val project = createProject()
    val sourceBundleDir = File(project.buildDir, "dummy/folder")

    val task: TaskProvider<UploadSourceBundleTask> =
      project.tasks.register("testUploadSourceBundle", UploadSourceBundleTask::class.java) {
        it.sourceBundleDir.set(sourceBundleDir)
        it.autoUploadSourceContext.set(true)
        it.sentryAuthToken.set("<token>")
      }

    val env = task.get().cliEnvironment()

    assertEquals("<token>", env["SENTRY_AUTH_TOKEN"])
  }

  @Test
  fun `with sentryUrl sets SENTRY_URL`() {
    val project = createProject()
    val sourceBundleDir = File(project.buildDir, "dummy/folder")

    val task: TaskProvider<UploadSourceBundleTask> =
      project.tasks.register("testUploadSourceBundle", UploadSourceBundleTask::class.java) {
        it.configureCliPaths(project)
        it.sourceBundleDir.set(sourceBundleDir)
        it.autoUploadSourceContext.set(true)
        it.sentryUrl.set("https://some-host.sentry.io")
      }

    val env = task.get().cliEnvironment()

    assertEquals("https://some-host.sentry.io", env["SENTRY_URL"])
  }

  @Test
  fun `with sentryOrganization sets SENTRY_ORG`() {
    val project = createProject()
    val sourceBundleDir = File(project.buildDir, "dummy/folder")

    val task: TaskProvider<UploadSourceBundleTask> =
      project.tasks.register("testUploadSourceBundle", UploadSourceBundleTask::class.java) {
        it.configureCliPaths(project)
        it.sourceBundleDir.set(sourceBundleDir)
        it.autoUploadSourceContext.set(true)
        it.sentryOrganization.set("dummy-org")
      }

    val env = task.get().cliEnvironment()

    assertEquals("dummy-org", env["SENTRY_ORG"])
  }

  @Test
  fun `with sentryProject sets SENTRY_PROJECT`() {
    val project = createProject()
    val sourceBundleDir = File(project.buildDir, "dummy/folder")

    val task: TaskProvider<UploadSourceBundleTask> =
      project.tasks.register("testUploadSourceBundle", UploadSourceBundleTask::class.java) {
        it.configureCliPaths(project)
        it.sourceBundleDir.set(sourceBundleDir)
        it.autoUploadSourceContext.set(true)
        it.sentryProject.set("dummy-proj")
      }

    val env = task.get().cliEnvironment()

    assertEquals("dummy-proj", env["SENTRY_PROJECT"])
  }

  private fun createProject(): Project {
    with(ProjectBuilder.builder().build()) {
      plugins.apply("io.sentry.android.gradle")
      return this
    }
  }

  private fun SentryCliExecTask.configureCliPaths(project: Project) {
    cliExecutable.set(project.cliExecutableProvider())
    buildDirectory.set(project.layout.buildDirectory)
  }
}
