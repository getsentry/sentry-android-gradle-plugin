package io.sentry.android.gradle.util

import com.android.build.api.AndroidPluginVersion
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class AgpVersionsTest {

  @Test
  fun `agp versions`() {
    assertTrue { SemVer.parse("7.4.0-rc01") >= AgpVersions.VERSION_7_4_0 }
  }

  @Test
  fun `AndroidPluginVersion converts to SemVer`() {
    assertEquals(SemVer(8, 11, 1), AndroidPluginVersion(8, 11, 1).toSemVer())
    assertEquals(SemVer(7, 4, 0, "rc01"), AndroidPluginVersion(7, 4, 0).rc(1).toSemVer())
    assertEquals(SemVer(9, 3, 0, "alpha01"), AndroidPluginVersion(9, 3, 0).alpha(1).toSemVer())
    assertEquals(SemVer(9, 3, 0, "beta12"), AndroidPluginVersion(9, 3, 0).beta(12).toSemVer())
    assertEquals(SemVer(8, 0, 0, "dev"), AndroidPluginVersion(8, 0, 0).dev().toSemVer())
    assertTrue { AndroidPluginVersion(7, 4, 0).rc(1).toSemVer() >= AgpVersions.VERSION_7_4_0 }
    assertTrue { AndroidPluginVersion(7, 3, 1).toSemVer() < AgpVersions.VERSION_7_4_0 }
    assertTrue { AndroidPluginVersion(9, 3, 0).alpha(1).toSemVer() >= AgpVersions.VERSION_9_3_0 }
  }
}
