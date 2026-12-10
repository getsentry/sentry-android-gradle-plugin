package io.sentry.android.gradle.tasks

import io.sentry.android.gradle.telemetry.SentryTelemetryService
import io.sentry.android.gradle.util.SentryCliEnv
import io.sentry.android.gradle.util.info
import io.sentry.android.gradle.util.setSentryPipelineEnv
import org.apache.tools.ant.taskdefs.condition.Os
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "abstract task, should not be used directly")
abstract class SentryCliExecTask : Exec() {

  @get:Input @get:Optional abstract val debug: Property<Boolean>

  @get:InputFile
  @get:Optional
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val sentryProperties: RegularFileProperty

  @get:Input @get:Optional abstract val sentryOrganization: Property<String>

  @get:Input @get:Optional abstract val sentryProject: Property<String>

  @get:Input @get:Optional abstract val sentryAuthToken: Property<String>

  @get:Input @get:Optional abstract val sentryUrl: Property<String>

  @get:Internal abstract val sentryTelemetryService: Property<SentryTelemetryService>

  /** `cli.executable` from `sentry.properties`, which replaces the CLI that the plugin resolves. */
  @get:Internal @get:Optional abstract val cliExecutable: Property<String>

  /** The CLI binary, so that a task's cache key depends on its content but not its path. */
  @get:InputFiles
  @get:PathSensitive(PathSensitivity.NONE)
  abstract val cliFile: ConfigurableFileCollection

  @get:Internal abstract val buildDirectory: DirectoryProperty

  override fun exec() {
    computeCommandLineArgs().let {
      commandLine(it)
      logger.info { "cli args: $it" }
    }
    cliEnvironment().forEach { (name, value) -> environment(name, value) }
    setSentryPipelineEnv()
    super.exec()
  }

  abstract fun getArguments(args: MutableList<String>)

  /** Computes the full list of arguments for the task */
  fun computeCommandLineArgs(): List<String> {
    val args = mutableListOf<String>()
    if (Os.isFamily(Os.FAMILY_WINDOWS)) {
      args.add(0, "cmd")
      args.add(1, "/c")
    }

    args.add(cliExecutable.orNull ?: cliFile.files.singleOrNull()?.absolutePath ?: "sentry")
    if (debug.getOrElse(false)) {
      args.add("--log-level=debug")
    }

    getArguments(args)

    return args
  }

  internal fun cliEnvironment(): Map<String, String> =
    SentryCliEnv.resolve(
      propertiesFile = sentryProperties.orNull?.asFile,
      org = sentryOrganization.orNull,
      project = sentryProject.orNull,
      url = sentryUrl.orNull,
      authToken = sentryAuthToken.orNull,
    ) + sentryTelemetryService.orNull?.cliEnvironment().orEmpty()
}
