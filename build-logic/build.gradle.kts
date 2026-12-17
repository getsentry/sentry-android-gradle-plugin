plugins {
  `kotlin-dsl`
  alias(libs.plugins.spotless)
}

dependencies {
  val agpVersion = System.getenv("VERSION_AGP") ?: libs.versions.agp.get()
  compileOnly("com.android.tools.build:gradle-api:$agpVersion")
}

spotless {
  kotlin {
    ktfmt(libs.versions.ktfmt.get()).googleStyle()
    target("**/*.kt")
  }
  kotlinGradle {
    ktfmt(libs.versions.ktfmt.get()).googleStyle()
    target("**/*.kts")
  }
}

gradlePlugin {
  plugins {
    register("dependencyMatrix") {
      id = "io.sentry.dependency-matrix"
      implementationClass = "io.sentry.gradle.DependencyMatrixPlugin"
    }
  }
}
