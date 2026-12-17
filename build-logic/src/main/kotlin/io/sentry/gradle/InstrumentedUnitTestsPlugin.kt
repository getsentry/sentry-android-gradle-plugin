package io.sentry.gradle

import com.android.build.api.artifact.ScopedArtifact
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.ScopedArtifacts
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFiles
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.register

/**
 * Wires an Android application module's unit tests (such as Robolectric) to execute the variant's
 * ASM-transformed bytecode from [ScopedArtifact.CLASSES], and pins instrumented dependencies to the
 * versions selected for the compatibility matrix.
 */
class InstrumentedUnitTestsPlugin : Plugin<Project> {

  abstract class CollectInstrumentedClassesTask : DefaultTask() {
    @get:InputFiles @get:Classpath abstract val appJars: ListProperty<RegularFile>

    @get:InputFiles @get:Classpath abstract val appDirectories: ListProperty<Directory>
  }

  override fun apply(project: Project) {
    @Suppress("UNCHECKED_CAST")
    val matrixVersions =
      JsonSlurper()
        .parseText(
          project.providers
            .fileContents(
              project.rootProject.layout.projectDirectory.file(
                "gradle/instrumented-dependencies-versions.json"
              )
            )
            .asText
            .get()
        ) as Map<String, List<String>>

    val okHttpVersion =
      project.providers.environmentVariable("VERSION_OKHTTP").orNull?.takeIf { it.isNotBlank() }
        ?: project.providers.gradleProperty("okHttpVersion").orNull?.takeIf { it.isNotBlank() }
        ?: matrixVersions.getValue("okhttp").last()

    project.pluginManager.withPlugin("com.android.application") {
      project.dependencies.apply {
        val okHttpDep = create("com.squareup.okhttp3:okhttp") as ExternalModuleDependency
        okHttpDep.version { strictly(okHttpVersion) }
        add("implementation", okHttpDep)
        add("testImplementation", "com.squareup.okhttp3:mockwebserver:$okHttpVersion")
      }

      val androidExtension = project.extensions.getByType<ApplicationExtension>()
      val androidComponents = project.extensions.getByType<ApplicationAndroidComponentsExtension>()

      androidComponents.onVariants { variant ->
        val variantCap = variant.name.replaceFirstChar { it.uppercase() }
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

        // AGP does not apply variant.instrumentation visitors to unitTest tasks. Put the app
        // variant's ASM-transformed classes ahead of the raw unit-test classpath so Robolectric
        // tests execute the instrumented bytecode (including Android AARs such as okhttp-android).
        androidExtension.testOptions.unitTests.all { testTask ->
          if (testTask.name == "test${variantCap}UnitTest") {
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
}
