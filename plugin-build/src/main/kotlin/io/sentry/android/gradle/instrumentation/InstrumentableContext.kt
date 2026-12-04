@file:Suppress("UnstableApiUsage")

package io.sentry.android.gradle.instrumentation

import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData

data class MethodContext(
  val access: Int,
  val name: String?,
  val descriptor: String?,
  val signature: String?,
  val exceptions: List<String>?,
)

fun ClassData.toClassContext(): ClassContext =
  object : ClassContext {
    override val currentClassData: ClassData = this@toClassContext

    override fun loadClassData(className: String): ClassData? = null
  }
