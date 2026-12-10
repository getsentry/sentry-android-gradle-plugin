package io.sentry.android.gradle.autoinstall.fragment

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class FragmentInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_FRAGMENT_ID

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(5, 1, 0)

  companion object Registrar : InstallStrategyRegistrar {
    private const val FRAGMENT_GROUP = "androidx.fragment"
    private const val FRAGMENT_ID = "fragment"
    internal const val SENTRY_FRAGMENT_ID = "sentry-android-fragment"

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<FragmentInstallStrategy>(
        "$FRAGMENT_GROUP:$FRAGMENT_ID",
        sentryVersion,
      )
    }
  }
}
