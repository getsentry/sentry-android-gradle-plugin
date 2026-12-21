package io.sentry.android.gradle.util

import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class CliFailureReasonTest(
  private val exitCode: Int,
  private val stdErr: String,
  private val expectedReason: CliFailureReason,
) {

  @Test
  fun `parses reason from exit code and stderr`() {
    val reason = CliFailureReason.from(exitCode, "somethingsomething\n$stdErr")

    assertEquals(expectedReason, reason)
  }

  companion object {
    @Parameterized.Parameters(name = "{2} ({0})")
    @JvmStatic
    fun parameters() =
      listOf(
        arrayOf(
          30,
          "Error: Failed to get chunk upload options: 404 Not Found",
          CliFailureReason.OUTDATED,
        ),
        arrayOf(
          30,
          "Error: Failed to get chunk upload options: 404 Not Found\n" +
            "  Endpoint: /api/0/organizations/o/chunk-upload/\n" +
            "  The requested resource does not exist",
          CliFailureReason.UNKNOWN,
        ),
        arrayOf(
          22,
          "Error: Could not auto-detect organization and project.",
          CliFailureReason.MISSING_ORG_OR_PROJECT,
        ),
        arrayOf(13, "Error: Request blocked", CliFailureReason.URL_MISMATCH),
        arrayOf(12, "Error: Auth token rejected", CliFailureReason.INVALID_TOKEN),
        arrayOf(
          30,
          "Error: Failed to get chunk upload options: 401 Unauthorized",
          CliFailureReason.INVALID_TOKEN,
        ),
        arrayOf(252, "No flag registered for --no-wait", CliFailureReason.INCOMPATIBLE_CLI),
        arrayOf(
          2,
          "error: unexpected argument '--no-wait' found",
          CliFailureReason.INCOMPATIBLE_CLI,
        ),
        arrayOf(1, "Error: we don't do that here", CliFailureReason.UNKNOWN),
      )
  }
}
