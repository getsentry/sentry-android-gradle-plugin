package io.sentry.android.gradle.autoinstall

import org.gradle.api.artifacts.ComponentMetadataRule
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler

interface InstallStrategyRegistrar {
  fun register(component: ComponentMetadataHandler, sentryVersion: String)
}

internal inline fun <reified T : ComponentMetadataRule> ComponentMetadataHandler.withInstallRule(
  id: String,
  sentryVersion: String,
) {
  withModule(id, T::class.java) { it.params(sentryVersion) }
}
