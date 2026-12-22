package io.sentry.android.gradle.autoinstall.timber

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class TimberInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_TIMBER_ID

  override val minSupportedThirdPartyVersion: SemVer
    get() = MIN_SUPPORTED_VERSION

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(3, 0, 0)

  companion object Registrar : InstallStrategyRegistrar {
    private const val TIMBER_GROUP = "com.jakewharton.timber"
    private const val TIMBER_ID = "timber"
    internal const val SENTRY_TIMBER_ID = "sentry-android-timber"
    private val MIN_SUPPORTED_VERSION = SemVer(4, 6, 0)

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<TimberInstallStrategy>("$TIMBER_GROUP:$TIMBER_ID", sentryVersion)
    }
  }
}
