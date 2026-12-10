package io.sentry.android.gradle.util

enum class CliFailureReason(val message: (taskName: String) -> String) {
  OUTDATED({
    """
    The task '$it' hit a non-existing endpoint on Sentry.
    Most likely you have to update your self-hosted Sentry version to get all of the latest features.
        """
      .trimIndent()
  }),
  MISSING_ORG_OR_PROJECT({
    """
    An organization and a project slug are required. You might want to provide them via the 'sentry.properties' file:
    ```
    defaults.org=my-org
    defaults.project=my-project
    ```

    or via configuring the 'sentry' gradle plugin extension:
    ```
    sentry {
      org.set("my-org")
      projectName.set("my-project")
    }
    ```
        """
      .trimIndent()
  }),
  URL_MISMATCH({
    """
    The auth token was not issued by the Sentry server the task '$it' talks to. If you use a self-hosted Sentry, provide its url via the 'sentry.properties' file:
    ```
    defaults.url=https://mysentry.invalid/
    ```

    or via configuring the 'sentry' gradle plugin extension:
    ```
    sentry {
      url.set("https://mysentry.invalid/")
    }
    ```
        """
      .trimIndent()
  }),
  INVALID_TOKEN({
    """
    An API request has failed due to an invalid token. Please provide a valid token with required permissions.
        """
      .trimIndent()
  }),
  INCOMPATIBLE_CLI({
    """
    The Sentry CLI rejected the arguments of task '$it'. This plugin needs Sentry CLI v4: if 'cli.executable' in your 'sentry.properties' points to a sentry-cli v3 binary, update it or remove it.
        """
      .trimIndent()
  }),
  UNKNOWN({
    """
    An error occurred while executing task '$it'. Please check the detailed Sentry CLI output above.
        """
      .trimIndent()
  });

  companion object {
    // https://cli.sentry.dev/exit-codes/
    private const val NOT_AUTHENTICATED = 10
    private const val TOKEN_INVALID = 12
    private const val HOST_SCOPE = 13
    private const val MISSING_CONTEXT = 22
    private const val API_ERROR = 30
    private const val INVALID_ARGUMENT = 252

    // sentry-cli v3 is a clap app, which prints this for an argument it doesn't know.
    private val V3_ARGUMENT_ERROR =
      Regex("""error: (unexpected argument|unrecognized subcommand)""")

    // Sentry sends this detail for a missing org or project, and an empty body for an unknown
    // route.
    private const val RESOURCE_DOES_NOT_EXIST = "The requested resource does not exist"

    fun from(exitCode: Int, errOut: String): CliFailureReason =
      when {
        exitCode in NOT_AUTHENTICATED..TOKEN_INVALID -> INVALID_TOKEN
        exitCode == HOST_SCOPE -> URL_MISMATCH
        exitCode == MISSING_CONTEXT -> MISSING_ORG_OR_PROJECT
        exitCode == API_ERROR && "401 Unauthorized" in errOut -> INVALID_TOKEN
        exitCode == API_ERROR && "404 Not Found" in errOut && RESOURCE_DOES_NOT_EXIST !in errOut ->
          OUTDATED
        exitCode == INVALID_ARGUMENT -> INCOMPATIBLE_CLI
        V3_ARGUMENT_ERROR.containsMatchIn(errOut) -> INCOMPATIBLE_CLI
        else -> UNKNOWN
      }
  }
}
