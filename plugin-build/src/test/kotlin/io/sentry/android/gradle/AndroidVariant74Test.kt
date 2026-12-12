package io.sentry.android.gradle

import com.android.build.api.artifact.Artifacts
import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.SourceDirectories
import com.android.build.api.variant.Sources
import com.android.build.api.variant.Variant
import io.sentry.android.gradle.util.AgpVersions
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.OutputDirectory
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class AndroidVariant74Test {

  abstract class DummyGenTask : DefaultTask() {
    @get:OutputDirectory abstract val outDir: DirectoryProperty
  }

  @Test
  fun `sources preserves task dependencies from java, kotlin, and additional providers`() {
    val project = ProjectBuilder.builder().build()

    val javaTask =
      project.tasks.register("genJava", DummyGenTask::class.java) {
        it.outDir.set(project.layout.buildDirectory.dir("generated/java"))
      }
    val kotlinTask =
      project.tasks.register("genKotlin", DummyGenTask::class.java) {
        it.outDir.set(project.layout.buildDirectory.dir("generated/kotlin"))
      }
    val additionalTask =
      project.tasks.register("genAdditional", DummyGenTask::class.java) {
        it.outDir.set(project.layout.buildDirectory.dir("generated/additional"))
      }

    val variant =
      mockVariant(
        project = project,
        javaDirs = javaTask.flatMap { it.outDir }.map { listOf(it) },
        kotlinDirs = kotlinTask.flatMap { it.outDir }.map { listOf(it) },
      )
    val additionalProvider = additionalTask.flatMap { it.outDir }.map { listOf(it) }

    val sources =
      AndroidVariant74(variant, AgpVersions.VERSION_8_3_0).sources(project, additionalProvider)
    val files = project.objects.fileCollection().apply { setFrom(sources) }
    val depNames = files.buildDependencies.getDependencies(null).map { it.name }.toSet()

    assertEquals(setOf("genJava", "genKotlin", "genAdditional"), depNames)
  }

  @Test
  fun `sources filters buildConfig and buildkonfig directories across all providers`() {
    val project = ProjectBuilder.builder().build()
    val buildDir = project.layout.buildDirectory

    val javaKeep = buildDir.dir("src/main/java").get()
    val javaBuildConfig = buildDir.dir("generated/source/buildConfig/release").get()
    val kotlinKeep = buildDir.dir("src/main/kotlin").get()
    val kotlinBuildKonfig = buildDir.dir("buildkonfig/commonMain").get()
    val additionalKeep = buildDir.dir("src/custom/kotlin").get()

    val variant =
      mockVariant(
        project = project,
        javaDirs = project.provider { listOf(javaKeep, javaBuildConfig) },
        kotlinDirs = project.provider { listOf(kotlinKeep, kotlinBuildKonfig) },
      )

    val resolved =
      AndroidVariant74(variant, AgpVersions.VERSION_8_3_0)
        .sources(project, project.provider { listOf(additionalKeep) })
        .get()

    assertEquals(setOf(javaKeep, kotlinKeep, additionalKeep), resolved.toSet())
    assertTrue(resolved.none { it.asFile.path.contains("buildConfig") })
    assertTrue(resolved.none { it.asFile.path.contains("buildkonfig") })
  }

  private fun mockVariant(
    project: Project,
    javaDirs: Provider<List<Directory>>,
    kotlinDirs: Provider<List<Directory>>,
  ): Variant {
    val artifacts = mock<Artifacts>()
    whenever(artifacts.get(SingleArtifact.BUNDLE)).thenReturn(project.objects.fileProperty())
    whenever(artifacts.get(SingleArtifact.APK)).thenReturn(project.objects.directoryProperty())

    val javaSources = mock<SourceDirectories.Flat>()
    whenever(javaSources.all).thenReturn(javaDirs)
    val kotlinSources = mock<SourceDirectories.Flat>()
    whenever(kotlinSources.all).thenReturn(kotlinDirs)

    val sources = mock<Sources>()
    whenever(sources.java).thenReturn(javaSources)
    whenever(sources.kotlin).thenReturn(kotlinSources)

    val variant = mock<Variant>()
    whenever(variant.name).thenReturn("release")
    whenever(variant.buildType).thenReturn("release")
    whenever(variant.productFlavors).thenReturn(emptyList())
    whenever(variant.artifacts).thenReturn(artifacts)
    whenever(variant.sources).thenReturn(sources)
    return variant
  }
}
