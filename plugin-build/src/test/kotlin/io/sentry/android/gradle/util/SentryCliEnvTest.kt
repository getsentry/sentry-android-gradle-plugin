package io.sentry.android.gradle.util

import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SentryCliEnvTest {

  @get:Rule val tempDir = TemporaryFolder()

  private val noEnv: (String) -> String? = { null }

  private fun propertiesFile(content: String): File =
    tempDir.newFile("sentry.properties").apply { writeText(content.trimIndent()) }

  @Test
  fun `maps sentry properties to the CLI environment`() {
    val file =
      propertiesFile(
        """
        defaults.org=props-org
        defaults.project=props-project
        defaults.url=https://props.sentry.invalid/
        auth.token=props-token
        cli.executable=/opt/sentry
        """
      )

    val env = SentryCliEnv.resolve(file, null, null, null, null, noEnv)

    assertThat(env)
      .containsAtLeast(
        "SENTRY_ORG",
        "props-org",
        "SENTRY_PROJECT",
        "props-project",
        "SENTRY_URL",
        "https://props.sentry.invalid/",
        "SENTRY_AUTH_TOKEN",
        "props-token",
        "SENTRY_FORCE_ENV_TOKEN",
        "1",
      )
  }

  @Test
  fun `plugin configuration wins over sentry properties`() {
    val file = propertiesFile("defaults.org=props-org\nauth.token=props-token")

    val env = SentryCliEnv.resolve(file, "ext-org", "ext-project", null, "ext-token", noEnv)

    assertThat(env).containsEntry("SENTRY_ORG", "ext-org")
    assertThat(env).containsEntry("SENTRY_PROJECT", "ext-project")
    assertThat(env).containsEntry("SENTRY_AUTH_TOKEN", "ext-token")
  }

  @Test
  fun `the build environment wins over sentry properties`() {
    val file = propertiesFile("defaults.org=props-org\nauth.token=props-token")
    val buildEnv = mapOf("SENTRY_ORG" to "env-org", "SENTRY_AUTH_TOKEN" to "env-token")

    val env = SentryCliEnv.resolve(file, null, null, null, null, buildEnv::get)

    assertThat(env).doesNotContainKey("SENTRY_ORG")
    assertThat(env).doesNotContainKey("SENTRY_AUTH_TOKEN")
    assertThat(env).doesNotContainKey("SENTRY_FORCE_ENV_TOKEN")
  }

  @Test
  fun `turns off the CLI update check`() {
    val env = SentryCliEnv.resolve(null, null, null, null, null, noEnv)

    assertThat(env).containsExactly("SENTRY_CLI_NO_UPDATE_CHECK", "1")
  }
}
