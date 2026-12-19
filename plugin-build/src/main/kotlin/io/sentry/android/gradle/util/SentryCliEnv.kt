package io.sentry.android.gradle.util

import io.sentry.android.gradle.SentryPlugin
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Builds the environment for a Sentry CLI process. CLI v4 takes its server, credentials and
 * defaults only from the environment, its own config and `.sentryclirc`, and doesn't read
 * `sentry.properties`, so the plugin passes the `sentry.properties` values on in the environment.
 */
internal object SentryCliEnv {

  /** `sentry.properties` keys and the CLI environment variable each one maps to. */
  private val PROPERTIES_TO_ENV =
    linkedMapOf(
      "defaults.org" to "SENTRY_ORG",
      "defaults.project" to "SENTRY_PROJECT",
      "defaults.url" to "SENTRY_URL",
      "auth.token" to "SENTRY_AUTH_TOKEN",
    )

  /** Read by the plugin itself, not by the CLI. */
  private const val CLI_EXECUTABLE = "cli.executable"

  private const val MIGRATION_GUIDE = "https://cli.sentry.dev/migrating-from-v3/#configuration"

  private val warnedFiles = ConcurrentHashMap.newKeySet<String>()

  /**
   * Values from the plugin configuration win, as CLI arguments did with sentry-cli v3. Values from
   * [propertiesFile] apply only when the build environment doesn't already set the variable, as
   * sentry-cli v3 preferred environment variables over its config files.
   */
  fun resolve(
    propertiesFile: File?,
    org: String?,
    project: String?,
    url: String?,
    authToken: String?,
    systemEnv: (String) -> String? = System::getenv,
  ): Map<String, String> {
    val fromFile = propertiesFile?.let(::readProperties).orEmpty()
    val explicit =
      mapOf(
        "SENTRY_ORG" to org,
        "SENTRY_PROJECT" to project,
        "SENTRY_URL" to url,
        "SENTRY_AUTH_TOKEN" to authToken,
      )

    val env = mutableMapOf<String, String>()
    PROPERTIES_TO_ENV.forEach { (key, name) ->
      val value = explicit[name] ?: fromFile[key]?.takeIf { systemEnv(name) == null }
      value?.let { env[name] = it }
    }
    // A stored `sentry auth login` beats SENTRY_AUTH_TOKEN unless this is set, but a token that
    // the build configures should win, as `--auth-token` did with sentry-cli v3.
    if ("SENTRY_AUTH_TOKEN" in env) {
      env["SENTRY_FORCE_ENV_TOKEN"] = "1"
    }
    // The plugin pins the CLI version, so it shouldn't suggest upgrading it.
    env["SENTRY_CLI_NO_UPDATE_CHECK"] = "1"
    return env
  }

  private fun readProperties(file: File): Map<String, String> {
    val properties = PropertiesUtil.loadMaybe(file) ?: return emptyMap()
    val keys = properties.stringPropertyNames()
    val ignored = keys - PROPERTIES_TO_ENV.keys - CLI_EXECUTABLE
    if (ignored.isNotEmpty() && warnedFiles.add(file.absolutePath)) {
      SentryPlugin.logger.warn {
        "Sentry CLI v4 doesn't read sentry.properties, so the Sentry Gradle plugin passes " +
          "${PROPERTIES_TO_ENV.keys.joinToString()} on to it. These keys in $file have no " +
          "equivalent and are ignored: ${ignored.sorted().joinToString()}. " +
          "See $MIGRATION_GUIDE"
      }
    }
    return keys.associateWith { properties.getProperty(it) }
  }
}
