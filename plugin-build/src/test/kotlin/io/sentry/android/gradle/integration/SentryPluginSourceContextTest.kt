package io.sentry.android.gradle.integration

import io.sentry.BuildConfig
import io.sentry.android.gradle.util.GradleVersions
import io.sentry.android.gradle.util.SkipOnForksRule
import io.sentry.android.gradle.verifySourceBundleContents
import io.sentry.android.gradle.withDummyCustomFile
import io.sentry.android.gradle.withDummyJavaFile
import io.sentry.android.gradle.withDummyKtFile
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.gradle.testkit.runner.TaskOutcome.FROM_CACHE
import org.gradle.testkit.runner.TaskOutcome.SKIPPED
import org.gradle.testkit.runner.TaskOutcome.SUCCESS
import org.gradle.testkit.runner.TaskOutcome.UP_TO_DATE
import org.gradle.util.GradleVersion
import org.hamcrest.CoreMatchers.`is`
import org.junit.Assume.assumeThat
import org.junit.Rule
import org.junit.Test

class SentryPluginSourceContextTest :
  BaseSentryPluginTest(BuildConfig.AgpVersion, GradleVersion.current().version) {

  @get:Rule val skipOnForksRule = SkipOnForksRule()

  @Test
  fun `skips bundle and upload tasks if no sources`() {
    appBuildFile.writeText(
      // language=Groovy
      """
            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig false
              }

              buildTypes {
                release {
                  minifyEnabled true
                  proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
                }
              }
            }

            sentry {
              includeSourceContext = true
            }
            """
        .trimIndent()
    )
    val result = runner.appendArguments("app:assembleRelease").build()

    assertEquals(result.task(":app:sentryUploadSourceBundleRelease")?.outcome, SKIPPED)
    assertEquals(result.task(":app:sentryBundleSourcesRelease")?.outcome, SKIPPED)
    assertTrue(result.output) { "BUILD SUCCESSFUL" in result.output }
  }

  @Test
  fun `generateBundleId and collectSources are up-to-date on subsequent builds`() {
    runner.appendArguments("app:assembleRelease")
    appBuildFile.writeText(
      // language=Groovy
      """
            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig false
              }

              buildTypes {
                release {
                  minifyEnabled true
                  proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
                }
              }
            }

            sentry {
              includeSourceContext = true
              autoUploadSourceContext = false
              autoUploadProguardMapping = false
              org = "sentry-sdks"
              projectName = "sentry-android"
            }
            """
        .trimIndent()
    )
    val firstBuild = runner.build()

    val subsequentBuild = runner.build()

    assertEquals(firstBuild.task(":app:generateSentryBundleIdRelease")?.outcome, SUCCESS)

    assertEquals(firstBuild.task(":app:sentryCollectSourcesRelease")?.outcome, SUCCESS)

    assertEquals(subsequentBuild.task(":app:generateSentryBundleIdRelease")?.outcome, UP_TO_DATE)

    assertEquals(subsequentBuild.task(":app:sentryCollectSourcesRelease")?.outcome, UP_TO_DATE)

    assertTrue(subsequentBuild.output) { "BUILD SUCCESSFUL" in subsequentBuild.output }
  }

  @Test
  fun `generateBundleId and collectSources are not up-to-date if sources change`() {
    runner.appendArguments("app:assembleRelease")
    appBuildFile.writeText(
      // language=Groovy
      """
            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig false
              }

              buildTypes {
                release {
                  minifyEnabled true
                  proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
                }
              }
            }

            sentry {
              includeSourceContext = true
              autoUploadSourceContext = false
              autoUploadProguardMapping = false
              org = "sentry-sdks"
              projectName = "sentry-android"
            }
            """
        .trimIndent()
    )
    val firstBuild = runner.build()

    testProjectDir.withDummyKtFile()

    val subsequentBuild = runner.build()

    assertEquals(firstBuild.task(":app:generateSentryBundleIdRelease")?.outcome, SUCCESS)

    assertEquals(firstBuild.task(":app:sentryCollectSourcesRelease")?.outcome, SUCCESS)

    assertEquals(subsequentBuild.task(":app:generateSentryBundleIdRelease")?.outcome, SUCCESS)

    assertEquals(subsequentBuild.task(":app:sentryCollectSourcesRelease")?.outcome, SUCCESS)

    assertTrue(subsequentBuild.output) { "BUILD SUCCESSFUL" in subsequentBuild.output }
  }

  @Test
  fun `bundles source context`() {
    appBuildFile.writeText(
      // language=Groovy
      """
            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig true
              }

              buildTypes {
                release {
                  minifyEnabled true
                  proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
                }
              }
            }

            sentry {
              debug = true
              includeSourceContext = true
              autoUploadSourceContext = false
              autoUploadProguardMapping = false
              additionalSourceDirsForSourceContext = ["src/custom/kotlin"]
              org = "sentry-sdks"
              projectName = "sentry-android"
            }
            """
        .trimIndent()
    )

    sentryPropertiesFile.writeText("")

    val ktContents = testProjectDir.withDummyKtFile()
    val javaContents = testProjectDir.withDummyJavaFile()
    val customContents = testProjectDir.withDummyCustomFile()

    val result = runner.appendArguments("app:assembleRelease").build()

    assertTrue(result.output) { "BUILD SUCCESSFUL" in result.output }

    verifySourceBundleContents(testProjectDir.root, "files/_/com/example/Example.jvm", ktContents)
    verifySourceBundleContents(
      testProjectDir.root,
      "files/_/com/example/TestJava.jvm",
      javaContents,
    )
    verifySourceBundleContents(
      testProjectDir.root,
      "files/_/io/other/TestCustom.jvm",
      customContents,
    )
    // do not bundle build config
    verifySourceBundleContents(testProjectDir.root, "files/_/com/example/BuildConfig.jvm", "")
  }

  @Test
  fun `respects configuration cache`() {
    assumeThat(
      "Sentry Source Context only supports " +
        "configuration cache from Gradle 8.0 onwards due to the bug in gradle " +
        "https://github.com/gradle/gradle/issues/19252",
      GradleVersions.CURRENT >= GradleVersions.VERSION_8_0,
      `is`(true),
    )

    appBuildFile.writeText(
      // language=Groovy
      """
            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig true
              }

              buildTypes {
                release {
                  minifyEnabled true
                  proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
                }
              }
            }

            sentry {
              debug = true
              includeSourceContext = true
              autoUploadSourceContext = false
              autoUploadProguardMapping = false
              org = "sentry-sdks"
              projectName = "sentry-android"
            }
            """
        .trimIndent()
    )

    sentryPropertiesFile.writeText("")

    val ktContents = testProjectDir.withDummyKtFile()

    val result =
      runner.appendArguments("app:assembleRelease").appendArguments("--configuration-cache").build()

    assertTrue(result.output) { "Configuration cache entry stored." in result.output }
    assertTrue(result.output) { "BUILD SUCCESSFUL" in result.output }

    verifySourceBundleContents(testProjectDir.root, "files/_/com/example/Example.jvm", ktContents)
    // do not bundle build config
    verifySourceBundleContents(testProjectDir.root, "files/_/com/example/BuildConfig.jvm", "")
  }

  @Test
  fun `bundleSources is loaded from the build cache in a checkout at another path`() {
    appBuildFile.writeText(
      // language=Groovy
      """
            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig false
              }
            }

            sentry {
              includeSourceContext = true
              autoUploadSourceContext = false
              autoUploadProguardMapping = false
              org = "sentry-sdks"
              projectName = "sentry-android"
            }
            """
        .trimIndent()
    )
    testProjectDir.withDummyKtFile()
    val buildCacheDir = testProjectDir.newFolder("build-cache").absolutePath.replace("\\", "/")
    File(testProjectDir.root, "settings.gradle")
      .appendText("\nbuildCache { local { directory = file('$buildCacheDir') } }\n")
    val otherCheckout = testProjectDir.newFolder("other-checkout")
    testProjectDir.root
      .listFiles()!!
      .filter { it.name != "build-cache" && it.name != "other-checkout" }
      .forEach { it.copyRecursively(File(otherCheckout, it.name)) }

    val first = runner.appendArguments("--build-cache", "app:sentryBundleSourcesRelease").build()
    val second = runner.withProjectDir(otherCheckout).build()

    assertEquals(SUCCESS, first.task(":app:sentryBundleSourcesRelease")?.outcome)
    assertEquals(FROM_CACHE, second.task(":app:sentryBundleSourcesRelease")?.outcome)
  }

  @Test
  fun `bundleSources resolves the CLI next to the project's own buildscript repositories`() {
    appBuildFile.writeText(
      // language=Groovy
      """
            buildscript {
              repositories {
                mavenCentral()
              }
              dependencies {
                classpath 'com.google.code.gson:gson:2.10.1'
              }
            }

            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig false
              }
            }

            sentry {
              includeSourceContext = true
              autoUploadSourceContext = false
              autoUploadProguardMapping = false
              org = "sentry-sdks"
              projectName = "sentry-android"
            }
            """
        .trimIndent()
    )
    testProjectDir.withDummyKtFile()

    val result = runner.appendArguments("app:sentryBundleSourcesRelease").build()

    assertEquals(SUCCESS, result.task(":app:sentryBundleSourcesRelease")?.outcome)
  }

  @Test
  fun `uploadSourceBundle task is up-to-date on subsequent builds`() {
    runner.appendArguments("app:assembleRelease")
    appBuildFile.writeText(
      // language=Groovy
      """
            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig false
              }

              buildTypes {
                release {
                  minifyEnabled true
                  proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
                }
              }
            }

            sentry {
              includeSourceContext = true
              autoUploadSourceContext = false
              autoUploadProguardMapping = false
              org = "sentry-sdks"
              projectName = "sentry-android"
            }
            """
        .trimIndent()
    )
    testProjectDir.withDummyKtFile()

    val firstBuild = runner.build()

    val subsequentBuild = runner.build()

    assertEquals(firstBuild.task(":app:sentryUploadSourceBundleRelease")?.outcome, SUCCESS)

    assertEquals(subsequentBuild.task(":app:sentryUploadSourceBundleRelease")?.outcome, UP_TO_DATE)

    assertTrue(subsequentBuild.output) { "BUILD SUCCESSFUL" in subsequentBuild.output }
  }

  @Test
  fun `uploadSourceBundle task is not up-to-date on subsequent builds if cli path changes`() {
    runner.appendArguments("app:assembleRelease")
    appBuildFile.writeText(
      // language=Groovy
      """
            plugins {
              id "com.android.application"
              id "io.sentry.android.gradle"
            }

            android {
              namespace 'com.example'

              buildFeatures {
                buildConfig false
              }

              buildTypes {
                release {
                  minifyEnabled true
                  proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
                }
              }
            }

            sentry {
              includeSourceContext = true
              autoUploadSourceContext = false
              autoUploadProguardMapping = false
              org = "sentry-sdks"
              projectName = "sentry-android"
            }
            """
        .trimIndent()
    )
    testProjectDir.withDummyKtFile()

    val firstBuild = runner.build()

    val resolvedCli = File(testProjectDir.root, "app/build/sentry/cli").listFiles()!!.single()
    // Sentry CLI v4 refuses to run under its v3 name, sentry-cli.
    val movedCli = File(testProjectDir.newFolder(), resolvedCli.name)
    resolvedCli.copyTo(movedCli)
    movedCli.setExecutable(true)
    sentryPropertiesFile.writeText("cli.executable=${movedCli.absolutePath}")

    val subsequentBuild = runner.build()

    assertEquals(firstBuild.task(":app:sentryUploadSourceBundleRelease")?.outcome, SUCCESS)

    assertEquals(subsequentBuild.task(":app:sentryUploadSourceBundleRelease")?.outcome, SUCCESS)

    assertTrue(subsequentBuild.output) { "BUILD SUCCESSFUL" in subsequentBuild.output }
  }
}
