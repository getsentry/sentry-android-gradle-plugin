package io.sentry.android.gradle.tasks

import com.google.common.truth.Truth.assertThat
import io.sentry.BuildConfig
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
  fun `cli path points into the Gradle user home cache`() {
    val project = createProject()

    val task: TaskProvider<TestTask> =
      project.tasks.register("testTask", TestTask::class.java) { it.asSentryCliExec() }

    val cli = File(task.get().computeCommandLineArgs().first { "sentry-cli" in it })

    assertThat(cli.parentFile)
      .isEqualTo(
        File(project.gradle.gradleUserHomeDir, "caches/sentry-cli/${BuildConfig.CliVersion}")
      )
    assertThat(cli.name).isEqualTo("sentry-${SentryCliProvider.getCliTarget()}")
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
