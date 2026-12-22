package io.sentry.android.gradle.autoinstall.spring

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class Spring5InstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_SPRING_5_ID

  override val minSupportedThirdPartyVersion: SemVer
    get() = MIN_SUPPORTED_VERSION

  override val maxSupportedThirdPartyVersion: SemVer
    get() = MAX_SUPPORTED_VERSION

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(4, 1, 0)

  companion object Registrar : InstallStrategyRegistrar {
    private const val SPRING_GROUP = "org.springframework"
    private const val SPRING_5_ID = "spring-core"
    internal const val SENTRY_SPRING_5_ID = "sentry-spring"

    private val MIN_SUPPORTED_VERSION = SemVer(5, 1, 2)
    private val MAX_SUPPORTED_VERSION = SemVer(5, 9999, 9999)

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<Spring5InstallStrategy>("$SPRING_GROUP:$SPRING_5_ID", sentryVersion)
    }
  }
}
