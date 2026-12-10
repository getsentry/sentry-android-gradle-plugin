package io.sentry.android.gradle.autoinstall

import com.google.common.truth.Truth.assertThat
import io.sentry.android.gradle.autoinstall.compose.ComposeInstallStrategy
import io.sentry.android.gradle.autoinstall.fragment.FragmentInstallStrategy
import io.sentry.android.gradle.autoinstall.graphql.Graphql22InstallStrategy
import io.sentry.android.gradle.autoinstall.graphql.GraphqlInstallStrategy
import io.sentry.android.gradle.autoinstall.jdbc.JdbcInstallStrategy
import io.sentry.android.gradle.autoinstall.kotlin.KotlinExtensionsInstallStrategy
import io.sentry.android.gradle.autoinstall.log4j2.Log4j2InstallStrategy
import io.sentry.android.gradle.autoinstall.logback.LogbackInstallStrategy
import io.sentry.android.gradle.autoinstall.okhttp.AndroidOkHttpInstallStrategy
import io.sentry.android.gradle.autoinstall.okhttp.OkHttpInstallStrategy
import io.sentry.android.gradle.autoinstall.override.WarnOnOverrideStrategy
import io.sentry.android.gradle.autoinstall.quartz.QuartzInstallStrategy
import io.sentry.android.gradle.autoinstall.spring.Spring5InstallStrategy
import io.sentry.android.gradle.autoinstall.spring.Spring6InstallStrategy
import io.sentry.android.gradle.autoinstall.spring.Spring7InstallStrategy
import io.sentry.android.gradle.autoinstall.spring.SpringBoot2InstallStrategy
import io.sentry.android.gradle.autoinstall.spring.SpringBoot3InstallStrategy
import io.sentry.android.gradle.autoinstall.spring.SpringBoot4InstallStrategy
import io.sentry.android.gradle.autoinstall.sqlite.SQLiteInstallStrategy
import io.sentry.android.gradle.autoinstall.timber.TimberInstallStrategy
import io.sentry.android.gradle.instrumentation.fakes.CapturingTestLogger
import io.sentry.android.gradle.util.SemVer
import org.gradle.api.Action
import org.gradle.api.ActionConfiguration
import org.gradle.api.artifacts.CacheableRule
import org.gradle.api.artifacts.ComponentMetadataContext
import org.gradle.api.artifacts.ComponentMetadataDetails
import org.gradle.api.artifacts.DirectDependenciesMetadata
import org.gradle.api.artifacts.ModuleVersionIdentifier
import org.gradle.api.artifacts.VariantMetadata
import org.gradle.api.artifacts.dsl.ComponentMetadataHandler
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class AutoInstallStrategiesTest {

  @Test
  fun `all install strategies are cacheable and WarnOnOverrideStrategy is not`() {
    val installStrategies =
      listOf(
        AndroidOkHttpInstallStrategy::class.java,
        ComposeInstallStrategy::class.java,
        FragmentInstallStrategy::class.java,
        Graphql22InstallStrategy::class.java,
        GraphqlInstallStrategy::class.java,
        JdbcInstallStrategy::class.java,
        KotlinExtensionsInstallStrategy::class.java,
        Log4j2InstallStrategy::class.java,
        LogbackInstallStrategy::class.java,
        OkHttpInstallStrategy::class.java,
        QuartzInstallStrategy::class.java,
        SQLiteInstallStrategy::class.java,
        Spring5InstallStrategy::class.java,
        Spring6InstallStrategy::class.java,
        Spring7InstallStrategy::class.java,
        SpringBoot2InstallStrategy::class.java,
        SpringBoot3InstallStrategy::class.java,
        SpringBoot4InstallStrategy::class.java,
        TimberInstallStrategy::class.java,
      )

    installStrategies.forEach { strategy ->
      assertThat(strategy.isAnnotationPresent(CacheableRule::class.java)).isTrue()
    }
    assertThat(WarnOnOverrideStrategy::class.java.isAnnotationPresent(CacheableRule::class.java))
      .isFalse()
  }

  @Test
  fun `withInstallRule helper passes sentryVersion as rule parameter`() {
    val component = mock<ComponentMetadataHandler>()
    val actionConfig = mock<ActionConfiguration>()
    doAnswer {
        (it.arguments[2] as Action<ActionConfiguration>).execute(actionConfig)
        component
      }
      .whenever(component)
      .withModule(
        eq("com.example:lib"),
        eq(ComposeInstallStrategy::class.java),
        any<Action<ActionConfiguration>>(),
      )

    component.withInstallRule<ComposeInstallStrategy>("com.example:lib", "8.0.0")

    verify(actionConfig).params("8.0.0")
  }

  @Test
  fun `invalid sentryVersion with both min and max bounds skips install`() {
    val testLogger = CapturingTestLogger()
    val metadataDetails = mock<ComponentMetadataDetails>()
    val id = mock<ModuleVersionIdentifier> { whenever(it.version).doReturn("1.0.0") }
    whenever(metadataDetails.id).thenReturn(id)
    val context =
      mock<ComponentMetadataContext> { whenever(it.details).thenReturn(metadataDetails) }

    val sut =
      object : AbstractInstallStrategy("not-a-semver") {
        init {
          logger = testLogger
        }

        override val sentryModuleId = "sentry-test"
        override val minSupportedSentryVersion = SemVer(6, 0, 0)
        override val maxSupportedSentryVersion = SemVer(8, 0, 0)
      }

    sut.execute(context)

    assertThat(testLogger.capturedMessage)
      .isEqualTo(
        "[sentry] sentry-test won't be installed because the provided " +
          "sentry version(not-a-semver) could not be processed as a semantic version."
      )
    verify(metadataDetails, never()).allVariants(any())
  }

  @Test
  fun `valid sentryVersion within min and max bounds installs dependency`() {
    val testLogger = CapturingTestLogger()
    val dependencies = mock<DirectDependenciesMetadata>()
    val metadataDetails = mock<ComponentMetadataDetails>()
    val id = mock<ModuleVersionIdentifier> { whenever(it.version).doReturn("1.0.0") }
    whenever(metadataDetails.id).thenReturn(id)
    val metadata = mock<VariantMetadata>()
    doAnswer { (it.arguments[0] as Action<DirectDependenciesMetadata>).execute(dependencies) }
      .whenever(metadata)
      .withDependencies(any<Action<DirectDependenciesMetadata>>())
    doAnswer { (it.arguments[0] as Action<VariantMetadata>).execute(metadata) }
      .whenever(metadataDetails)
      .allVariants(any<Action<VariantMetadata>>())
    val context =
      mock<ComponentMetadataContext> { whenever(it.details).thenReturn(metadataDetails) }

    val sut =
      object : AbstractInstallStrategy("7.5.0") {
        init {
          logger = testLogger
        }

        override val sentryModuleId = "sentry-test"
        override val minSupportedSentryVersion = SemVer(6, 0, 0)
        override val maxSupportedSentryVersion = SemVer(8, 0, 0)
      }

    sut.execute(context)

    verify(dependencies).add("io.sentry:sentry-test:7.5.0")
  }
}
