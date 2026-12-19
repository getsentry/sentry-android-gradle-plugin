package io.sentry.android.gradle.util

import io.sentry.BuildConfig
import io.sentry.android.gradle.cliExecutableProvider
import io.sentry.android.gradle.tasks.SentryCliExecTask
import io.sentry.android.gradle.unpackCliTask
import io.sentry.android.gradle.util.CliFailureReason.OUTDATED
import java.io.ByteArrayOutputStream
import java.io.File
import org.gradle.api.GradleException
import org.gradle.process.ExecSpec

fun ExecSpec.setSentryPipelineEnv() {
  environment("SENTRY_PIPELINE", "sentry-gradle-plugin/${BuildConfig.Version}")
}

/**
 * An ext function for tasks that wrap sentry-cli, which provides common error handling. Must be
 * called at configuration phase (=when registering a task).
 */
fun SentryCliExecTask.asSentryCliExec() {
  val cliExecutableOverride = project.cliExecutableProvider().orNull
  if (cliExecutableOverride != null) {
    cliExecutable.set(cliExecutableOverride)
    File(cliExecutableOverride).takeIf { it.isAbsolute }?.let { cliFile.from(it) }
  } else {
    project.unpackCliTask()?.let { task -> cliFile.from(task.flatMap { it.cliFile }) }
  }
  buildDirectory.set(project.layout.buildDirectory)

  isIgnoreExitValue = true
  // this is a workaround, otherwise doFirst is not needed
  // https://github.com/gradle/gradle/issues/16535
  doFirst { errorOutput = ByteArrayOutputStream() }

  doLast {
    val err = errorOutput.toString()
    val exitValue = executionResult.orNull?.exitValue ?: 0
    if (exitValue != 0) {
      when (val reason = CliFailureReason.from(exitValue, err)) {
        OUTDATED -> logger.warn { reason.message(name) }
        else -> {
          logger.lifecycle(err)
          throw SentryCliException(reason, name)
        }
      }
    } else if (err.isNotEmpty()) {
      logger.lifecycle(err)
    }
  }
}

open class SentryCliException(val reason: CliFailureReason, name: String) :
  GradleException(reason.message(name))
