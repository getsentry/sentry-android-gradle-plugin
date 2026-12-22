package io.sentry.android.gradle.autoinstall.compose

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class ComposeInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_COMPOSE_ID

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(6, 7, 0)

  override val minSupportedThirdPartyVersion: SemVer
    get() = SemVer(1, 0, 0)

  companion object Registrar : InstallStrategyRegistrar {

    internal const val SENTRY_COMPOSE_ID = "sentry-compose-android"

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<ComposeInstallStrategy>(
        "androidx.compose.runtime:runtime",
        sentryVersion,
      )
    }
  }
}
