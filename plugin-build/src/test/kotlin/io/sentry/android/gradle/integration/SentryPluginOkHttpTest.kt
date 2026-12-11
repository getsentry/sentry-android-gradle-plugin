package io.sentry.android.gradle.integration

import io.sentry.BuildConfig
import io.sentry.android.gradle.util.AgpVersions
import io.sentry.android.gradle.util.SemVer
import java.io.File
import org.gradle.util.GradleVersion
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class SentryPluginOkHttpTest(private val okHttpVersion: String) :
  BaseSentryPluginTest(BuildConfig.AgpVersion, GradleVersion.current().version) {

  @Test
  fun `instrumented client completes a request to MockWebServer`() {
    assumeTrue(SemVer.parse(androidGradlePluginVersion) >= AgpVersions.VERSION_7_4_0)
    val fixture = File("src/test/resources/testFixtures/okhttp")
    val source = File(testProjectDir.root, "app/src/main/java/com/example/OkHttpSmokeTest.java")
    source.parentFile.mkdirs()
    File(fixture, "OkHttpSmokeTest.java").copyTo(source)
    appBuildFile.appendText("\n" + File(fixture, "smoke-test.gradle").readText())

    runner
      .appendArguments(
        ":app:okHttpSmokeTest",
        "-PokHttpVersion=$okHttpVersion",
        "-PsentrySdkVersion=${BuildConfig.SdkVersion}",
      )
      .build()
  }

  companion object {
    @JvmStatic
    @Parameterized.Parameters(name = "OkHttp {0}")
    fun versions() = listOf("4.12.0", "5.0.0")
  }
}
