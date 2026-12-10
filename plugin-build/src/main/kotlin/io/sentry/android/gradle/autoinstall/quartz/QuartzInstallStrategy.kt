package io.sentry.android.gradle.autoinstall.quartz

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class QuartzInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_QUARTZ_ID

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(6, 30, 0)

  companion object Registrar : InstallStrategyRegistrar {
    private const val QUARTZ_GROUP = "org.quartz-scheduler"
    private const val QUARTZ_ID = "quartz"
    internal const val SENTRY_QUARTZ_ID = "sentry-quartz"

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<QuartzInstallStrategy>("$QUARTZ_GROUP:$QUARTZ_ID", sentryVersion)
    }
  }
}
