package io.sentry.android.gradle

import io.sentry.android.gradle.util.debug
import io.sentry.android.gradle.util.info
import io.sentry.gradle.common.SentryVariant
import java.io.File
import org.gradle.api.Project

internal object SentryPropertiesFileProvider {

  private const val FILENAME = "sentry.properties"

  /**
   * Finds `sentry.properties` and returns the path to the first existing file.
   *
   * Candidate paths are checked from most specific to least specific, first under
   * [Project.getProjectDir] and then under [Project.getRootDir]:
   * 1. `src/<buildType>/<flavor>/sentry.properties`
   * 2. `src/<flavor>/<buildType>/sentry.properties`
   * 3. `src/<buildType>/sentry.properties`
   * 4. `src/<flavor>/sentry.properties`
   * 5. `src/<productFlavor>/sentry.properties` (for each individual flavor dimension)
   * 6. `sentry.properties`
   *
   * @param project the given project
   * @param variant the given variant
   * @return A [String] for the path if sentry.properties is found or null otherwise
   */
  @JvmStatic
  fun getPropertiesFilePath(project: Project, variant: SentryVariant? = null): String? {
    val flavorName = variant?.flavorName.orEmpty()
    val buildTypeName = variant?.buildTypeName.orEmpty()

    val projDir = project.projectDir
    val rootDir = project.rootDir
    val productFlavors = variant?.productFlavors.orEmpty()

    val possibleFiles = mutableListOf<String>()
    fun addCandidateFiles(baseDir: File) {
      if (flavorName.isNotBlank() && buildTypeName.isNotBlank()) {
        possibleFiles.add("${baseDir}/src/${buildTypeName}/${flavorName}/$FILENAME")
        possibleFiles.add("${baseDir}/src/${flavorName}/${buildTypeName}/$FILENAME")
      }
      if (buildTypeName.isNotBlank()) {
        possibleFiles.add("${baseDir}/src/${buildTypeName}/$FILENAME")
      }
      if (flavorName.isNotBlank()) {
        possibleFiles.add("${baseDir}/src/${flavorName}/$FILENAME")
      }
      possibleFiles.addAll(productFlavors.map { "${baseDir}/src/${it}/$FILENAME" })
      possibleFiles.add("${baseDir}/$FILENAME")
    }

    // Local project dirs, then root project dirs (most specific to least specific)
    addCandidateFiles(projDir)
    addCandidateFiles(rootDir)

    return possibleFiles
      .distinct()
      .onEach { project.logger.debug { "Looking for $FILENAME at: $it" } }
      .firstOrNull { File(it).exists() }
      ?.also { project.logger.info { "Found $FILENAME at: $it" } }
  }
}
