package io.sentry.android.gradle.autoinstall.okhttp

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class OkHttpInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_OKHTTP_ID

  override val minSupportedThirdPartyVersion: SemVer
    get() = MIN_SUPPORTED_VERSION

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(7, 0, 0)

  companion object Registrar : InstallStrategyRegistrar {
    private const val OKHTTP_GROUP = "com.squareup.okhttp3"
    private const val OKHTTP_ID = "okhttp"
    internal const val SENTRY_OKHTTP_ID = "sentry-okhttp"

    private val MIN_SUPPORTED_VERSION = SemVer(3, 13, 0)

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<OkHttpInstallStrategy>("$OKHTTP_GROUP:$OKHTTP_ID", sentryVersion)
    }
  }
}
