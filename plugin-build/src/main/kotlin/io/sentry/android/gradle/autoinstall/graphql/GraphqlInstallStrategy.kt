package io.sentry.android.gradle.autoinstall.graphql

import io.sentry.android.gradle.autoinstall.AbstractInstallStrategy
import io.sentry.android.gradle.autoinstall.InstallStrategyRegistrar
import io.sentry.android.gradle.autoinstall.withInstallRule
import io.sentry.android.gradle.util.SemVer
import javax.inject.Inject
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

@CacheableRule
abstract class GraphqlInstallStrategy @Inject constructor(sentryVersion: String) :
  AbstractInstallStrategy(sentryVersion) {

  override val sentryModuleId: String
    get() = SENTRY_GRAPHQL_ID

  override val maxSupportedThirdPartyVersion: SemVer
    get() = MAX_SUPPORTED_VERSION

  // prior versions could cause circular dependencies
  // due to having graphql as implementation dependency
  override val minSupportedSentryVersion: SemVer
    get() = SemVer(6, 25, 2)

  companion object Registrar : InstallStrategyRegistrar {
    private const val GRAPHQL_GROUP = "com.graphql-java"
    private const val GRAPHQL_ID = "graphql-java"
    internal const val SENTRY_GRAPHQL_ID = "sentry-graphql"

    private val MAX_SUPPORTED_VERSION = SemVer(21, 9999, 9999)

    override fun register(component: ComponentMetadataHandler, sentryVersion: String) {
      component.withInstallRule<GraphqlInstallStrategy>("$GRAPHQL_GROUP:$GRAPHQL_ID", sentryVersion)
    }
  }
}
