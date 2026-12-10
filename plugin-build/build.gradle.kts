import com.vanniktech.maven.publish.tasks.JavadocJar
import groovy.json.JsonOutput
import io.sentry.android.gradle.internal.ASMifyTask
import io.sentry.android.gradle.internal.BootstrapAndroidSdk
import java.net.URI
import java.security.MessageDigest
import java.util.Properties
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.jetbrains.dokka.gradle.DokkaTask
import org.jetbrains.kotlin.config.KotlinCompilerVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11
import org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
  groovy
  alias(libs.plugins.kotlin) version BuildPluginsVersion.KOTLIN
  id("distribution")
  alias(libs.plugins.dokka)
  id("java-gradle-plugin")
  alias(libs.plugins.mavenPublish)
  alias(libs.plugins.spotless)
  // we need this plugin in order to include .aar dependencies into a pure java project, which the
  // gradle plugin is
  id("io.sentry.android.gradle.aar2jar")
  alias(libs.plugins.buildConfig)
}

BootstrapAndroidSdk.locateAndroidSdk(project, extra)

val androidSdkPath: String? by extra
val testImplementationAar by configurations.getting // this converts .aar into .jar dependencies

val fixtureClasspath: Configuration by configurations.creating

dependencies {
  compileOnly(libs.gradleApi)
  compileOnly(libs.agp)
  compileOnly(libs.proguard)

  implementation(libs.asm)
  implementation(libs.asmCommons)

  compileOnly("org.jetbrains.kotlin:kotlin-gradle-plugin:${KotlinCompilerVersion.VERSION}")

  implementation(libs.sentry)

  testImplementation(gradleTestKit())
  testImplementation(kotlin("test"))
  testImplementation(Libs.AGP)
  testImplementation(libs.proguard)
  testImplementation(libs.junit)
  testImplementation(libs.mockitoKotlin)
  testImplementation(libs.truth)

  testImplementation(libs.asm)
  testImplementation(libs.asmCommons)
  testRuntimeOnly(libs.asmLatest)

  // we need these dependencies for tests, because the bytecode verifier also analyzes superclasses
  testImplementationAar(libs.androidxCore)
  testImplementationAar(libs.roomRuntimeAndroid)
  testImplementationAar(libs.room3RuntimeAndroid)
  testImplementation(libs.sample.coroutines.core)
  testImplementationAar(libs.sentryAndroid)
  testImplementationAar(libs.sqlite)
  testImplementationAar(libs.sqliteFramework)
  testImplementationAar(libs.sentryAndroidOkhttp)
  testImplementation(libs.sentryOkhttp)

  testRuntimeOnly(files(androidSdkPath))

  // Needed to read contents from APK/Source Bundles
  testImplementation(libs.arscLib)
  testImplementation(libs.zip4j)
}

// The compatibility test matrix (test-matrix-agp-gradle.yaml) overrides AGP/Kotlin/Gradle
// versions via env vars, which deliberately diverges from the lockfile. Only lock the
// canonical build; matrix builds resolve their own versions.
val isVersionOverrideBuild =
  System.getenv("VERSION_AGP") != null || System.getenv("VERSION_KOTLIN") != null

// Regenerate the lockfile and verification metadata after changing dependencies; see
// CONTRIBUTING.md.
if (!isVersionOverrideBuild) {
  dependencyLocking { lockAllConfigurations() }
}

// Resolves every configuration so verification covers the whole graph, not just what the requested
// tasks need. CI verifies through this without writing anything; mirrors the compiler plugin's.
tasks.register("resolveAll") {
  notCompatibleWithConfigurationCache("Filters configurations at execution time")
  doLast { configurations.filter { it.isCanBeResolved }.forEach { it.resolve() } }
}

tasks.register("resolveAndLockAll") {
  dependsOn("resolveAll")
  doFirst {
    require(gradle.startParameter.isWriteDependencyLocks) {
      "$path must be run from the command line with the `--write-locks` flag"
    }
  }
}

java {
  sourceCompatibility = JavaVersion.VERSION_11
  targetCompatibility = JavaVersion.VERSION_11
}

// Tests need JVM 17 because the CI matrix tests against AGP 9.3+ (compiled with JVM 17 bytecode),
// but production stays on JVM 11 to support hybrid/gaming SDKs that lag behind native tooling.
val jvm17TestCompileTasks = setOf("compileTestJava", "compileTestKotlin")

tasks.withType<JavaCompile>().configureEach {
  if (name in jvm17TestCompileTasks) {
    targetCompatibility = JavaVersion.VERSION_17.toString()
  }
}

// We need to compile Groovy first and let Kotlin depend on it.
// See https://docs.gradle.org/6.1-rc-1/release-notes.html#compilation-order
tasks.withType<GroovyCompile>().configureEach {
  sourceCompatibility = JavaVersion.VERSION_11.toString()
  targetCompatibility = JavaVersion.VERSION_11.toString()

  // we don't need the groovy compile task for compatibility source sets
  val ignoreTask = name.contains("agp", ignoreCase = true)
  isEnabled = !ignoreTask
  if (!ignoreTask) {
    classpath = sourceSets["main"].compileClasspath
  }
}

tasks.withType<KotlinCompile>().configureEach {
  if (!name.contains("agp", ignoreCase = true)) {
    libraries.from.addAll(files(sourceSets["main"].groovy.classesDirectory))
  }

  compilerOptions {
    jvmTarget.set(if (name in jvm17TestCompileTasks) JVM_17 else JVM_11)
    // Kotlin supports current + 3 previous language versions.
    // We want 1.8, but if the compiler no longer supports it, use the oldest it does support.
    // e.g. Kotlin 2.1 oldest=1.8, Kotlin 2.3 oldest=2.0
    val compilerParts = KotlinCompilerVersion.VERSION.split(".")
    val compilerFlat = compilerParts[0].toInt() * 10 + compilerParts[1].toInt()
    val oldestFlat = maxOf(compilerFlat - 3, 18) // 18 = Kotlin 1.8
    val kotlinLangVersion = KotlinVersion.valueOf("KOTLIN_${oldestFlat / 10}_${oldestFlat % 10}")
    languageVersion.set(kotlinLangVersion)
    apiVersion.set(kotlinLangVersion)
  }
}

// Append any extra dependencies to the test fixtures via a custom configuration classpath. This
// allows us to apply additional plugins in a fixture while still leveraging dependency resolution
// and de-duplication semantics.
tasks.named("pluginUnderTestMetadata").configure {
  (this as PluginUnderTestMetadata).pluginClasspath.from(fixtureClasspath)
}

tasks.withType<Test>().named("test").configure {
  maxParallelForks = 2

  // Cap JVM args per test
  minHeapSize = "128m"
  maxHeapSize = "1g"

  filter { excludeTestsMatching("io.sentry.android.gradle.integration.*") }
}

// Temporary, until the pinned Sentry CLI version is on Maven Central: stages it in the layout
// that getsentry/toolkit publishes, with Gradle module metadata, in the test repository that the
// integration tests and the sample apps resolve it from.
abstract class StageSentryCli : DefaultTask() {
  @get:InputFile abstract val cliProperties: RegularFileProperty

  @get:OutputDirectory abstract val repository: DirectoryProperty

  @TaskAction
  fun stage() {
    val properties = Properties().apply { cliProperties.get().asFile.inputStream().use(::load) }
    val version = properties.getProperty("version")
    val dir = repository.get().dir("io/sentry/sentry-cli/$version").asFile
    dir.mkdirs()
    File(dir, "sentry-cli-$version.pom")
      .writeText(
        "<project><!-- do_not_remove: published-with-gradle-metadata -->" +
          "<modelVersion>4.0.0</modelVersion><groupId>io.sentry</groupId>" +
          "<artifactId>sentry-cli</artifactId><version>$version</version>" +
          "<packaging>pom</packaging></project>"
      )
    val variants =
      mapOf(
          "darwin-arm64" to "osx-aarch_64",
          "darwin-x64" to "osx-x86_64",
          "linux-arm64" to "linux-aarch_64",
          "linux-x64" to "linux-x86_64",
          "linux-arm64-musl" to "linux-aarch_64-musl",
          "linux-x64-musl" to "linux-x86_64-musl",
          "windows-arm64.exe" to "windows-aarch_64",
          "windows-x64.exe" to "windows-x86_64",
        )
        .map { (target, classifier) ->
          val checksum = properties.getProperty("sentry-$target.gz")
          val name = "sentry-cli-$version-$classifier.gz"
          val archive = File(dir, name)
          if (!archive.exists() || digest(archive, "SHA-256") != checksum) {
            URI("https://downloads.sentry-cdn.com/sentry-cli/$version/sentry-$target.gz")
              .toURL()
              .openStream()
              .use { input -> archive.outputStream().use { input.copyTo(it) } }
            check(digest(archive, "SHA-256") == checksum) {
              "$archive doesn't match the pinned SHA-256"
            }
          }
          val parts = target.removeSuffix(".exe").split("-")
          mapOf(
            "name" to classifier,
            "attributes" to
              mapOf(
                "org.gradle.native.architecture" to if (parts[1] == "x64") "x86-64" else "aarch64",
                "org.gradle.native.operatingSystem" to
                  if (parts[0] == "darwin") "macos" else parts[0],
              ) + listOfNotNull(parts.getOrNull(2)?.let { "io.sentry.cli.libc" to it }),
            "files" to
              listOf(
                mapOf(
                  "name" to name,
                  "url" to name,
                  "size" to archive.length(),
                  "sha512" to digest(archive, "SHA-512"),
                  "sha256" to checksum,
                  "sha1" to digest(archive, "SHA-1"),
                  "md5" to digest(archive, "MD5"),
                )
              ),
          )
        }
    val component =
      mapOf(
        "group" to "io.sentry",
        "module" to "sentry-cli",
        "version" to version,
        "attributes" to mapOf("org.gradle.status" to "release"),
      )
    File(dir, "sentry-cli-$version.module")
      .writeText(
        JsonOutput.toJson(
          mapOf("formatVersion" to "1.1", "component" to component, "variants" to variants)
        )
      )
  }

  private fun digest(file: File, algorithm: String): String =
    MessageDigest.getInstance(algorithm).digest(file.readBytes()).joinToString("") {
      "%02x".format(it)
    }
}

val stageSentryCli =
  tasks.register<StageSentryCli>("stageSentryCli") {
    cliProperties.set(layout.projectDirectory.file("sentry-cli.properties"))
    repository.set(layout.projectDirectory.dir("../build/mavenTestRepo"))
  }

tasks.register<Test>("integrationTest").configure {
  group = "verification"
  description = "Runs the integration tests"
  testClassesDirs = sourceSets["test"].output.classesDirs
  classpath = sourceSets["test"].runtimeClasspath

  // for some reason Gradle > 8.10 doesn't pick up the pluginUnderTestMetadata classpath, so we
  // need to add it manually
  classpath += layout.files(project.layout.buildDirectory.dir("pluginUnderTestMetadata"))

  maxParallelForks = 2

  // Cap JVM args per test
  minHeapSize = "128m"
  maxHeapSize = "1g"

  jvmArgs =
    listOf(
      "--add-opens=java.base/java.lang=ALL-UNNAMED",
      "--add-opens=java.base/java.io=ALL-UNNAMED",
      "--add-opens=java.base/java.util=ALL-UNNAMED",
      "--add-opens=java.base/java.lang.invoke=ALL-UNNAMED",
      "--add-opens=java.base/java.net=ALL-UNNAMED",
      "--add-opens=java.base/java.util.concurrent.atomic=ALL-UNNAMED",
    )

  filter { includeTestsMatching("io.sentry.android.gradle.integration.*") }
  dependsOn(tasks.withType<PluginUnderTestMetadata>())
  dependsOn(stageSentryCli)
}

gradlePlugin {
  plugins {
    register("sentryPlugin") {
      id = "io.sentry.android.gradle"
      implementationClass = "io.sentry.android.gradle.SentryPlugin"
    }
    register("kotlinCompilerPlugin") {
      id = "io.sentry.kotlin.compiler.gradle"
      implementationClass = "io.sentry.kotlin.gradle.SentryKotlinCompilerGradlePlugin"
    }
    register("sentryJvmPlugin") {
      id = "io.sentry.jvm.gradle"
      implementationClass = "io.sentry.jvm.gradle.SentryJvmPlugin"
    }
    register("sentrySnapshotMetadataPlugin") {
      id = "io.sentry.android.snapshot.metadata"
      implementationClass =
        "io.sentry.android.gradle.snapshot.metadata.SentrySnapshotMetadataPlugin"
    }
  }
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

distributions {
  main {
    contents {
      from("build/libs")
      from("build/publications/pluginMaven")
    }
  }
  create("sentryPluginMarker") {
    contents { from("build/publications/sentryPluginPluginMarkerMaven") }
  }
  create("sentryKotlinCompilerPluginMarker") {
    contents { from("build/publications/kotlinCompilerPluginPluginMarkerMaven") }
  }
  create("sentryJvmPluginMarker") {
    contents { from("build/publications/sentryJvmPluginPluginMarkerMaven") }
  }
  create("sentrySnapshotMetadataPluginMarker") {
    contents { from("build/publications/sentrySnapshotMetadataPluginPluginMarkerMaven") }
  }
}

tasks.named("distZip") {
  dependsOn("publishToMavenLocal")
  onlyIf { inputs.sourceFiles.isEmpty.not().also { require(it) { "No distribution to zip." } } }
}

tasks.named("distTar").configure {
  dependsOn(
    "dokkaJavadocJar",
    "jar",
    "sourcesJar",
    "generateMetadataFileForPluginMavenPublication",
    "generatePomFileForPluginMavenPublication",
  )
}

tasks.named("sentryJvmPluginMarkerDistTar").configure {
  dependsOn(
    "generatePomFileForSentryJvmPluginPluginMarkerMavenPublication",
    "generatePomFileForKotlinCompilerPluginPluginMarkerMavenPublication",
  )
}

tasks.named("sentryJvmPluginMarkerDistZip").configure {
  dependsOn("generatePomFileForSentryJvmPluginPluginMarkerMavenPublication")
}

tasks.named("dokkaHtml").configure { dependsOn("compileGroovy") }

tasks.named("sentryKotlinCompilerPluginMarkerDistTar").configure {
  dependsOn("generatePomFileForKotlinCompilerPluginPluginMarkerMavenPublication")
}

tasks.named("sentryKotlinCompilerPluginMarkerDistZip").configure {
  dependsOn("generatePomFileForKotlinCompilerPluginPluginMarkerMavenPublication")
}

tasks.named("sentryPluginMarkerDistTar").configure {
  dependsOn("generatePomFileForSentryPluginPluginMarkerMavenPublication")
}

tasks.named("sentryPluginMarkerDistZip").configure {
  dependsOn("generatePomFileForSentryPluginPluginMarkerMavenPublication")
}

tasks.named("sentrySnapshotMetadataPluginMarkerDistTar").configure {
  dependsOn("generatePomFileForSentrySnapshotMetadataPluginPluginMarkerMavenPublication")
}

tasks.named("sentrySnapshotMetadataPluginMarkerDistZip").configure {
  dependsOn("generatePomFileForSentrySnapshotMetadataPluginPluginMarkerMavenPublication")
}

tasks.withType<Test>().configureEach {
  testLogging {
    events = setOf(TestLogEvent.SKIPPED, TestLogEvent.PASSED, TestLogEvent.FAILED)
    showStandardStreams = true
  }
}

// The plugin downloads the CLI binary for the build host on demand and checks it against these
// checksums, so only the pins ship in the jar.
tasks.named<ProcessResources>("processResources").configure {
  from("sentry-cli.properties") { into("io/sentry/android/gradle") }
}

buildConfig {
  useKotlinOutput()
  packageName("io.sentry")
  className("BuildConfig")

  buildConfigField("String", "Version", provider { "\"${project.version}\"" })
  buildConfigField("String", "SdkVersion", libs.versions.sentry.map { "\"$it\"" })
  buildConfigField("String", "AgpVersion", provider { "\"${BuildPluginsVersion.AGP}\"" })
  buildConfigField("String", "CliVersion", propertyVersionProvider("sentry-cli.properties"))
  buildConfigField(
    "String",
    "ComposablePreviewScannerVersion",
    propertyVersionProvider("composable-preview-scanner.properties"),
  )
}

fun propertyVersionProvider(fileName: String): Provider<String> =
  providers.fileContents(layout.projectDirectory.file(fileName)).asText.map { content ->
    "\"${Properties().apply { load(content.reader()) }.getProperty("version")}\""
  }

tasks.register<ASMifyTask>("asmify")

tasks.named("check").configure { dependsOn(tasks.named("validatePlugins")) }

tasks.withType<ValidatePlugins>().configureEach {
  failOnWarning.set(true)
  enableStricterValidation.set(true)
}

plugins.withId("com.vanniktech.maven.publish.base") {
  configure<PublishingExtension> {
    repositories {
      maven {
        name = "mavenCentralSnapshots"
        url = uri("https://central.sonatype.com/repository/maven-snapshots/")
        credentials {
          username = findProperty("mavenCentralUsername")?.toString()
          password = findProperty("mavenCentralPassword")?.toString()
        }
      }
    }
  }
}

tasks.withType<DokkaTask>().configureEach {
  notCompatibleWithConfigurationCache("Cannot serialize configuration")
}

tasks.withType<JavadocJar>().configureEach {
  notCompatibleWithConfigurationCache("Cannot serialize configuration")
}
