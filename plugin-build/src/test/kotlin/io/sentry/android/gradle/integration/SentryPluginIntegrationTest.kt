package io.sentry.android.gradle.integration

import io.sentry.BuildConfig
import io.sentry.android.gradle.verifySourceContextId
import io.sentry.android.gradle.withDummyComposeFile
import java.io.File
import kotlin.test.assertEquals
import org.gradle.testkit.runner.TaskOutcome
import org.gradle.util.GradleVersion
import org.junit.Assume.assumeFalse
import org.junit.Test

class SentryPluginIntegrationTest :
  BaseSentryPluginTest(BuildConfig.AgpVersion, GradleVersion.current().version) {

  @Test
  fun uploadWithoutSentryCliProperties() {
    assumeFalse(
      "Integration test server endpoint is not set",
      System.getenv("SENTRY_URL").isNullOrBlank(),
    )
    sentryPropertiesFile.writeText("")
    applyAutoUploadProguardMappingWithCredentials()

    val build = runner.appendArguments(":app:assembleRelease").build()

    assertEquals(
      build.task(":app:uploadSentryProguardMappingsRelease")?.outcome,
      TaskOutcome.SUCCESS,
    )
  }

  @Test
  fun uploadSentryProguardMappingsIntegration() {
    assumeFalse(
      "Integration test server endpoint is not set",
      System.getenv("SENTRY_URL").isNullOrBlank(),
    )
    applyAutoUploadProguardMapping()

    val build = runner.appendArguments(":app:assembleRelease").build()

    assertEquals(
      build.task(":app:uploadSentryProguardMappingsRelease")?.outcome,
      TaskOutcome.SUCCESS,
    )
  }

  @Test
  fun uploadNativeSymbols() {
    assumeFalse(
      "Integration test server endpoint is not set",
      System.getenv("SENTRY_URL").isNullOrBlank(),
    )
    applyUploadNativeSymbols()
    // AGP only merges native libraries, which the task uploads, for a variant that has some.
    File(testProjectDir.root, "app/src/main/jniLibs/arm64-v8a/libdummy.so").apply {
      parentFile.mkdirs()
      writeText("not a real library")
    }

    val build = runner.appendArguments(":app:assembleRelease").build()

    assertEquals(
      build.task(":app:uploadSentryNativeSymbolsForRelease")?.outcome,
      TaskOutcome.SUCCESS,
    )
  }

  @Test
  fun uploadSourceContexts() {
    assumeFalse(
      "Integration test server endpoint is not set",
      System.getenv("SENTRY_URL").isNullOrBlank(),
    )
    applyUploadSourceContexts()

    testProjectDir.withDummyComposeFile()
    val uploadedIdRegex = """DIF\s+[│|]\s+(\w+-\w+-\w+-\w+-\w+)""".toRegex()

    val build = runner.appendArguments(":app:assembleRelease").build()

    assertEquals(build.task(":app:sentryUploadSourceBundleRelease")?.outcome, TaskOutcome.SUCCESS)

    val uploadedId = uploadedIdRegex.find(build.output)?.groupValues?.get(1)
    val bundledId = verifySourceContextId(testProjectDir.root).toString()
    assertEquals(uploadedId, bundledId)
  }

  @Test
  fun uploadSizeAnalysisWithAssembleRelease() {
    assumeFalse(
      "Integration test server endpoint is not set",
      System.getenv("SENTRY_URL").isNullOrBlank(),
    )
    applySizeAnalysis()

    val build = runner.appendArguments(":app:assembleRelease").build()

    assertEquals(build.task(":app:uploadSentryApkRelease")?.outcome, TaskOutcome.SUCCESS)
  }

  private fun applyAutoUploadProguardMapping() {
    appBuildFile.appendText(
      // language=Groovy
      """
                dependencies {
                    implementation 'androidx.fragment:fragment:1.3.5'
                }

                sentry {
                  debug = true
                  includeProguardMapping = true
                  autoUploadProguardMapping = true
                  uploadNativeSymbols = false
                  tracingInstrumentation {
                    enabled = false
                  }
                }
            """
        .trimIndent()
    )
  }

  private fun applyAutoUploadProguardMappingWithCredentials() {
    appBuildFile.appendText(
      // language=Groovy
      """
                sentry {
                  debug = true
                  includeProguardMapping = true
                  autoUploadProguardMapping = true
                  uploadNativeSymbols = false
                  org = 'sentry-sdks'
                  projectName = 'sentry-android'
                  authToken = '<token>'
                  tracingInstrumentation {
                    enabled = false
                  }
                }
            """
        .trimIndent()
    )
  }

  private fun applyUploadNativeSymbols() {
    appBuildFile.appendText(
      // language=Groovy
      """
                sentry {
                  autoUploadProguardMapping = false
                  uploadNativeSymbols = true
                  tracingInstrumentation {
                    enabled = false
                  }
                }
            """
        .trimIndent()
    )
  }

  private fun applyUploadSourceContexts() {
    appBuildFile.appendText(
      // language=Groovy
      """
                sentry {
                  debug = true
                  includeSourceContext = true
                  includeProguardMapping = false
                  tracingInstrumentation {
                    enabled = false
                  }
                }
            """
        .trimIndent()
    )
  }

  private fun applySizeAnalysis() {
    appBuildFile.appendText(
      // language=Groovy
      """
                sentry {
                  debug = true
                  includeProguardMapping = false
                  sizeAnalysis {
                    enabled = true
                  }
                }
            """
        .trimIndent()
    )
  }
}
