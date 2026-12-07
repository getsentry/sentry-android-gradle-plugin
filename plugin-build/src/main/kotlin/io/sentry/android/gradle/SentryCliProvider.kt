@file:Suppress("UnstableApiUsage")

package io.sentry.android.gradle

import io.sentry.BuildConfig
import io.sentry.android.gradle.SentryCliValueSource.Params
import io.sentry.android.gradle.SentryPlugin.Companion.logger
import io.sentry.android.gradle.util.GradleVersions
import io.sentry.android.gradle.util.SentryCliEnv
import io.sentry.android.gradle.util.error
import io.sentry.android.gradle.util.info
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.Properties
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional

internal object SentryCliProvider {

  internal const val CLI_DOWNLOAD_URL = "https://downloads.sentry-cdn.com/sentry-cli"
  private const val CONNECT_TIMEOUT_MS = 30_000
  private const val READ_TIMEOUT_MS = 60_000

  /**
   * Return the Sentry CLI executable path to use for the given project: `cli.executable` from a
   * `sentry.properties` file, or else the path that the CLI for this host is downloaded to. The
   * download itself happens later, in [maybeDownloadCli], when a task runs.
   */
  @JvmStatic
  fun getSentryCliPath(
    projectDir: DirectoryProperty,
    rootDir: DirectoryProperty,
    cliCacheDir: DirectoryProperty,
  ): String {
    searchCliInPropertiesFile(projectDir, rootDir)?.let {
      logger.info { "Using cli.executable from sentry.properties: $it" }
      return it
    }

    val target = getCliTarget()
    if (target != null) {
      return getCliDownloadPath(cliCacheDir, target).absolutePath
    }

    logger.error {
      "Sentry CLI ${BuildConfig.CliVersion} has no build for " +
        "${System.getProperty("os.name")} ${System.getProperty("os.arch")}. Falling back to " +
        "invoking `sentry` from the PATH. Set cli.executable in sentry.properties to use another " +
        "Sentry CLI v4 binary."
    }
    return "sentry"
  }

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

  internal fun getCliDownloadPath(cliCacheDir: DirectoryProperty, target: String): File =
    cliCacheDir.get().dir(BuildConfig.CliVersion).file("sentry-$target").asFile

  /**
   * Downloads the Sentry CLI to [cliPath] if it is the download path for this host and nothing is
   * there yet.
   */
  @Synchronized
  internal fun maybeDownloadCli(cliCacheDir: DirectoryProperty, cliPath: String) {
    val target = getCliTarget() ?: return
    val cli = getCliDownloadPath(cliCacheDir, target)
    if (cli.absolutePath == File(cliPath).absolutePath && !cli.exists()) {
      downloadCli(target, cli)
    }
  }

  internal fun downloadCli(
    target: String,
    destination: File,
    baseUrl: String = CLI_DOWNLOAD_URL,
    checksums: Properties = cliChecksums(),
  ) {
    val asset = "sentry-$target.gz"
    val expectedChecksum =
      checksums.getProperty(asset)
        ?: throw GradleException("No checksum for Sentry CLI asset $asset")
    val url = "$baseUrl/${BuildConfig.CliVersion}/$asset"
    val dir = destination.parentFile
    if (!dir.isDirectory && !dir.mkdirs()) {
      throw GradleException("Could not create the Sentry CLI cache directory $dir")
    }

    logger.lifecycle("Downloading Sentry CLI ${BuildConfig.CliVersion} from $url")
    val compressed = File.createTempFile("sentry-$target", ".gz.tmp", dir)
    val binary = File.createTempFile("sentry-$target", ".tmp", dir)
    try {
      val checksum =
        try {
          fetch(url, compressed)
        } catch (e: IOException) {
          throw GradleException(
            "Failed to download Sentry CLI ${BuildConfig.CliVersion} from $url: ${e.message}. " +
              "To use a Sentry CLI v4 binary that is already on this machine, set " +
              "cli.executable in sentry.properties.",
            e,
          )
        }
      if (!checksum.equals(expectedChecksum, ignoreCase = true)) {
        throw GradleException(
          "The Sentry CLI downloaded from $url has SHA-256 $checksum, expected $expectedChecksum"
        )
      }
      GZIPInputStream(compressed.inputStream()).use { input ->
        binary.outputStream().use { output -> input.copyTo(output) }
      }
      binary.setExecutable(true)
      try {
        Files.move(binary.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE)
      } catch (e: IOException) {
        // Another build process may have finished the same download first.
        if (!destination.exists()) {
          throw e
        }
      }
    } finally {
      compressed.delete()
      binary.delete()
    }
  }

  private fun cliChecksums(): Properties =
    Properties().apply {
      SentryCliProvider::class.java.getResourceAsStream("sentry-cli.properties")?.use(::load)
    }

  /** Downloads [url] to [destination] and returns the SHA-256 of what it wrote, in hex. */
  private fun fetch(url: String, destination: File): String {
    val connection = URI(url).toURL().openConnection() as HttpURLConnection
    connection.connectTimeout = CONNECT_TIMEOUT_MS
    connection.readTimeout = READ_TIMEOUT_MS
    try {
      if (connection.responseCode != HttpURLConnection.HTTP_OK) {
        throw IOException("HTTP ${connection.responseCode}")
      }
      val digest = MessageDigest.getInstance("SHA-256")
      DigestInputStream(connection.inputStream, digest).use { input ->
        destination.outputStream().use { output -> input.copyTo(output) }
      }
      return digest.digest().joinToString("") { "%02x".format(it) }
    } finally {
      connection.disconnect()
    }
  }
}

abstract class SentryCliValueSource : ValueSource<String, Params> {
  interface Params : ValueSourceParameters {
    @get:Input val projectDir: DirectoryProperty

    @get:Input val rootProjDir: DirectoryProperty

    @get:Input val cliCacheDir: DirectoryProperty
  }

  override fun obtain(): String? {
    return SentryCliProvider.getSentryCliPath(
      parameters.projectDir,
      parameters.rootProjDir,
      parameters.cliCacheDir,
    )
  }
}

fun Project.cliExecutableProvider(): Provider<String> {
  // config-cache compatible way to retrieve the cli path, it properly gets invalidated when
  // e.g. switching branches
  return providers.of(SentryCliValueSource::class.java) {
    it.parameters.projectDir.set(layout.projectDirectory)
    it.parameters.rootProjDir.set(getIsolatedRootProjectDir())
    it.parameters.cliCacheDir.set(cliCacheDir())
  }
}

/** Downloaded CLIs are shared by every build of this Gradle user home. */
internal fun Project.cliCacheDir(): File = File(gradle.gradleUserHomeDir, "caches/sentry-cli")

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

    @get:Input val cliCacheDir: DirectoryProperty

    @get:Input @get:Optional val url: Property<String>

    @get:Input @get:Optional val authToken: Property<String>

    @get:Input @get:Optional val propertiesFilePath: Property<String>
  }

  override fun obtain(): String? {
    return try {
      val cliPath =
        SentryCliProvider.getSentryCliPath(
          parameters.projectDir,
          parameters.rootProjDir,
          parameters.cliCacheDir,
        )
      // Tasks that never run the CLI also look up the org, so this doesn't download the CLI.
      if (File(cliPath).isAbsolute && !File(cliPath).exists()) {
        return null
      }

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
    it.parameters.cliCacheDir.set(cliCacheDir())
    url?.let { value -> it.parameters.url.set(value) }
    authToken?.let { value -> it.parameters.authToken.set(value) }
    propertiesFilePath?.let { value -> it.parameters.propertiesFilePath.set(value) }
  }
}
