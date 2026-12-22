package io.sentry.android.gradle.autoinstall.sqlite

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class SQLiteInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_SQLITE_ID

  override val minSupportedThirdPartyVersion: SemVer
    get() = MIN_SUPPORTED_VERSION

  override val minSupportedSentryVersion: SemVer
    get() = SemVer(6, 21, 0)

  companion object Registrar : InstallStrategyRegistrar {
    private const val SQLITE_GROUP = "androidx.sqlite"
    private const val SQLITE_ID = "sqlite"
    internal const val SENTRY_SQLITE_ID = "sentry-android-sqlite"

    private val MIN_SUPPORTED_VERSION = SemVer(2, 0, 0)

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<SQLiteInstallStrategy>("$SQLITE_GROUP:$SQLITE_ID", sentryVersion)
    }
  }
}
