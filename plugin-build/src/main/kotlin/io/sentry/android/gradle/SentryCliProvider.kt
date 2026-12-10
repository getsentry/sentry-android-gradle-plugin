@file:Suppress("UnstableApiUsage")

package io.sentry.android.gradle

import io.sentry.BuildConfig
import io.sentry.android.gradle.SentryCliValueSource.Params
import io.sentry.android.gradle.SentryPlugin.Companion.logger
import io.sentry.android.gradle.tasks.SentryUnpackCliTask
import io.sentry.android.gradle.util.GradleVersions
import io.sentry.android.gradle.util.SentryCliEnv
import io.sentry.android.gradle.util.error
import io.sentry.android.gradle.util.info
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.Properties
import java.util.concurrent.TimeUnit
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.Configuration
import org.gradle.api.attributes.Attribute
import org.gradle.api.file.Directory
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskProvider
import org.gradle.nativeplatform.MachineArchitecture
import org.gradle.nativeplatform.OperatingSystemFamily

internal object SentryCliProvider {

  internal const val CLI_GROUP = "io.sentry"
  internal const val CLI_MODULE = "sentry-cli"
  internal const val UNPACK_TASK_NAME = "unpackSentryCli"

  internal fun getSentryPropertiesPath(
    projectDir: DirectoryProperty,
    rootDir: DirectoryProperty,
  ): String? =
    listOf(projectDir.file("sentry.properties"), rootDir.file("sentry.properties"))
      .map { it.get().asFile }
      .firstOrNull(File::exists)
      ?.path

  internal fun searchCliInPropertiesFile(
    projectDir: DirectoryProperty,
    rootDir: DirectoryProperty,
  ): String? {
    return getSentryPropertiesPath(projectDir, rootDir)?.let { propertiesFile ->
      runCatching {
          Properties().apply { load(FileInputStream(propertiesFile)) }.getProperty("cli.executable")
        }
        .getOrNull()
    }
  }

  /** The name of the Sentry CLI release binary for this host, or null if there is none. */
  internal fun getCliTarget(libDir: File = File("/lib")): String? {
    val osName = System.getProperty("os.name").lowercase(Locale.ROOT)
    val arch =
      when (System.getProperty("os.arch")) {
        "amd64",
        "x86_64" -> "x64"
        "arm64",
        "aarch64" -> "arm64"
        else -> return null
      }
    return when {
      "mac" in osName -> "darwin-$arch"
      "linux" in osName -> if (isMusl(libDir)) "linux-$arch-musl" else "linux-$arch"
      "win" in osName -> "windows-$arch.exe"
      else -> null
    }
  }

  private fun isMusl(libDir: File): Boolean =
    libDir.listFiles()?.any { it.name.startsWith("ld-musl-") } == true

  /** The SHA-256 that this plugin pins for the CLI archive of [target]. */
  internal fun getCliChecksum(target: String): String =
    Properties()
      .apply {
        SentryCliProvider::class.java.getResourceAsStream("sentry-cli.properties")?.use(::load)
      }
      .getProperty("sentry-$target.gz")
      ?: throw GradleException("No checksum for Sentry CLI asset sentry-$target.gz")

  /** The Gradle attribute that the CLI's module metadata sets on its musl builds. */
  internal val LIBC_ATTRIBUTE: Attribute<String> =
    Attribute.of("io.sentry.cli.libc", String::class.java)
}

/**
 * Resolves the CLI archive for [target] from the repositories this project already resolves its
 * dependencies from, such as Maven Central. The plugin adds no repository. The CLI's Gradle module
 * metadata has one variant per build, which Gradle picks by the OS, architecture and libc
 * attributes.
 */
internal fun Project.cliArchive(target: String): Configuration {
  val parts = target.removeSuffix(".exe").split("-")
  val os = if (parts[0] == "darwin") OperatingSystemFamily.MACOS else parts[0]
  val arch = if (parts[1] == "x64") MachineArchitecture.X86_64 else MachineArchitecture.ARM64
  val libc = parts.getOrNull(2)
  return configurations
    .detachedConfiguration(
      dependencies.create(
        "${SentryCliProvider.CLI_GROUP}:${SentryCliProvider.CLI_MODULE}:${BuildConfig.CliVersion}"
      )
    )
    .apply {
      attributes { attributes ->
        attributes.attribute(
          OperatingSystemFamily.OPERATING_SYSTEM_ATTRIBUTE,
          objects.named(OperatingSystemFamily::class.java, os),
        )
        attributes.attribute(
          MachineArchitecture.ARCHITECTURE_ATTRIBUTE,
          objects.named(MachineArchitecture::class.java, arch),
        )
        libc?.let { attributes.attribute(SentryCliProvider.LIBC_ATTRIBUTE, it) }
      }
    }
}

/** Where [SentryUnpackCliTask] puts the CLI binary for this host. */
internal fun Project.unpackedCliFile(target: String): Provider<RegularFile> =
  layout.buildDirectory.file(
    if (target.endsWith(".exe")) "sentry/cli/sentry.exe" else "sentry/cli/sentry"
  )

/** Registers the task that unpacks the CLI binary for this host, if the CLI has a build for it. */
internal fun Project.registerUnpackCliTask() {
  val target = SentryCliProvider.getCliTarget() ?: return
  if (SentryCliProvider.UNPACK_TASK_NAME in tasks.names) {
    return
  }
  tasks.register(SentryCliProvider.UNPACK_TASK_NAME, SentryUnpackCliTask::class.java) {
    it.archive.from(cliArchive(target))
    it.archiveChecksum.set(SentryCliProvider.getCliChecksum(target))
    it.cliFile.set(unpackedCliFile(target))
  }
}

/**
 * The task that [registerUnpackCliTask] registered, or null when the CLI has no build for this
 * host.
 */
internal fun Project.unpackCliTask(): TaskProvider<SentryUnpackCliTask>? {
  if (SentryCliProvider.UNPACK_TASK_NAME in tasks.names) {
    return tasks.named(SentryCliProvider.UNPACK_TASK_NAME, SentryUnpackCliTask::class.java)
  }
  logger.error {
    "Sentry CLI ${BuildConfig.CliVersion} has no build for " +
      "${System.getProperty("os.name")} ${System.getProperty("os.arch")}. Falling back to " +
      "invoking `sentry` from the PATH. Set cli.executable in sentry.properties to use another " +
      "Sentry CLI v4 binary."
  }
  return null
}

abstract class SentryCliValueSource : ValueSource<String, Params> {
  interface Params : ValueSourceParameters {
    @get:Input val projectDir: DirectoryProperty

    @get:Input val rootProjDir: DirectoryProperty
  }

  override fun obtain(): String? {
    return SentryCliProvider.searchCliInPropertiesFile(
        parameters.projectDir,
        parameters.rootProjDir,
      )
      ?.also { logger.info { "Using cli.executable from sentry.properties: $it" } }
  }
}

/** `cli.executable` from the project's `sentry.properties`, if it sets one. */
fun Project.cliExecutableProvider(): Provider<String> {
  // config-cache compatible way to retrieve the cli path, it properly gets invalidated when
  // e.g. switching branches
  return providers.of(SentryCliValueSource::class.java) {
    it.parameters.projectDir.set(layout.projectDirectory)
    it.parameters.rootProjDir.set(getIsolatedRootProjectDir())
  }
}

private fun Project.getIsolatedRootProjectDir(): Directory {
  return if (GradleVersions.CURRENT >= GradleVersions.VERSION_8_8) {
    isolated.rootProject.projectDirectory
  } else {
    rootProject.layout.projectDirectory
  }
}

/**
 * Resolves the default Sentry organization by running `sentry info`. Implemented as a ValueSource
 * so the external process is started in a configuration-cache compatible way; querying the returned
 * provider during task execution keeps the process off the configuration phase.
 */
abstract class SentryOrgValueSource : ValueSource<String, SentryOrgValueSource.Params> {
  interface Params : ValueSourceParameters {
    @get:Input val projectDir: DirectoryProperty

    @get:Input val rootProjDir: DirectoryProperty

    @get:Input @get:Optional val unpackedCliPath: Property<String>

    @get:Input @get:Optional val url: Property<String>

    @get:Input @get:Optional val authToken: Property<String>

    @get:Input @get:Optional val propertiesFilePath: Property<String>
  }

  override fun obtain(): String? {
    return try {
      // Tasks that never run the CLI also look up the org, so this only uses a CLI that a task
      // already unpacked and never resolves one.
      val cliPath =
        SentryCliProvider.searchCliInPropertiesFile(parameters.projectDir, parameters.rootProjDir)
          ?: parameters.unpackedCliPath.orNull?.takeIf { File(it).exists() }
          ?: return null

      val processBuilder =
        ProcessBuilder(cliPath, "--log-level=error", "info", "--no-defaults")
          .redirectErrorStream(true)
      processBuilder
        .environment()
        .putAll(
          SentryCliEnv.resolve(
            propertiesFile = parameters.propertiesFilePath.orNull?.let(::File),
            org = null,
            project = null,
            url = parameters.url.orNull,
            authToken = parameters.authToken.orNull,
          )
        )
      processBuilder.environment()["SENTRY_PIPELINE"] =
        "sentry-gradle-plugin/${BuildConfig.Version}"

      val process = processBuilder.start()
      // Wait with the timeout before reading the output: reading first would block indefinitely if
      // the process hangs (e.g. a network stall), bypassing the timeout. `info` output is small and
      // bounded, so it cannot fill the pipe buffer and stall the process before we read it here.
      if (!process.waitFor(CLI_INFO_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
        process.destroyForcibly()
        return null
      }
      if (process.exitValue() != 0) {
        return null
      }
      val output = process.inputStream.bufferedReader().readText()
      ORG_REGEX.find(output)?.groupValues?.getOrNull(1)?.takeUnless { it == "-" }
    } catch (t: Throwable) {
      logger.info { "Failed to fetch default org from the Sentry CLI: ${t.message}" }
      null
    }
  }

  companion object {
    private val ORG_REGEX = Regex("""(?m)Default Organization: (.*)$""")
    private const val CLI_INFO_TIMEOUT_SECONDS = 5L
  }
}

fun Project.defaultOrgProvider(
  url: String?,
  authToken: String?,
  propertiesFilePath: String?,
): Provider<String> {
  return providers.of(SentryOrgValueSource::class.java) {
    it.parameters.projectDir.set(layout.projectDirectory)
    it.parameters.rootProjDir.set(getIsolatedRootProjectDir())
    SentryCliProvider.getCliTarget()?.let { target ->
      it.parameters.unpackedCliPath.set(unpackedCliFile(target).map { file -> file.asFile.path })
    }
    url?.let { value -> it.parameters.url.set(value) }
    authToken?.let { value -> it.parameters.authToken.set(value) }
    propertiesFilePath?.let { value -> it.parameters.propertiesFilePath.set(value) }
  }
}
