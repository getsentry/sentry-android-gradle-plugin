package io.sentry.android.gradle.autoinstall.spring

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class SpringBoot4InstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_SPRING_BOOT_4_ID

  override val minSupportedThirdPartyVersion: SemVer
    get() = MIN_SUPPORTED_VERSION

  override val maxSupportedThirdPartyVersion: SemVer
    get() = MAX_SUPPORTED_VERSION

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(8, 21, 0)

  companion object Registrar : InstallStrategyRegistrar {
    private const val SPRING_GROUP = "org.springframework.boot"
    private const val SPRING_BOOT_4_ID = "spring-boot"
    internal const val SENTRY_SPRING_BOOT_4_ID = "sentry-spring-boot-4"

    private val MIN_SUPPORTED_VERSION = SemVer(4, 0, 0, "M1")
    private val MAX_SUPPORTED_VERSION = SemVer(4, 9999, 9999)

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<SpringBoot4InstallStrategy>(
        "$SPRING_GROUP:$SPRING_BOOT_4_ID",
        sentryVersion,
      )
    }
  }
}
