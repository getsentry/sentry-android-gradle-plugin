package io.sentry.android.gradle.autoinstall.spring

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class Spring6InstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_SPRING_6_ID

  override val minSupportedThirdPartyVersion: SemVer
    get() = MIN_SUPPORTED_VERSION

  override val maxSupportedThirdPartyVersion: SemVer
    get() = MAX_SUPPORTED_VERSION

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(6, 7, 0)

  companion object Registrar : InstallStrategyRegistrar {
    private const val SPRING_GROUP = "org.springframework"
    private const val SPRING_6_ID = "spring-core"
    internal const val SENTRY_SPRING_6_ID = "sentry-spring-jakarta"

    private val MIN_SUPPORTED_VERSION = SemVer(6, 0, 0)
    private val MAX_SUPPORTED_VERSION = SemVer(6, 9999, 9999)

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<Spring6InstallStrategy>("$SPRING_GROUP:$SPRING_6_ID", sentryVersion)
    }
  }
}
