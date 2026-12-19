package io.sentry.android.gradle.tasks

import com.google.common.truth.Truth.assertThat
import io.sentry.android.gradle.SentryCliProvider
import io.sentry.android.gradle.cliExecutableProvider
import io.sentry.android.gradle.util.asSentryCliExec
import java.io.File
import org.gradle.api.Project
import org.gradle.api.tasks.TaskProvider
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SentryCliExecTaskTest {

  @get:Rule val tempDir = TemporaryFolder()

  @Test
  fun `the CLI comes from the unpack task`() {
    val project = createProject()

    val task: TaskProvider<TestTask> =
      project.tasks.register("testTask", TestTask::class.java) { it.asSentryCliExec() }

    val cli = File(task.get().computeCommandLineArgs().last())

    assertThat(cli).isEqualTo(project.file("build/sentry/cli/${cli.name}"))
    assertThat(task.get().cliFile.buildDependencies.getDependencies(task.get()).map { it.name })
      .containsExactly(SentryCliProvider.UNPACK_TASK_NAME)
  }

  @Test
  fun `cli executable from sentry properties replaces the resolved CLI`() {
    val project = createProject()
    val cli = tempDir.newFile("sentry")
    project.file("sentry.properties").writeText("cli.executable=${cli.absolutePath}")

    val task: TaskProvider<TestTask> =
      project.tasks.register("testTask", TestTask::class.java) { it.asSentryCliExec() }

    assertThat(task.get().computeCommandLineArgs().last()).isEqualTo(cli.absolutePath)
    assertThat(task.get().cliFile.files).containsExactly(cli)
    assertThat(task.get().cliFile.buildDependencies.getDependencies(task.get())).isEmpty()
  }

  @Test
  fun `--log-level=debug is set correctly`() {
    val project = createProject()

    val task: TaskProvider<TestTask> =
      project.tasks.register("testTask", TestTask::class.java) {
        it.cliExecutable.set(project.cliExecutableProvider())
        it.debug.set(true)
      }

    val args = task.get().computeCommandLineArgs()

    assertThat(args).contains("--log-level=debug")
  }

  @Test
  fun `the extension wins over sentry properties`() {
    val project = createProject()
    val propertiesFile =
      tempDir.newFile("sentry.properties").apply { writeText("defaults.org=props-org") }
    val task: TaskProvider<TestTask> =
      project.tasks.register("testTask", TestTask::class.java) {
        it.sentryProperties.set(propertiesFile)
        it.sentryOrganization.set("extension-org")
      }

    val env = task.get().cliEnvironment()

    assertThat(env).containsEntry("SENTRY_ORG", "extension-org")
    assertThat(env).doesNotContainKey("SENTRY_PROPERTIES")
  }

  private fun createProject(): Project {
    with(ProjectBuilder.builder().build()) {
      plugins.apply("io.sentry.android.gradle")
      return this
    }
  }

  abstract class TestTask : SentryCliExecTask() {
    override fun getArguments(args: MutableList<String>) {
      // no-op
    }
  }
}
