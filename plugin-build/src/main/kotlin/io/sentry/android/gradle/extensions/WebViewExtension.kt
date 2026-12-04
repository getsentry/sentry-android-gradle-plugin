package io.sentry.android.gradle.extensions

import javax.inject.Inject
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.Property

open class WebViewExtension @Inject constructor(objects: ObjectFactory) {
  /**
   * Enables or disables the WebView tracing instrumentation feature. When enabled,
   * `WebView.loadUrl` calls are replaced with calls to a Sentry adapter, which refreshes the trace
   * before each load for the hosts set in `SentryAndroidOptions.webViewTracing.allowedHosts`.
   *
   * Defaults to true.
   */
  val enabled: Property<Boolean> = objects.property(Boolean::class.java).convention(true)
}
