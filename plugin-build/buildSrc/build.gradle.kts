plugins {
  `kotlin-dsl`
  id("java-gradle-plugin")
}

repositories {
  maven(url = "https://maven-central.storage-download.googleapis.com/maven2")
  mavenCentral()
  exclusiveContent {
    forRepository { maven(url = "https://repo.gradle.org/gradle/libs-releases") }
    filter { includeGroup("org.gradle.experimental") }
  }
}

sourceSets { main { java.srcDir("../../buildSrc/src/main/java") } }

dependencies { compileOnly(libs.gradleApi) }

gradlePlugin {
  plugins {
    register("aar2jarPlugin") {
      id = "io.sentry.android.gradle.aar2jar"
      implementationClass = "io.sentry.android.gradle.internal.Aar2JarPlugin"
    }
  }
}
