import org.jetbrains.kotlin.gradle.plugin.getKotlinPluginVersion

plugins {
  alias(libs.plugins.androidApplication) version BuildPluginsVersion.AGP
  alias(libs.plugins.kotlinAndroid) version BuildPluginsVersion.KOTLIN
  alias(libs.plugins.ksp) version BuildPluginsVersion.KSP
  id("io.sentry.android.gradle")
  id("io.sentry.kotlin.compiler.gradle")
  id("io.sentry.dependency-matrix")
}

if (getKotlinPluginVersion() >= "2.0.0") {
  apply(plugin = "org.jetbrains.kotlin.plugin.compose")
}

// useful for local debugging of the androidx.sqlite lib
// make sure to checkout the lib from
// https://github.com/androidx/androidx/tree/androidx-main/sqlite/sqlite-framework
// configurations.all {
//    resolutionStrategy.dependencySubstitution {
//        substitute(module("androidx.sqlite:sqlite-framework")).using(project(":sqlite-framework"))
//    }
// }

android {
  compileSdk = 37
  compileSdkMinor = 0
  defaultConfig {
    minSdk = LibsVersion.MIN_SDK_VERSION
    targetSdk = LibsVersion.SDK_VERSION
    versionCode = 1
    versionName = "1.0"
  }
  buildTypes {
    getByName("release") {
      isMinifyEnabled = true
      proguardFiles.add(getDefaultProguardFile("proguard-android-optimize.txt"))
      signingConfig = signingConfigs.getByName("debug")
    }
  }

  flavorDimensions += "environment"
  // just a random product flavor for compatibility testing against AGP
  productFlavors {
    create("staging") {
      dimension = "environment"
      versionNameSuffix = "-staging"
    }
  }

  signingConfigs {
    getByName("debug") {
      storeFile = file("debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  namespace = "io.sentry.samples.instrumentation"

  buildFeatures { compose = true }

  composeOptions { kotlinCompilerExtensionVersion = "1.4.6" }

  testOptions.unitTests.isIncludeAndroidResources = true
}

kotlin { jvmToolchain(17) }

// useful, when we want to modify room-generated classes, and then compile them into .class files
// so room does not re-generate and overwrite our changes
// afterEvaluate {
//    tasks.getByName("kaptDebugKotlin").enabled = false
// }

val latestOkHttpVersion = dependencyMatrix.latestVersion("okhttp-versions.json")

dependencies {
  implementation(libs.sample.androidx.recyclerView)
  implementation(libs.sample.androidx.lifecycle)
  implementation(libs.sample.androidx.appcompat)

  implementation(libs.sample.androidx.composeRuntime)
  implementation(libs.sample.androidx.composeActivity)
  implementation(libs.sample.androidx.composeFoundation)
  implementation(libs.sample.androidx.composeFoundationLayout)
  implementation(libs.sample.androidx.composeNavigation)

  implementation(libs.sample.coroutines.core)
  implementation(libs.sample.coroutines.android)

  implementation(libs.sample.room.runtime)
  implementation(libs.sample.room.ktx)

  implementation(libs.sample.timber.timber)
  implementation(project(":examples:android-room-lib"))
  implementation(libs.sample.fragment.fragmentKtx)
  implementation("com.squareup.okhttp3:okhttp:$latestOkHttpVersion")

  ksp(libs.sample.room.compiler)

  testImplementation(libs.junit)
  testImplementation(libs.truth)
  testImplementation(libs.sample.robolectric)
  testImplementation("com.squareup.okhttp3:mockwebserver:$latestOkHttpVersion")
}

dependencyMatrix {
  instrumentedUnitTests(
    name = "okhttp",
    groups = listOf("com.squareup.okhttp3"),
    versionsFile = "okhttp-versions.json",
  )
}

sentry {
  debug.set(true)
  autoUploadProguardMapping.set(CI.canAutoUpload())

  includeSourceContext.set(CI.canAutoUpload())
  autoUploadSourceContext.set(CI.canAutoUpload())
  additionalSourceDirsForSourceContext.set(setOf("src/custom/java"))

  org.set("sentry-sdks")
  projectName.set("sentry-android")
  telemetryDsn.set(CI.SENTRY_SDKS_DSN)

  tracingInstrumentation { forceInstrumentDependencies.set(true) }
}
