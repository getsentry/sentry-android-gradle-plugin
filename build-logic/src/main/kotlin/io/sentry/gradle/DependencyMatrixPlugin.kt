package io.sentry.gradle

import com.android.build.api.artifact.ScopedArtifact
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.HostTestBuilder
import com.android.build.api.variant.ScopedArtifacts
import groovy.json.JsonSlurper
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.UnresolvedDependencyResult
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.register
import org.gradle.language.base.plugins.LifecycleBasePlugin

/**
 * Tests an Android application module's unit tests (such as Robolectric) against the app variant's
 * ASM-transformed bytecode ([ScopedArtifact.CLASSES]) across multiple versions of third-party
 * dependencies listed in `gradle/<name>-versions.json`.
 *
 * Mirrors `sentry-java`'s `DependencyMatrixPlugin` with one extra step required for SAGP: AGP does
 * not run `variant.instrumentation` visitors on `unitTest` components, so this plugin puts each
 * variant's transformed `ScopedArtifact.CLASSES` ahead of its unit-test classpath and forces matrix
 * dependency versions on both the app variant and its unit-test configurations.
 */
class DependencyMatrixPlugin : Plugin<Project> {

  abstract class CollectInstrumentedClassesTask : DefaultTask() {
    @get:InputFiles @get:Classpath abstract val appJars: ListProperty<RegularFile>

    @get:InputFiles @get:Classpath abstract val appDirectories: ListProperty<Directory>
  }

  override fun apply(project: Project) {
    project.extensions.create("dependencyMatrix", DependencyMatrixExtension::class.java)

    project.pluginManager.withPlugin("com.android.application") {
      val components =
        project.extensions.getByType(ApplicationAndroidComponentsExtension::class.java)
      components.onVariants { variant ->
        val unitTest = variant.hostTests[HostTestBuilder.UNIT_TEST_TYPE] ?: return@onVariants
        val variantCap = variant.name.replaceFirstChar(Char::uppercase)
        val collectTask =
          project.tasks.register<CollectInstrumentedClassesTask>(
            "collect${variantCap}InstrumentedClasses"
          )
        variant.artifacts
          .forScope(ScopedArtifacts.Scope.ALL)
          .use(collectTask)
          .toGet(
            ScopedArtifact.CLASSES,
            CollectInstrumentedClassesTask::appJars,
            CollectInstrumentedClassesTask::appDirectories,
          )
        unitTest.configureTestTask { testTask ->
          testTask.classpath =
            project.files(
              collectTask.flatMap { it.appJars },
              collectTask.flatMap { it.appDirectories },
            ) + testTask.classpath
        }
      }
    }
  }
}

/**
 * One entry in a `gradle/<name>-versions.json` file, written as either:
 * - a version string: `"5.5.1"`, or
 * - a version with pins: `{"version": "4.12.0", "pin": {"com.example:lib": "1.0.0"}}`
 */
internal class MatrixVersion(
  val version: String,
  val groups: List<String>,
  pinned: Map<String, String>,
) {
  init {
    pinned.keys.forEach { pin ->
      val group = groups.find { it.matches(pin.substringBefore(':'), pin.substringAfter(':', "")) }
      check(group == null) {
        "The dependency matrix can't pin $pin, because it tests $group at $version"
      }
    }
  }

  val forced = groups.associateWith { version } + pinned
  val suffix = version.replace('.', '_').replace('-', '_')
}

abstract class DependencyMatrixExtension @Inject constructor(private val project: Project) {

  /** The last (latest) version in `gradle/<versionsFile>`. */
  fun latestVersion(versionsFile: String): String =
    versions(emptyList(), versionsFile).last().version

  /**
   * Registers `<name>Test<version>` for each version in `gradle/<versionsFile>` and `<name>Test` to
   * run all of them sequentially. Each version gets its own debug-based `buildType` so AGP resolves
   * and instruments the variant's dependency graph (including Android AARs such as
   * `okhttp-android`) at that exact version.
   */
  fun instrumentedUnitTests(name: String, groups: List<String>, versionsFile: String) {
    val all =
      project.tasks.register("${name}Test") {
        description = "Runs the instrumented unit tests with every version in gradle/$versionsFile."
        group = LifecycleBasePlugin.VERIFICATION_GROUP
      }

    val components = project.extensions.getByType(ApplicationAndroidComponentsExtension::class.java)
    val matrixVersions = versions(groups, versionsFile)
    val matrixUnitTestTasks = mutableListOf<String>()
    var previousTasks = emptyList<String>()

    matrixVersions.forEach { version ->
      val buildTypeName = "$name${version.suffix}"
      val currentTasks = mutableListOf<String>()
      val before = previousTasks

      val versionTest =
        project.tasks.register("${name}Test${version.suffix}") {
          description =
            "Runs the instrumented unit tests with ${groups.joinToString()} at ${version.version}."
          group = LifecycleBasePlugin.VERIFICATION_GROUP
        }
      all.configure { dependsOn(versionTest) }

      components.finalizeDsl { android ->
        android.buildTypes.create(buildTypeName) {
          initWith(android.buildTypes.getByName("debug"))
          matchingFallbacks += "debug"
        }
      }

      components.beforeVariants(components.selector().withBuildType(buildTypeName)) {
        it.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
      }

      components.onVariants(components.selector().withBuildType(buildTypeName)) { variant ->
        variant.compileConfiguration.force(version.forced)
        variant.runtimeConfiguration.force(version.forced)
        variant.runtimeConfiguration.checkResolvesTo(version)

        val unitTest = variant.hostTests.getValue(HostTestBuilder.UNIT_TEST_TYPE)
        unitTest.compileConfiguration.force(version.forced)
        unitTest.runtimeConfiguration.force(version.forced)
        unitTest.runtimeConfiguration.checkResolvesTo(version)

        val unitTestTaskName = "test${variant.name.replaceFirstChar(Char::uppercase)}UnitTest"
        currentTasks += unitTestTaskName
        matrixUnitTestTasks += unitTestTaskName
        versionTest.configure { dependsOn(unitTestTaskName) }
        if (before.isNotEmpty()) {
          project.tasks.named { it == unitTestTaskName }.configureEach { mustRunAfter(before) }
        }
      }

      previousTasks = currentTasks
    }

    // Keep matrix build-type unit tests out of `test` / `check` so `preMerge` stays fast and runs
    // only the default build types.
    project.afterEvaluate {
      project.tasks
        .named { it == "test" }
        .configureEach {
          setDependsOn(dependsOn.mapNotNull { it.withoutTasks(matrixUnitTestTasks.toSet()) })
        }
    }
  }

  private fun versions(groups: List<String>, versionsFile: String): List<MatrixVersion> {
    val file = project.rootProject.layout.projectDirectory.file("gradle/$versionsFile")
    val entries =
      JsonSlurper().parseText(project.providers.fileContents(file).asText.get()) as List<*>
    check(entries.isNotEmpty()) { "gradle/$versionsFile lists no versions" }
    return entries.map { entry ->
      val version = if (entry is Map<*, *>) entry["version"] as String else entry as String
      val pin = (entry as? Map<*, *>)?.get("pin") as Map<*, *>?
      val pinned = pin.orEmpty().entries.associate { (group, v) -> group as String to v as String }
      MatrixVersion(version, groups, pinned)
    }
  }
}

private fun Any.withoutTasks(names: Set<String>): Any? =
  when (this) {
    is TaskProvider<*> -> takeUnless { it.name in names }
    is Task -> takeUnless { it.name in names }
    is Provider<*> -> map { it.withoutTasks(names) ?: emptyList<Any>() }
    is Iterable<*> -> mapNotNull { it?.withoutTasks(names) }
    else -> this
  }

private fun Configuration.force(versions: Map<String, String>) {
  val (modules, groups) = versions.entries.partition { ':' in it.key }
  resolutionStrategy.eachDependency {
    val forced =
      (modules + groups).firstOrNull { (key) -> key.matches(requested.group, requested.name) }
    forced?.let { useVersion(it.value) }
  }
}

private fun Configuration.checkResolvesTo(version: MatrixVersion) {
  val configuration = name
  incoming.afterResolve {
    if (resolutionResult.allDependencies.any { it is UnresolvedDependencyResult }) {
      return@afterResolve
    }
    val resolved = resolutionResult.allComponents.mapNotNull { it.id as? ModuleComponentIdentifier }
    version.groups.forEach { group ->
      val versions =
        resolved.filter { group.matches(it.group, it.module) }.map { it.version }.distinct()
      check(versions == listOf(version.version)) {
        "The dependency matrix expected $group at ${version.version} in $configuration, but found " +
          versions.joinToString().ifEmpty { "no such dependency" }
      }
    }
  }
}

private fun String.matches(group: String, name: String) =
  when {
    ':' !in this -> this == group
    endsWith("*") -> "$group:$name".startsWith(removeSuffix("*"))
    else -> this == "$group:$name"
  }
