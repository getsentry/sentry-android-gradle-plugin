package io.sentry.android.gradle.tasks

import io.sentry.android.gradle.SentryPropertiesFileProvider
import io.sentry.android.gradle.SentryTasksProvider.capitalized
import io.sentry.android.gradle.extensions.SentryPluginExtension
import io.sentry.android.gradle.telemetry.SentryTelemetryService
import io.sentry.android.gradle.telemetry.withSentryTelemetry
import io.sentry.android.gradle.util.asSentryCliExec
import io.sentry.android.gradle.util.hookWithAssembleTasks
import io.sentry.android.gradle.util.info
import io.sentry.gradle.common.SentryVariant
import java.io.File
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskProvider
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Uploads should not be cached")
abstract class SentryUploadNativeSymbolsTask : SentryCliExecTask() {

  init {
    description = "Uploads native symbols to Sentry"
  }

  @get:Input abstract val autoUploadNativeSymbol: Property<Boolean>

  @get:Input abstract val includeNativeSources: Property<Boolean>

  @get:Internal abstract val variantName: Property<String>

  override fun getArguments(args: MutableList<String>) {
    args.add("debug-files")
    args.add("upload")
    // Sentry CLI v4 waits for Sentry to process the upload when it runs in CI.
    args.add("--no-wait")

    if (!autoUploadNativeSymbol.get()) {
      args.add("--no-upload")
    }

    args.add(nativeLibsDir().absolutePath)

    // Only include sources if includeNativeSources is enabled, as this is opt-in feature
    if (includeNativeSources.get()) {
      args.add("--include-sources")
    }
  }

  // eg absoluteProjectFolderPath/build/intermediates/merged_native_libs/{variantName}
  // where {variantName} could be debug/release...
  internal fun nativeLibsDir(): File =
    File(buildDirectory.get().asFile, "intermediates/merged_native_libs/${variantName.get()}")

  companion object {
    fun register(
      project: Project,
      extension: SentryPluginExtension,
      sentryTelemetryProvider: Provider<SentryTelemetryService>,
      variantName: String,
      debug: Property<Boolean>,
      sentryProperties: String?,
      sentryOrg: Provider<String>,
      sentryProject: Provider<String>,
      sentryAuthToken: Property<String>,
      sentryUrl: Property<String>,
      includeNativeSources: Property<Boolean>,
      autoUploadNativeSymbols: Property<Boolean>,
      taskSuffix: String = "",
    ): TaskProvider<SentryUploadNativeSymbolsTask> {
      val uploadSentryNativeSymbolsTask =
        project.tasks.register(
          "uploadSentryNativeSymbolsFor$taskSuffix",
          SentryUploadNativeSymbolsTask::class.java,
        ) { task ->
          task.workingDir(project.rootDir)
          task.debug.set(debug)
          task.autoUploadNativeSymbol.set(autoUploadNativeSymbols)
          task.sentryProperties.set(sentryProperties?.let { file -> project.file(file) })
          task.includeNativeSources.set(includeNativeSources)
          task.variantName.set(variantName)
          task.sentryOrganization.set(sentryOrg)
          task.sentryProject.set(sentryProject)
          task.sentryAuthToken.set(sentryAuthToken)
          task.sentryUrl.set(sentryUrl)
          task.sentryTelemetryService.set(sentryTelemetryProvider)
          task.asSentryCliExec()
          task.withSentryTelemetry(extension, sentryTelemetryProvider)
          // sentry-cli v3 uploaded nothing for a missing path, but Sentry CLI v4 fails, and a
          // variant without native libraries has no such directory.
          task.onlyIf { (it as SentryUploadNativeSymbolsTask).nativeLibsDir().exists() }
        }
      return uploadSentryNativeSymbolsTask
    }
  }
}

fun SentryVariant.configureNativeSymbolsTask(
  project: Project,
  extension: SentryPluginExtension,
  sentryTelemetryProvider: Provider<SentryTelemetryService>,
  sentryOrg: String?,
  sentryProject: String?,
) {
  if (!isDebuggable && extension.uploadNativeSymbols.get()) {
    val sentryProps = SentryPropertiesFileProvider.getPropertiesFilePath(project, this)
    // Setup the task to upload native symbols task after the assembling task
    val uploadSentryNativeSymbolsTask =
      SentryUploadNativeSymbolsTask.register(
        project = project,
        extension = extension,
        sentryTelemetryProvider = sentryTelemetryProvider,
        variantName = name,
        debug = extension.debug,
        sentryProperties = sentryProps,
        autoUploadNativeSymbols = extension.autoUploadNativeSymbols,
        includeNativeSources = extension.includeNativeSources,
        sentryOrg = sentryOrg?.let { project.provider { it } } ?: extension.org,
        sentryProject = sentryProject?.let { project.provider { it } } ?: extension.projectName,
        sentryAuthToken = extension.authToken,
        sentryUrl = extension.url,
        taskSuffix = name.capitalized,
      )
    uploadSentryNativeSymbolsTask.hookWithAssembleTasks(project, this)
  } else {
    project.logger.info { "uploadSentryNativeSymbols won't be executed" }
  }
}
