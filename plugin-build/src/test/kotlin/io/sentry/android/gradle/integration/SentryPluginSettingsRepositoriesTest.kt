package io.sentry.android.gradle.integration

import com.google.common.truth.Truth.assertThat
import io.sentry.BuildConfig
import io.sentry.android.gradle.util.SkipOnForksRule
import io.sentry.android.gradle.withDummyKtFile
import org.gradle.testkit.runner.TaskOutcome.SUCCESS
import org.gradle.util.GradleVersion
import org.junit.Rule
import org.junit.Test

class SentryPluginSettingsRepositoriesTest :
  BaseSentryPluginTest(BuildConfig.AgpVersion, GradleVersion.current().version) {

  @get:Rule val skipOnForksRule = SkipOnForksRule()

  override val declareProjectRepositories = false

  @Test
  fun `resolves the CLI from the settings repositories with FAIL_ON_PROJECT_REPOS`() {
    appBuildFile.writeText(
      // language=Groovy
      """
            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig false
              }
            }

            sentry {
              includeSourceContext = true
              autoUploadSourceContext = false
              autoUploadProguardMapping = false
              org = "sentry-sdks"
              projectName = "sentry-android"
            }
            """
        .trimIndent()
    )
    testProjectDir.withDummyKtFile()

    val result = runner.appendArguments("app:sentryBundleSourcesRelease").build()

    assertThat(result.task(":app:unpackSentryCli")?.outcome).isEqualTo(SUCCESS)
    assertThat(result.task(":app:sentryBundleSourcesRelease")?.outcome).isEqualTo(SUCCESS)
  }
}
