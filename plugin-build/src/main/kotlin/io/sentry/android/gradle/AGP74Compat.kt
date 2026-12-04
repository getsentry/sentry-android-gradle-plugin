@file:Suppress("UnstableApiUsage")

package io.sentry.android.gradle

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationParameters
import com.android.build.api.instrumentation.InstrumentationScope
import com.android.build.api.variant.CanMinifyCode
import com.android.build.api.variant.Variant
import com.android.build.api.variant.impl.ApplicationVariantImpl
import com.android.build.api.variant.impl.VariantImpl
import io.sentry.android.gradle.SentryTasksProvider.getComposeMappingMergeTask
import io.sentry.android.gradle.SentryTasksProvider.getMinifyTask
import io.sentry.android.gradle.tasks.SentryGenerateProguardUuidTask
import io.sentry.android.gradle.util.AgpVersions
import io.sentry.android.gradle.util.SemVer
import io.sentry.gradle.common.SentryVariant
import io.sentry.gradle.common.filterBuildConfig
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.Directory
import org.gradle.api.file.FileCollection
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.TaskProvider

data class AndroidVariant74(private val variant: Variant, private val agpVersion: SemVer? = null) :
  SentryVariant {
  override val name: String = variant.name
  override val flavorName: String? = variant.flavorName
  override val buildTypeName: String? = variant.buildType
  override val productFlavors: List<String> = variant.productFlavors.map { it.second }
  override val isMinifyEnabled: Boolean =
    (variant as? CanMinifyCode)?.isMinifyEnabled == true ||
      variant.isApplicationOptimizationEnabled(agpVersion)

  // TODO: replace this eventually (when targeting AGP 8.3.0) with
  // https://cs.android.com/android-studio/platform/tools/base/+/mirror-goog-studio-main:build-system/gradle-api/src/main/java/com/android/build/api/variant/Component.kt;l=103-104;bpv=1
  // AGP analytics may wrap the public Variant API; internal impl types are only on the delegate.
  override val isDebuggable: Boolean =
    (variant.unwrapImpl() as? ApplicationVariantImpl)?.debuggable == true

  // internal APIs are a bit dirty, but our plugin would need a lot of rework to make proper
  // dependencies via artifacts API.
  override val assembleProvider: TaskProvider<out Task>?
    get() = variant.unwrapImpl()?.taskContainer?.assembleTask

  override val installProvider: TaskProvider<out Task>?
    get() = variant.unwrapImpl()?.taskContainer?.installTask

  val bundle: Provider<RegularFile> = variant.artifacts.get(SingleArtifact.BUNDLE)
  val apk: Provider<Directory> = variant.artifacts.get(SingleArtifact.APK)

  val artifacts = variant.artifacts

  override fun mappingFileProvider(project: Project): Provider<FileCollection> =
    variant.artifacts.get(SingleArtifact.OBFUSCATION_MAPPING_FILE).map { project.files(it) }

  override fun sources(
    project: Project,
    additionalSources: Provider<out Collection<Directory>>,
  ): Provider<out Collection<Directory>> {
    val javaProvider = variant.sources.java?.all
    val kotlinProvider = variant.sources.kotlin?.all

    // we cannot use .zip to combine the sources, because of possibly variation of this bug:
    // https://github.com/gradle/gradle/issues/23014, but using .map works just fine, so we just
    // call .get() inside the .map, and the providers will be lazily evaluated this way.
    return when {
      javaProvider == null && kotlinProvider == null -> additionalSources
      javaProvider == null ->
        kotlinProvider!!.map { kotlin ->
          (kotlin + additionalSources.get()).filterBuildConfig().toSet()
        }
      kotlinProvider == null ->
        javaProvider.map { java -> (java + additionalSources.get()).filterBuildConfig().toSet() }
      else ->
        javaProvider.map { java ->
          (java + kotlinProvider.get() + additionalSources.get()).filterBuildConfig().toSet()
        }
    }
  }

  override fun wireMappingFileToUuidTask(
    project: Project,
    task: TaskProvider<out SentryGenerateProguardUuidTask>,
    variantName: String,
    dexguardEnabled: Boolean,
  ) {
    // we need to wait for project evaluation to have all tasks available, otherwise the new
    // AndroidComponentsExtension is configured too early to look up for the tasks
    project.afterEvaluate {
      val minifyTask = getMinifyTask(project, variantName, dexguardEnabled)

      // we just hack ourselves into the Proguard/R8/DexGuard task's doLast.
      minifyTask?.configure { it.finalizedBy(task) }

      // When Kotlin Compose compiler is enabled, the final mapping file is written by
      // mergeStagingReleaseComposeMapping task, not by R8 directly. We need to hook into that task
      // as well to ensure the mapping file exists when our UUID task runs.
      val composeMappingMergeTask = getComposeMappingMergeTask(project, variantName)
      composeMappingMergeTask?.let { composeTask ->
        task.configure { generateUuidTask -> generateUuidTask.mustRunAfter(composeTask) }
      }
    }
  }
}

private fun Variant.isApplicationOptimizationEnabled(agpVersion: SemVer?): Boolean {
  if (agpVersion == null || agpVersion < AgpVersions.VERSION_9_3_0) {
    return false
  }

  // Up to AGP 9.3.2 and 9.4.0, optimization.enable does not update CanMinifyCode.isMinifyEnabled.
  // The merged value is only exposed through an internal creation config, so use reflection to
  // keep this plugin binary-compatible across AGP versions.
  return try {
    val unwrappedVariant = unwrapImpl() ?: this
    val optimizationCreationConfig =
      unwrappedVariant.javaClass.getMethod("getOptimizationCreationConfig").invoke(unwrappedVariant)
    optimizationCreationConfig.javaClass
      .getMethod("getApplicationOptimizationEnabled")
      .invoke(optimizationCreationConfig) as Boolean
  } catch (_: NoSuchMethodException) {
    // AGP 9.3.3, 9.4.1 and 9.5.0-alpha06 folded optimization.enable into the code shrinker flag
    // behind CanMinifyCode.isMinifyEnabled and dropped this accessor. The method is missing only
    // when CanMinifyCode.isMinifyEnabled includes that flag so we can trust it. Patch releases
    // mid-line, hence probing for the method rather than checking a version.
    false
  } catch (e: ReflectiveOperationException) {
    SentryPlugin.logger.warn(
      "Unable to determine whether AGP application optimization is enabled. " +
        "ProGuard mapping tasks may not be registered.",
      e,
    )
    false
  }
}

/**
 * AGP analytics may wrap the public [Variant] API. Internal impl types and creation-config methods
 * live on the delegate, so unwrap when present.
 *
 * If unwrapping fails, internal accessors (assemble/install providers, debuggable, optimization)
 * degrade. Callers that can fall back still do; this warning makes the failure visible.
 */
private fun Variant.unwrapImpl(): VariantImpl<*>? {
  (this as? VariantImpl<*>)?.let {
    return it
  }
  return try {
    val delegate = javaClass.getMethod("getDelegate").invoke(this) as? VariantImpl<*>
    if (delegate == null) {
      SentryPlugin.logger.warn(
        "Unable to unwrap AGP analytics variant ${javaClass.name}. " +
          "Internal variant APIs (assemble/install providers, debuggable, optimization) may be " +
          "incomplete."
      )
    }
    delegate
  } catch (e: ReflectiveOperationException) {
    SentryPlugin.logger.warn(
      "Unable to unwrap AGP analytics variant ${javaClass.name}. " +
        "Internal variant APIs (assemble/install providers, debuggable, optimization) may be " +
        "incomplete.",
      e,
    )
    null
  }
}

fun <T : InstrumentationParameters> configureInstrumentationFor74(
  variant: Variant,
  classVisitorFactoryImplClass: Class<out AsmClassVisitorFactory<T>>,
  scope: InstrumentationScope,
  mode: FramesComputationMode,
  excludes: SetProperty<String>,
  instrumentationParamsConfig: (T) -> Unit,
) {
  variant.instrumentation.transformClassesWith(
    classVisitorFactoryImplClass,
    scope,
    instrumentationParamsConfig,
  )
  variant.instrumentation.setAsmFramesComputationMode(mode)
  variant.instrumentation.excludes.set(excludes)
}
