package io.sentry.android.gradle.instrumentation

import io.sentry.android.gradle.instrumentation.fakes.TestClassData
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class InstrumentableContextTest {

  @Test
  fun `toClassContext wraps currentClassData and returns null for loadClassData`() {
    val classData = TestClassData("com.example.App")
    val context = classData.toClassContext()

    assertEquals(classData, context.currentClassData)
    assertNull(context.loadClassData("com.example.Other"))
  }
}
