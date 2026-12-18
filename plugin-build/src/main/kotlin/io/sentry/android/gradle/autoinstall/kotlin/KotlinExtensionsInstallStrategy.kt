package io.sentry.android.gradle.autoinstall.kotlin

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class KotlinExtensionsInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_KOTLIN_EXTENSIONS_ID

  override val minSupportedThirdPartyVersion: SemVer
    get() = MIN_SUPPORTED_VERSION

  // prior versions would cause circular dependencies
  // due to having kotlin coroutines as implementation dependency
  override val minSupportedSentryVersion: SemVer
    get() = SemVer(6, 25, 2)

  companion object Registrar : InstallStrategyRegistrar {
    private const val KOTLINX_GROUP = "org.jetbrains.kotlinx"
    private const val KOTLIN_COROUTINES_ID = "kotlinx-coroutines-core"
    internal const val SENTRY_KOTLIN_EXTENSIONS_ID = "sentry-kotlin-extensions"

    private val MIN_SUPPORTED_VERSION = SemVer(1, 6, 1)

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<KotlinExtensionsInstallStrategy>(
        "$KOTLINX_GROUP:$KOTLIN_COROUTINES_ID",
        sentryVersion,
      )
    }
  }
}
