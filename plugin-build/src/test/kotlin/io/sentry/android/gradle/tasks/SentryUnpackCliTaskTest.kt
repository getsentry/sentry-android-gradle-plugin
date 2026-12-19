package io.sentry.android.gradle.tasks

import com.google.common.truth.Truth.assertThat
import java.io.File
import java.security.MessageDigest
import java.util.zip.GZIPOutputStream
import kotlin.test.assertFailsWith
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SentryUnpackCliTaskTest {

  @get:Rule val tempDir = TemporaryFolder()

  @Test
  fun `unpacks an archive whose checksum matches`() {
    val archive = gzip("#!/bin/sh")
    val task = createTask(archive, sha256(archive))

    task.unpack()

    val cli = task.cliFile.get().asFile
    assertThat(cli.readText()).isEqualTo("#!/bin/sh")
    assertThat(cli.canExecute()).isTrue()
  }

  @Test
  fun `rejects an archive whose checksum does not match`() {
    val task = createTask(gzip("not the CLI"), "0".repeat(64))

    val error = assertFailsWith<GradleException> { task.unpack() }

    assertThat(error).hasMessageThat().contains("--refresh-dependencies")
    assertThat(task.cliFile.get().asFile.exists()).isFalse()
  }

  private fun createTask(archive: File, checksum: String): SentryUnpackCliTask {
    val project = ProjectBuilder.builder().withProjectDir(tempDir.newFolder()).build()
    return project.tasks
      .register("unpackSentryCli", SentryUnpackCliTask::class.java) {
        it.archive.from(archive)
        it.archiveChecksum.set(checksum)
        it.cliFile.set(project.layout.buildDirectory.file("sentry/cli/sentry"))
      }
      .get()
      .also { it.cliFile.get().asFile.parentFile.mkdirs() }
  }

  private fun gzip(content: String): File =
    tempDir.newFile().also { file ->
      GZIPOutputStream(file.outputStream()).use { it.write(content.toByteArray()) }
    }

  private fun sha256(file: File): String =
    MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") {
      "%02x".format(it)
    }
}
