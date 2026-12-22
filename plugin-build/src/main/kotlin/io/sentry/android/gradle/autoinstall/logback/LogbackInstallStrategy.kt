package io.sentry.android.gradle.autoinstall.logback

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class LogbackInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_LOGBACK_ID

  override val minSupportedThirdPartyVersion: SemVer
    get() = MIN_SUPPORTED_VERSION

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(6, 25, 2)

  companion object Registrar : InstallStrategyRegistrar {
    private const val LOGBACK_GROUP = "ch.qos.logback"
    private const val LOGBACK_ID = "logback-classic"
    internal const val SENTRY_LOGBACK_ID = "sentry-logback"

    private val MIN_SUPPORTED_VERSION = SemVer(1, 0, 0)

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<LogbackInstallStrategy>("$LOGBACK_GROUP:$LOGBACK_ID", sentryVersion)
    }
  }
}
