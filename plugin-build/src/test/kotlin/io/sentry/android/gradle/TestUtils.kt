package io.sentry.android.gradle

import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.Variant
import com.reandroid.lib.apk.ApkModule
import io.sentry.android.gradle.SentryTasksProvider.capitalized
import io.sentry.android.gradle.sourcecontext.GenerateBundleIdTask.Companion.SENTRY_BUNDLE_ID_PROPERTY
import io.sentry.android.gradle.testutil.forceEvaluate
import io.sentry.android.gradle.util.toSemVer
import io.sentry.gradle.common.SentryVariant
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.Charset
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.io.inputstream.ZipInputStream
import org.gradle.api.Project
import org.junit.rules.TemporaryFolder

private val ASSET_PATTERN_PROGUARD =
  Regex(
    """^io\.sentry\.ProguardUuids=([a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12})$"""
      .trimMargin()
  )

private val ASSET_PATTERN_SOURCE_CONTEXT =
  Regex(
    """^$SENTRY_BUNDLE_ID_PROPERTY=([a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12})$"""
      .trimMargin()
  )

internal fun verifyDebugMetaPropertiesNotInApk(
  rootFile: File,
  variant: String = "release",
  signed: Boolean = true,
) {
  val signedStr = if (signed) "-unsigned" else ""
  val apk = rootFile.resolve("app/build/outputs/apk/$variant/app-$variant$signedStr.apk")
  val sentryProperties = extractZip(apk, "assets/sentry-debug-meta.properties")

  assertTrue("Properties file should NOT be in the APK but was found") {
    sentryProperties.isBlank()
  }
}

internal fun verifyProguardUuid(
  rootFile: File,
  variant: String = "release",
  signed: Boolean = true,
  inGeneratedFolder: Boolean = false,
): UUID {
  val signedStr = if (signed) "-unsigned" else ""
  val apk = rootFile.resolve("app/build/outputs/apk/$variant/app-$variant$signedStr.apk")
  val sentryProperties =
    if (inGeneratedFolder) {
      // For AGP 7.4.0+, the transform API puts the file in intermediates
      val intermediatesFile =
        rootFile.resolve(
          "app/build/intermediates/assets" +
            "/$variant/injectSentryDebugMetaPropertiesIntoAssets${variant.capitalized}" +
            "/sentry-debug-meta.properties"
        )
      // For AGP < 7.4.0, check the old generated folder location
      val generatedFile =
        rootFile.resolve(
          "app/build/generated/assets" +
            "/generateSentryDebugMetaProperties${variant.capitalized}" +
            "/sentry-debug-meta.properties"
        )
      when {
        intermediatesFile.exists() -> intermediatesFile.readText()
        generatedFile.exists() -> generatedFile.readText()
        else -> ""
      }
    } else {
      extractZip(apk, "assets/sentry-debug-meta.properties")
    }
  val matcher =
    sentryProperties
      .lines()
      .mapNotNull { line -> ASSET_PATTERN_PROGUARD.matchEntire(line) }
      .firstOrNull()

  assertTrue("Properties file is missing from the APK") { sentryProperties.isNotBlank() }
  assertNotNull(matcher, "$sentryProperties does not match pattern $ASSET_PATTERN_PROGUARD")

  return UUID.fromString(matcher.groupValues[1])
}

internal fun verifySourceContextId(
  rootFile: File,
  variant: String = "release",
  signed: Boolean = true,
): UUID {
  val signedStr = if (signed) "-unsigned" else ""
  val apk = rootFile.resolve("app/build/outputs/apk/$variant/app-$variant$signedStr.apk")
  val sentryProperties = extractZip(apk, "assets/sentry-debug-meta.properties")
  val matcher =
    sentryProperties
      .lines()
      .mapNotNull { line -> ASSET_PATTERN_SOURCE_CONTEXT.matchEntire(line) }
      .firstOrNull()

  assertTrue("Properties file is missing from the APK") { sentryProperties.isNotBlank() }
  assertNotNull(matcher, "$sentryProperties does not match pattern $ASSET_PATTERN_SOURCE_CONTEXT")

  return UUID.fromString(matcher.groupValues[1])
}

internal fun verifyIntegrationList(
  rootFile: File,
  variant: String = "release",
  signed: Boolean = true,
): List<String> {
  return retrieveMetaDataFromManifest(
      rootFile,
      variant,
      "io.sentry.gradle-plugin-integrations",
      signed,
    )
    .split(',')
}

internal fun retrieveMetaDataFromManifest(
  rootFile: File,
  variant: String = "release",
  metaDataName: String,
  signed: Boolean = true,
): String {
  val signedStr = if (signed) "-unsigned" else ""
  val apk = rootFile.resolve("app/build/outputs/apk/$variant/app-$variant$signedStr.apk")

  val apkModule = ApkModule.loadApkFile(apk)
  val attribute = apkModule.androidManifestBlock

  val metaDataValue =
    attribute.applicationElement
      .listElements()
      .filter { it.tag == "meta-data" }
      .filter { it.searchAttributeByName("name").valueAsString == metaDataName }
      .map { it.searchAttributeByName("value").valueAsString }
      .first()

  return metaDataValue
}

internal fun verifyDependenciesReportAndroid(rootFile: File, variant: String = "debug"): String {
  val apk = rootFile.resolve("app/build/outputs/apk/$variant/app-$variant.apk")
  val dependenciesReport = extractZip(apk, "assets/sentry-external-modules.txt")

  assertTrue("Dependencies file is missing from the APK") { dependenciesReport.isNotBlank() }
  return dependenciesReport
}

internal fun verifyDependenciesReportJava(rootFile: File): String {
  val apk = rootFile.resolve("module/build/libs/module.jar")
  val dependenciesReport = extractZip(apk, "sentry-external-modules.txt")

  assertTrue("Dependencies file is missing from the APK") { dependenciesReport.isNotBlank() }
  return dependenciesReport
}

private fun extractZip(zipFile: File, fileToExtract: String): String {
  val zip = ZipFile(zipFile)
  try {
    zip.getInputStream(zip.getFileHeader(fileToExtract)).use { zis ->
      return readZippedContent(zis)
    }
  } catch (e: ZipException) {
    println("No entry $fileToExtract in $zipFile")
  }
  return ""
}

private fun readZippedContent(zipInputStream: ZipInputStream): String {
  val baos = ByteArrayOutputStream()
  val content = ByteArray(1024)
  var len: Int = zipInputStream.read(content)
  while (len > 0) {
    baos.write(content, 0, len)
    len = zipInputStream.read(content)
  }
  val stringContent = baos.toString(Charset.defaultCharset().name())
  baos.close()
  return stringContent
}

fun Project.retrieveAndroidVariant(variantName: String): SentryVariant {
  var debug: Variant? = null
  val extension = project.extensions.getByType(AndroidComponentsExtension::class.java)
  extension.onVariants(extension.selector().withName(variantName)) { debug = it }
  project.forceEvaluate()

  return AndroidVariant74(debug!!, extension.pluginVersion.toSemVer())
}

fun TemporaryFolder.withDummyComposeFile(): String {
  val contents =
    // language=kotlin
    """
            package com.example

            import androidx.compose.runtime.Composable
            import androidx.compose.foundation.text.BasicText

            @Composable
            fun FancyButton() {
                BasicText("Hello World")
            }
        """
      .trimIndent()
  val sourceFile = File(newFolder("app/src/main/kotlin/com/example/"), "Example.kt")

  sourceFile.writeText(contents)
  return contents
}

fun TemporaryFolder.withDummyKtFile(): String {
  val contents =
    // language=kotlin
    """
            package com.example

            fun math(a: Int) = a * 2
        """
      .trimIndent()
  val sourceFile = File(newFolder("app/src/main/kotlin/com/example/"), "Example.kt")

  sourceFile.writeText(contents)
  return contents
}

fun TemporaryFolder.withDummyJavaFile(): String {
  val contents =
    // language=java
    """
            package com.example;

            public class TestJava {
            }
        """
      .trimIndent()
  val sourceFile = File(newFolder("app/src/main/java/com/example/"), "TestJava.java")

  sourceFile.writeText(contents)
  return contents
}

fun TemporaryFolder.withDummyCustomFile(): String {
  val contents =
    // language=kotlin
    """
            package io.other

            class TestKotlin {
              fun math(a: Int) = a * 2
            }
        """
      .trimIndent()
  val sourceFile = File(newFolder("app/src/custom/kotlin/io/other/"), "TestCustom.kt")

  sourceFile.writeText(contents)
  return contents
}

internal fun verifySourceBundleContents(
  rootFile: File,
  sourceFilePath: String,
  contents: String,
  variant: String = "release",
  archivePath: String = "app/build/outputs/apk/$variant/app-$variant-unsigned.apk",
) {
  // first, extract the bundle-id to find the source bundle later in "/intermediates/sentry/"
  val apk = rootFile.resolve(archivePath)
  val sentryProperties =
    extractZip(apk, "${if (variant == "java") "" else "assets/"}sentry-debug-meta.properties")
  val matcher =
    sentryProperties
      .lines()
      .mapNotNull { line -> ASSET_PATTERN_SOURCE_CONTEXT.matchEntire(line) }
      .firstOrNull()
  assertTrue("Properties file is missing from the archive") { sentryProperties.isNotBlank() }
  assertNotNull(matcher, "$sentryProperties does not match pattern $ASSET_PATTERN_SOURCE_CONTEXT")
  val sourceBundleId = matcher.groupValues[1]

  // then, extract the source bundle zip file contents and verify them against expected contents
  val sourceBundle =
    rootFile.resolve("app/build/intermediates/sentry/$variant/source-bundle/$sourceBundleId.zip")
  val sourceFileContents = extractZip(sourceBundle, sourceFilePath)

  assertEquals(contents, sourceFileContents, "$sourceFilePath contents do not match $contents")
}

internal const val READ_MODULES_PREFIX = "[sentry] Read sentry modules:"

internal const val INSTRUMENTABLE_PREFIX = "[sentry] Instrumentable:"

/** The resolved module versions the instrumentation branched on, from an `--info` build log. */
internal fun String.readSentryModules(): String? = findInfoLine(READ_MODULES_PREFIX)

/** Every distinct set of module versions read during the build, one per instrumented variant. */
internal fun String.readAllSentryModules(): Set<String> =
  lines()
    .filter { it.trimStart().startsWith(READ_MODULES_PREFIX) }
    .map { it.substringAfter(READ_MODULES_PREFIX).trim() }
    .toSet()

/** The instrumentables the plugin chained together, from an `--info` build log. */
internal fun String.readInstrumentable(): String? = findInfoLine(INSTRUMENTABLE_PREFIX)

private fun String.findInfoLine(prefix: String): String? =
  lines().firstOrNull { it.trimStart().startsWith(prefix) }?.substringAfter(prefix)?.trim()
