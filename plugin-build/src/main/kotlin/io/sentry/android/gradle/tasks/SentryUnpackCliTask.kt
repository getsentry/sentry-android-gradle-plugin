package io.sentry.android.gradle.tasks

import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * Unpacks the Sentry CLI archive that Gradle resolved, after checking it against [archiveChecksum].
 */
@DisableCachingByDefault(because = "Unpacking is cheaper than a build cache round trip")
abstract class SentryUnpackCliTask : DefaultTask() {

  init {
    description = "Unpacks the Sentry CLI binary for this machine"
  }

  @get:InputFiles
  @get:PathSensitive(PathSensitivity.NONE)
  abstract val archive: ConfigurableFileCollection

  /**
   * The SHA-256 that the plugin pins, checked even when the build has no dependency verification.
   */
  @get:Input abstract val archiveChecksum: Property<String>

  @get:OutputFile abstract val cliFile: RegularFileProperty

  @TaskAction
  fun unpack() {
    val archive = archive.singleFile
    val digest = MessageDigest.getInstance("SHA-256")
    DigestInputStream(archive.inputStream(), digest).use {
      it.copyTo(OutputStream.nullOutputStream())
    }
    val checksum = digest.digest().joinToString("") { "%02x".format(it) }
    if (!checksum.equals(archiveChecksum.get(), ignoreCase = true)) {
      throw GradleException(
        "The Sentry CLI archive $archive has SHA-256 $checksum, but this plugin expects " +
          "${archiveChecksum.get()}. Run the build with --refresh-dependencies to download it again."
      )
    }
    val cli = cliFile.get().asFile
    GZIPInputStream(archive.inputStream()).use { input ->
      cli.outputStream().use { output -> input.copyTo(output) }
    }
    cli.setExecutable(true)
  }
}
