# Changelog

## Unreleased

### Breaking Changes

- Move to Sentry CLI v4 and resolve it as a Gradle dependency instead of bundling it ([#1535](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1535))
  - The plugin resolves only the Sentry CLI binary for the build host, as the Maven Central dependency `io.sentry:sentry-cli:<version>`. Gradle picks the binary for the host by the OS, architecture and libc attributes in the module's Gradle module metadata. It resolves it from the repositories the project already declares, including the ones in `settings.gradle`, and adds none. Gradle's `--offline`, proxy settings, repository mirrors, dependency cache and `--refresh-dependencies` apply to it as to any dependency.
  - Builds whose repositories don't include Maven Central or a mirror of it need `cli.executable` in `sentry.properties`, which skips the resolution.
  - Builds with [dependency verification](https://docs.gradle.org/current/userguide/dependency_verification.html) need an entry for the CLI archive of every OS and architecture that builds the app. Run `./gradlew --write-verification-metadata sha256 :app:unpackSentryCli` on each of them to add one.
  - `cli.executable` must point to a Sentry CLI v4 (`sentry`) binary, which must not be named `sentry-cli`.
  - Sentry CLI v4 has no 32-bit (i686, armv7) builds.
  - The plugin passes `defaults.org`, `defaults.project`, `defaults.url` and `auth.token` from `sentry.properties` to the CLI. Other `sentry.properties` keys are ignored, with a warning. See the [migration guide](https://cli.sentry.dev/migrating-from-v3/#configuration).

### Fixes

- Fix builds failing with `Task ':app:generateSentryBundleId<Variant>' uses this output of task '<generatorTask>' without declaring an explicit or implicit dependency` when `includeSourceContext = true` and plugins (such as Compose Multiplatform resources or SQLDelight) register generated Kotlin source directories ([#1540](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1540))
  - `generateSentryBundleId` and `sentryCollectSources` now retain task dependencies from Kotlin and additional source providers as well as Java source providers.

### Performance

- Mark auto-install component metadata rules as `@CacheableRule` so Gradle caches their dependency resolution results across builds ([#1537](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1537))

## 6.29.0

### Features

- Add WebView tracing instrumentation, which connects the app's trace with web content in a `WebView` on every `loadUrl` call ([#1505](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1505))
  - Enabled by default in the plugin; disable it via `sentry.tracingInstrumentation.webView.enabled = false`.
  - Trace propagation stays inactive until you configure allowed hosts in the SDK with `options.webViewTracing.allowedHosts`.
  - Requires Sentry Android SDK 8.67.0 or newer.

### Fixes

- Fix builds failing with `Circular dependency between the following tasks: :app:copyFlutterAssets<Variant>` and `:app:injectSentryDebugMetaPropertiesIntoAssets<Variant>` on Flutter 3.50.1 and newer ([#1534](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1534))
  - On older Sentry plugin versions, be sure to apply the Sentry plugin after the Flutter plugin.

### Dependencies

- Bump ComposablePreviewScanner from v0.10.1 to v0.11.1 ([#1523](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1523), [#1533](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1533))
  - [changelog](https://github.com/sergio-sastre/ComposablePreviewScanner/blob/master/CHANGELOG.md#0111)
  - [diff](https://github.com/sergio-sastre/ComposablePreviewScanner/compare/0.10.1...0.11.1)
- Bump Android SDK from v8.66.0 to v8.68.0 ([#1526](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1526), [#1536](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1536))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8680)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.66.0...8.68.0)

## 6.28.0

### Fixes

- Instrument classes when Gradle reuses the configuration cache ([#1513](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1513))
  - The resolved Sentry versions now reach the bytecode transform as a declared input instead of a build service mutated from `afterResolve`, which never ran on a build that reused the configuration cache. The versions also key the build cache, so an uninstrumented entry can no longer be served to later builds.
- Fix auto-install using another project's Sentry version or enabled flag in multi-project builds ([#1352](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1352))
  - All auto-install rules are now registered once a project's dependencies are known, so they run after component metadata rules declared in build scripts. Previously only the Spring rules were registered that late.

### Dependencies

- Bump Android SDK from v8.64.0 to v8.66.0 ([#1507](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1507), [#1511](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1511))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8660)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.64.0...8.66.0)
- Bump ComposablePreviewScanner from v0.10.0 to v0.10.1 ([#1510](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1510))
  - [changelog](https://github.com/sergio-sastre/ComposablePreviewScanner/blob/master/CHANGELOG.md#0101)
  - [diff](https://github.com/sergio-sastre/ComposablePreviewScanner/compare/0.10.0...0.10.1)

## 6.27.0

### Features

- Add experimental `sentry.snapshots.previews.testClassCount` option to split the generated Compose preview snapshot tests across several test classes, so that Gradle can run them in parallel forks ([#1496](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1496))

### Dependencies

- Bump Android SDK from v8.63.0 to v8.64.0 ([#1504](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1504))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8640)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.63.0...8.64.0)

## 6.26.0

### Dependencies

- Bump ComposablePreviewScanner from v0.9.3 to v0.10.0 ([#1493](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1493))
  - [changelog](https://github.com/sergio-sastre/ComposablePreviewScanner/blob/master/CHANGELOG.md#0100)
  - [diff](https://github.com/sergio-sastre/ComposablePreviewScanner/compare/0.9.3...0.10.0)
- Bump Android SDK from v8.62.0 to v8.63.0 ([#1495](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1495))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8630)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.62.0...8.63.0)

## 6.25.0

### Dependencies

- Bump CLI from v3.8.0 to v3.8.2 ([#1476](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1476), [#1478](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1478))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#382)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.8.0...3.8.2)
- Bump Android SDK from v8.61.0 to v8.62.0 ([#1477](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1477), [#1482](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1482))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8620)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.61.0...8.62.0)

## 6.24.0

### Fixes

- Fix `LimitExceededException: Too many operations` during instrumentation when ASM 9.11+ is on the build classpath ([#1473](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1473))
- Fix capitalized boolean manifest metadata values such as `False` being ignored, which crashed apps on startup that disable auto-init with `io.sentry.auto-init="False"` ([#1460](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1460))

### Dependencies

- Bump Android SDK from v8.58.0 to v8.61.0 ([#1461](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1461), [#1466](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1466), [#1471](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1471))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8610)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.58.0...8.61.0)

## 6.23.0

### Features

- Track the Kotlin Gradle plugin version in build telemetry ([#1452](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1452))

### Fixes

- Fix snapshot tests failing for previews that set both `widthDp` and `heightDp` and contain lazy lists or other scrollables ([#1457](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1457))
- Fix snapshots of previews wider than they are tall rendering with width and height swapped ([#1458](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1458))
- Stop warning about AGP application optimization on AGP versions where the public `isMinifyEnabled` API covers it (9.3.3, 9.4.1, 9.5.0-alpha06) ([#1453](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1453))

### Dependencies

- Bump Android SDK from v8.56.0 to v8.58.0 ([#1451](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1451), [#1459](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1459))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8580)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.56.0...8.58.0)
- Bump CLI from v3.7.0 to v3.8.0 ([#1450](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1450))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#380)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.7.0...3.8.0)

## 6.22.0

### Security

- Verify the plugin's own build dependencies with PGP signatures instead of checksums ([#1433](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1433))

### Dependencies

- Bump Android SDK from v8.55.0 to v8.56.0 ([#1445](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1445))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8560)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.55.0...8.56.0)

## 6.21.0

### Fixes

- Fix snapshot task wiring failing with `InvalidUserDataException` on application modules with multiple flavors ([#1431](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1431))

### Security

- Verify the Kotlin compiler plugin's build dependencies with PGP signatures ([#1423](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1423), [#1430](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1430))

### Dependencies

- Bump CLI from v3.6.2 to v3.7.0 ([#1428](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1428))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#370)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.6.2...3.7.0)
- Bump Android SDK from v8.54.0 to v8.55.0 ([#1435](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1435))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8550)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.54.0...8.55.0)

## 6.20.0

### Features

- Allow per-variant overrides for tracing instrumentation and runtime optimizations via reverse DSL ([#1420](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1420))
  - This allows you to enable and disable features per variant.  
  ```kotlin
  sentry {
    tracingInstrumentation { enabled.set(false) }
  
    variants {
      create("debug") {
        tracingInstrumentation { enabled.set(true) }
        runtimeOptimizations { enabled.set(true) }
      }
    }
  }
  ```

### Fixes

- Avoid resolving the runtime classpath during Gradle configuration when SDK runtime optimizations are enabled ([#1404](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1404))

### Performance

- Resolve Sentry manifest metadata at build time to reduce Android SDK initialization overhead ([#1405](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1405))

### Dependencies

- Bump ComposablePreviewScanner from v0.9.2 to v0.9.3 ([#1408](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1408))
  - [changelog](https://github.com/sergio-sastre/ComposablePreviewScanner/blob/master/CHANGELOG.md#093)
  - [diff](https://github.com/sergio-sastre/ComposablePreviewScanner/compare/0.9.2...0.9.3)
- Bump Android SDK from v8.53.0 to v8.54.0 ([#1421](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1421))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8540)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.53.0...8.54.0)

## 6.19.0

### Fixes

- Detect AGP `optimization.enable` when the variant is wrapped by AGP analytics ([#1382](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1382))
  - This fixes `java.lang.NoSuchMethodException: com.android.build.api.component.analytics.AnalyticsEnabledApplicationVariant_Decorated.getOptimizationCreationConfig()`

### Dependencies

- Bump ComposablePreviewScanner from v0.9.1 to v0.9.2 ([#1381](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1381))
  - [changelog](https://github.com/sergio-sastre/ComposablePreviewScanner/blob/master/CHANGELOG.md#092)
  - [diff](https://github.com/sergio-sastre/ComposablePreviewScanner/compare/0.9.1...0.9.2)
- Bump Android SDK from v8.52.0 to v8.53.0 ([#1400](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1400))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8530)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.52.0...8.53.0)

## 6.18.0

### Fixes

- Support ProGuard mapping tasks when R8 is enabled with the AGP app `optimization.enable` DSL ([#1376](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1376))

### Performance

- Eliminate reflection for known optional Sentry SDK class-availability checks, reducing SDK initialization time by about 1% in an absent-heavy startup benchmark ([#1375](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1375))
  - This optimization is enabled by default. If it causes problems, disable it with `sentry.runtimeOptimizations.enabled = false`.

### Dependencies

- Bump Android SDK from v8.51.0 to v8.52.0 ([#1378](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1378))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8520)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.51.0...8.52.0)

## 6.17.0

### Breaking Changes

- This breaking change is only for customers using self-hosted Sentry together with a user auth token (not an org auth token) and the url and auth token are configured separately:
  - If so, this breaking change applies to you in order to patch a security flaw. [Please read this](https://github.com/getsentry/sentry-cli/issues/3380#issuecomment-5059013026) for further details.

### Dependencies

- Bump CLI from v3.6.1 to v3.6.2 ([#1373](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1373))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#362)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.6.1...3.6.2)
- Bump Android SDK from v8.50.1 to v8.51.0 ([#1374](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1374))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8510)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.50.1...8.51.0)

## 6.16.0

### Features

- Emit `canvas_theme` (`light`/`dark`) in the generated snapshot sidecar metadata, derived from the Compose `@Preview` `uiMode` ([#1364](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1364))

### Dependencies

- Bump CLI from v3.6.0 to v3.6.1 ([#1367](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1367))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#361)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.6.0...3.6.1)
- Bump Android SDK from v8.49.0 to v8.50.1 ([#1372](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1372))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8501)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.49.0...8.50.1)

## 6.15.0

### Features

- Mark the `sizeAnalysis` extension as stable by removing its `@Experimental` annotation ([#1361](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1361))
- Fail the build when OpenTelemetry is downgraded below the version the Sentry OpenTelemetry integration requires ([#1350](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1350))
  - The `sentry-opentelemetry-*` artifacts are built against specific OpenTelemetry versions. When another dependency management mechanism (most commonly Spring Boot `io.spring.dependency-management`) forces OpenTelemetry below the version a Sentry integration requires, running against those downgraded versions can cause `ClassNotFoundException` / `NoSuchMethodError` at runtime. The new `verifySentryOpenTelemetryVersions` task detects this downgrade and fails the build early with guidance on how to fix it.
  - You may disable this check by setting `sentry.verifyOpenTelemetryVersions = false`

### Fixes

- Use Sentry BOM versions for auto-installed SDK dependencies ([#1349](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1349))

### Dependencies

- Bump Android SDK from v8.47.0 to v8.49.0 ([#1359](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1359), [#1362](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1362))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8490)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.47.0...8.49.0)
- Bump ComposablePreviewScanner from v0.9.0 to v0.9.1 ([#1357](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1357))
  - [changelog](https://github.com/sergio-sastre/ComposablePreviewScanner/blob/master/CHANGELOG.md#091)
  - [diff](https://github.com/sergio-sastre/ComposablePreviewScanner/compare/0.9.0...0.9.1)

## 6.14.0

### Dependencies

- Bump Android SDK from v8.45.0 to v8.47.0 ([#1343](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1343), [#1353](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1353))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8470)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.45.0...8.47.0)
- Bump CLI from v3.5.1 to v3.6.0 ([#1344](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1344))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#360)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.5.1...3.6.0)

## 6.13.0

### Features

- Auto-instrument SQLiteDriver for Room users ([#1285](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1285))
  - Gated on `sentry-android-sqlite` >= 8.45.0 and the existing `tracingInstrumentation` `DATABASE` feature (enabled by default)
  - For users of the `androidx.sqlite.driver.SupportSQLiteDriver` bridge, auto-instrumentation wraps only the `SupportSQLiteOpenHelper` consumed by the bridge and not the bridge itself (avoids duplicate spans)

### Security

- Pin the plugin's build dependencies with Gradle dependency locking and SHA-256 dependency verification ([#1256](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1256))

### Dependencies

- Bump Android SDK from v8.44.1 to v8.45.0 ([#1285](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1285))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8450)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.44.1...8.45.0)
- Bump Android SDK from v8.44.0 to v8.44.1 ([#1305](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1305))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8441)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.44.0...8.44.1)
- Bump Vanniktech Maven Publish plugin from v0.27.0 to v0.35.0 ([#1335](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1335))

## 6.12.0

### Dependencies

- Bump CLI from v3.5.0 to v3.5.1 ([#1300](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1300))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#351)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.5.0...3.5.1)
- Bump Android SDK from v8.43.2 to v8.44.0 ([#1302](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1302))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8440)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.43.2...8.44.0)

## 6.11.0

### Fixes

- Resolve the sentry-cli path as a task input instead of memoizing it in a static field, fixing stale-path build failures when switching branches with the configuration cache enabled ([#1264](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1264))
  - This fixed the issue where sentry-cli could not be found (`A problem occurred starting process 'command  ../sentry-cliXXX.exe'`)
- Defer the telemetry default-org lookup to execution time so the configuration cache no longer re-runs `sentry-cli` on every build ([#1263](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1263))
- The published Gradle plugin and `sentry-snapshots-runtime` POMs no longer declare a transitive `kotlin-stdlib` dependency ([#1276](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1276))
- Normalize Linux ARM64 architecture name for bundled sentry-cli binary lookup ([#1201](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1201))

### Dependencies

- Bump Android SDK from v8.43.1 to v8.43.2 ([#1291](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1291))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8432)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.43.1...8.43.2)

## 6.10.0

### Features

- Add support for the Kotlin 2.4 compiler in the Compose tracing compiler plugin ([#1253](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1253))

### Fixes

- Compose tracing no longer adds the Sentry modifier multiple times for chained modifiers (e.g. `Modifier.fillMaxSize().padding()`) on Kotlin 2.2 and newer ([#1253](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1253))

### Dependencies

- Bump Android SDK from v8.43.0 to v8.43.1 ([#1261](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1261))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8431)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.43.0...8.43.1)
- Bump CLI from v3.4.3 to v3.5.0 ([#1251](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1251))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#350)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.4.3...3.5.0)

### API Changes

- The `debug` extension property is now typed as `Property<Boolean>` instead of `Property<Boolean?>` ([#1253](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1253))

## 6.9.0

### Fixes

- Defer instrumentation log directory creation to execution time and use variant-specific paths to prevent log file corruption during parallel variant transforms ([#1236](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1236))

### Dependencies

- Bump CLI from v3.4.2 to v3.4.3 ([#1215](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1215))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#343)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.4.2...3.4.3)
- Bump Android SDK from v8.42.0 to v8.43.0 ([#1241](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1241))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8430)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.42.0...8.43.0)

## 6.8.1

### Fixes

- Fail fast with a clear error when Snapshots feature is used with AGP 7.x ([#1212](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1212))

## 6.8.0

### Dependencies

- Bump Android SDK from v8.41.0 to v8.42.0 ([#1207](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1207))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8420)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.41.0...8.42.0)

## 6.7.1

### Fixes

- Fix snapshot upload error by using string values for all sidecar tags ([#1199](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1199))

## 6.7.0

### Features

- Add global `diffThreshold` option for snapshots ([#1186](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1186))

### Fixes

- Change auto-install trigger for log4j2 from -api to -core dependency ([#1155](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1155))

### Dependencies

- Bump Android SDK from v8.40.0 to v8.41.0 ([#1182](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1182))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8410)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.40.0...8.41.0)
- Bump CLI from v3.4.1 to v3.4.2 ([#1185](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1185))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#342)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.4.1...3.4.2)

## 6.6.0

### Dependencies

- Bump ComposablePreviewScanner from v0.8.1 to v0.9.0 ([#1174](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1174), [#1176](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1176))
  - [changelog](https://github.com/sergio-sastre/ComposablePreviewScanner/blob/master/CHANGELOG.md#090)
  - [diff](https://github.com/sergio-sastre/ComposablePreviewScanner/compare/0.8.1...0.9.0)
- Bump CLI from v3.4.0 to v3.4.1 ([#1175](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1175))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#341)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.4.0...3.4.1)

## 6.5.0

### Dependencies

- Bump CLI from v3.3.5 to v3.4.0 ([#1156](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1156))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#340)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.3.5...3.4.0)
- Bump Android SDK from v8.38.0 to v8.40.0 ([#1153](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1153), [#1161](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1161))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8400)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.38.0...8.40.0)

## 6.4.0

### Dependencies

- Bump Android SDK from v8.37.1 to v8.38.0 ([#1140](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1140))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8380)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.37.1...8.38.0)

## 6.4.0-alpha.6

### Internal Changes 🔧

#### Deps

- Update CLI to v3.3.5 by @github-actions in [#1132](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1132)
- Update CLI to v3.3.4 by @github-actions in [#1122](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1122)

## 6.4.0-alpha.5

### Internal Changes 🔧

#### Deps

- Update CLI to v3.3.5 by @github-actions in [#1132](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1132)
- Update CLI to v3.3.4 by @github-actions in [#1122](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1122)

## 6.4.0-alpha.4

### Internal Changes 🔧

#### Deps

- Update CLI to v3.3.5 by @github-actions in [#1132](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1132)
- Update CLI to v3.3.4 by @github-actions in [#1122](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1122)

## 6.4.0-alpha.3

### Dependencies

- Bump CLI from v3.3.3 to v3.3.5 ([#1122](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1122), [#1132](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1132))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#335)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.3.3...3.3.5)

## 6.3.0

### Dependencies

- Bump Android SDK from v8.36.0 to v8.37.1 ([#1120](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1120), [#1126](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1126))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8371)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.36.0...8.37.1)

## 6.3.0-alpha.2

### Internal Changes 🔧

- Pin GitHub Actions to full-length commit SHAs by @joshuarli in [#1116](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1116)

## 6.2.0

### Features

- (Experimental) Wire VCS info extension to snapshot uploads for git metadata support ([#1102](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1102))

### Dependencies

- Bump CLI from v3.3.2 to v3.3.3 ([#1101](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1101))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#333)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.3.2...3.3.3)
- Bump Android SDK from v8.34.1 to v8.36.0 ([#1104](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1104), [#1111](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1111))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8360)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.34.1...8.36.0)

## 6.2.0-alpha.2

### Dependencies

- Bump CLI from v3.3.0 to v3.3.2 ([#1097](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1097), [#1098](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1098))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#332)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.3.0...3.3.2)

## 6.2.0-alpha.1

### Features

- (Experimental) Add snapshot upload support via `sentryUploadSnapshots` task ([#1091](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1091))

### Dependencies

- Bump CLI from v3.2.0 to v3.3.0 ([#1084](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1084), [#1090](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1090), [#1093](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1093))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#330)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.2.0...3.3.0)
- Bump Android SDK from v8.33.0 to v8.34.1 ([#1092](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1092), [#1094](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1094))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8341)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.33.0...8.34.1)

## 6.1.0

### Features

- Add install groups support for Build Distribution to control update visibility between distribution channels ([#1070](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1070))

### Dependencies

- Bump CLI from v3.1.0 to v3.2.0 ([#1068](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1068))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#320)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.1.0...3.2.0)
- Bump Android SDK from v8.31.0 to v8.33.0 ([#1069](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1069), [#1082](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1082))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8330)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.31.0...8.33.0)

## 6.0.0

### Breaking Changes

This version introduces sentry-cli 3.0.0. Sentry-cli 3.0.0 and above only officially supports Sentry SaaS and Sentry self-hosted versions 25.11.1 and higher. While many Sentry CLI features may, in practice, continue working with some older Sentry versions, continued support for Sentry versions older than 25.11.1 is not guaranteed. You can use an older version of this plugin if you need support for older Sentry self-hosted versions.

- Drop support for Android Gradle Plugin 7.3.X and below. To continue to use 7.3.X and below use Sentry Android Gradle Plugin 5.12.x. ([#911](https://github.com/getsentry/sentry-android-gradle-plugin/pull/911))
- Minimum supported Kotlin language version is now 1.8 ([#935](https://github.com/getsentry/sentry-android-gradle-plugin/pull/935))

### Features

- Add upload functionality for [Size Analysis](https://docs.sentry.io/platforms/android/size-analysis/) ([#915](https://github.com/getsentry/sentry-android-gradle-plugin/pull/915))
- Add upload functionality for [Build Distribution](https://docs.sentry.io/platforms/android/build-distribution/) ([#986](https://github.com/getsentry/sentry-android-gradle-plugin/pull/986))
- Auto-install for [Auto-Update Build Distribution](https://docs.sentry.io/platforms/android/build-distribution/auto-update/) SDK when enabled for variant ([#1001](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1001))
- Add VCS info extension for build uploads with customizable version control metadata ([#969](https://github.com/getsentry/sentry-android-gradle-plugin/pull/969))
- Include version in logs if auto install refuses to install a dependency ([#979](https://github.com/getsentry/sentry-android-gradle-plugin/pull/979))
- Auto install Spring Boot 4 (`sentry-spring-boot-4`) and Spring 7 (`sentry-spring-7`) modules ([#980](https://github.com/getsentry/sentry-android-gradle-plugin/pull/980))

### Fixes

- Enable caching for BundleSourcesTask ([#894](https://github.com/getsentry/sentry-android-gradle-plugin/pull/894))
- Add support for Kotlin 2.2.0 for Sentry Kotlin Compiler Plugin ([#944](https://github.com/getsentry/sentry-android-gradle-plugin/pull/944))
- Fix compatibility with Kotlin 2.3.0 ([#1046](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1046))
- Sentry dependencies intended for Spring Boot 3 / Spring 6 will no longer be installed for Spring Boot 4 / Spring 7 ([#980](https://github.com/getsentry/sentry-android-gradle-plugin/pull/980))
- Allow lazily configured version details for ProGuard mappings ([#974](https://github.com/getsentry/sentry-android-gradle-plugin/pull/974))
- Fix `Modifier.sentryTag()` not found warning ([#997](https://github.com/getsentry/sentry-android-gradle-plugin/pull/997))
- Fix reproducible builds by writing `sentry-debug-meta.properties` without timestamps ([#876](https://github.com/getsentry/sentry-android-gradle-plugin/pull/876))
- Skip generating `sentry-debug-meta.properties` when `includeProguardMapping` and `includeSourceContext` are disabled ([#1047](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1047))
- Fix proguard mapping tasks compatibility with Kotlin/Compose 2.3.0 ([#1054](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1054))
- Include root project check in preMerge task ([#1006](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1006))
- Set SENTRY_PIPELINE environment variable for all sentry-cli invocations ([#1036](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1036))
- Stop passing deprecated parameters to sentry-cli ([#1015](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1015))
- Rename orgAuthToken to distributionAuthToken ([#1025](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1025))
- Remove null conventions from VcsInfoExtension ([#983](https://github.com/getsentry/sentry-android-gradle-plugin/pull/983))

### Internal

- Add Google Truth for easier to debug assertions in tests ([#920](https://github.com/getsentry/sentry-android-gradle-plugin/pull/920))
- Generate AGP/Gradle compatibility matrix dynamically ([#873](https://github.com/getsentry/sentry-android-gradle-plugin/pull/873))

### Dependencies

- Set build default Gradle Version to 8.14.2 ([#891](https://github.com/getsentry/sentry-android-gradle-plugin/pull/891))
- Bump Android SDK from v8.14.0 to v8.31.0 ([#919](https://github.com/getsentry/sentry-android-gradle-plugin/pull/919), [#936](https://github.com/getsentry/sentry-android-gradle-plugin/pull/936), [#943](https://github.com/getsentry/sentry-android-gradle-plugin/pull/943), [#958](https://github.com/getsentry/sentry-android-gradle-plugin/pull/958), [#962](https://github.com/getsentry/sentry-android-gradle-plugin/pull/962), [#967](https://github.com/getsentry/sentry-android-gradle-plugin/pull/967), [#981](https://github.com/getsentry/sentry-android-gradle-plugin/pull/981), [#988](https://github.com/getsentry/sentry-android-gradle-plugin/pull/988), [#996](https://github.com/getsentry/sentry-android-gradle-plugin/pull/996), [#1009](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1009), [#1020](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1020), [#1027](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1027), [#1032](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1032), [#1034](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1034), [#1041](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1041), [#1053](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1053), [#1058](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1058))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8310)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.14.0...8.31.0)
- Bump CLI from v2.46.0 to v3.1.0 ([#948](https://github.com/getsentry/sentry-android-gradle-plugin/pull/948), [#957](https://github.com/getsentry/sentry-android-gradle-plugin/pull/957), [#964](https://github.com/getsentry/sentry-android-gradle-plugin/pull/964), [#970](https://github.com/getsentry/sentry-android-gradle-plugin/pull/970), [#987](https://github.com/getsentry/sentry-android-gradle-plugin/pull/987), [#990](https://github.com/getsentry/sentry-android-gradle-plugin/pull/990), [#993](https://github.com/getsentry/sentry-android-gradle-plugin/pull/993), [#1002](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1002), [#1014](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1014), [#1024](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1024), [#1028](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1028), [#1037](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1037), [#1038](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1038), [#1040](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1040), [#1043](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1043), [#1049](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1049), [#1052](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1052))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#310)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.46.0...3.1.0)

## 6.0.0-rc.1

### Fixes

- Fix compatibility with Kotlin 2.3.0 ([#1046](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1046))

### Dependencies

- Bump CLI from v3.0.0 to v3.0.1 ([#1043](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1043))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#301)
  - [diff](https://github.com/getsentry/sentry-cli/compare/3.0.0...3.0.1)

## 6.0.0-beta.3

### Breaking Changes

This version introduces sentry-cli 3.0.0. Sentry-cli 3.0.0 and above only officially supports Sentry SaaS and Sentry self-hosted versions 25.11.1 and higher. While many Sentry CLI features may, in practice, continue working with some older Sentry versions, continued support for Sentry versions older than 25.11.1 is not guaranteed. You can use an older version of the this plugin if you need support for older Sentry self-hosted versions.

### Various fixes & improvements

- Set SENTRY_PIPELINE environment variable for all sentry-cli invocations ([#1036](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1036))

### Dependencies

- Bump Android SDK from v8.26.0 to v8.28.0 ([#1032](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1032), [#1034](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1034))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8280)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.26.0...8.28.0)
- Bump CLI from v2.58.2 to v3.0.0 ([#1037](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1037), [#1038](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1038), [#1040](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1040))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#300)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.58.2...3.0.0)

## 6.0.0-beta.2

### Dependencies

- Bump CLI from v2.57.0 to v2.58.2 ([#1024](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1024), [#1028](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1028))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2582)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.57.0...2.58.2)
- Bump Android SDK from v8.25.0 to v8.26.0 ([#1027](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1027))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8260)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.25.0...8.26.0)

## 6.0.0-beta.1

### Dependencies

- Bump Android SDK from v8.24.0 to v8.25.0 ([#1020](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1020))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8250)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.24.0...8.25.0)

## 6.0.0-alpha.6

### Dependencies

- Bump CLI from v2.56.0 to v2.57.0 ([#1002](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1002), [#1014](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1014))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2570)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.56.0...2.57.0)
- Bump Android SDK from v8.23.0 to v8.24.0 ([#1009](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1009))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8240)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.23.0...8.24.0)

## 6.0.0-alpha.5

### Fixes

- Fix `Modifier.sentryTag()` not found warning ([#997](https://github.com/getsentry/sentry-android-gradle-plugin/pull/997))

### Dependencies

- Bump Android SDK from v8.22.0 to v8.23.0 ([#996](https://github.com/getsentry/sentry-android-gradle-plugin/pull/996))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8230)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.22.0...8.23.0)

## 6.0.0-alpha.4

### Dependencies

- Bump CLI from v2.55.0 to v2.56.0 ([#993](https://github.com/getsentry/sentry-android-gradle-plugin/pull/993))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2560)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.55.0...2.56.0)

## 6.0.0-alpha.3

### Dependencies

- Bump Android SDK from v8.21.1 to v8.22.0 ([#988](https://github.com/getsentry/sentry-android-gradle-plugin/pull/988))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8220)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.21.1...8.22.0)
- Bump CLI from v2.54.0 to v2.55.0 ([#990](https://github.com/getsentry/sentry-android-gradle-plugin/pull/990))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2550)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.54.0...2.55.0)

## 6.0.0-alpha.2

### Fixes

- Allow kotlin pre-releases in KotlinCompilerPlugin ([#972](https://github.com/getsentry/sentry-android-gradle-plugin/pull/972))

### Dependencies

- Bump CLI from v2.53.0 to v2.54.0 ([#987](https://github.com/getsentry/sentry-android-gradle-plugin/pull/987))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2540)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.53.0...2.54.0)

## 6.0.0-alpha.1

### Features

- Add upload functionality for size analysis ([#915](https://github.com/getsentry/sentry-android-gradle-plugin/pull/915))
- Add VCS info extension for build uploads with customizable version control metadata ([#969](https://github.com/getsentry/sentry-android-gradle-plugin/pull/969))
- Include version in logs if auto install refuses to install a dependency ([#979](https://github.com/getsentry/sentry-android-gradle-plugin/pull/979))
- Auto install Spring Boot 4 (`sentry-spring-boot-4`) and Spring 7 (`sentry-spring-7`) modules ([#980](https://github.com/getsentry/sentry-android-gradle-plugin/pull/980))

### Fixes

- Enable caching for BundleSourcesTask ([#894](https://github.com/getsentry/sentry-android-gradle-plugin/pull/894)
- Add support for Kotlin 2.2.0 for Sentry Kotlin Compiler Plugin ([#944](https://github.com/getsentry/sentry-android-gradle-plugin/pull/944))
- Sentry dependencies intended for Spring Boot 3 / Spring 6 will no longer be installed for Spring Boot 4 / Spring 7 ([#980](https://github.com/getsentry/sentry-android-gradle-plugin/pull/980))
- Allow lazily configured version details for ProGuard mappings ([#974](https://github.com/getsentry/sentry-android-gradle-plugin/pull/974))

### Breaking Changes

- Drop support for Android Gradle Plugin 7.3.X and below. To continue to use 7.3.X and below use Sentry Android Gradle Plugin 5.12.x. ([#911](https://github.com/getsentry/sentry-android-gradle-plugin/pull/911))
- Minimum supported Kotlin language version is now 1.8 ([#935](https://github.com/getsentry/sentry-android-gradle-plugin/pull/935))

### Internal

- Add Google Truth for easier to debug assertions in tests ([#920](https://github.com/getsentry/sentry-android-gradle-plugin/pull/920))
- Generate AGP/Gradle compatibility matrix dynamically ([#873](https://github.com/getsentry/sentry-android-gradle-plugin/pull/873))

### Dependencies

- Set build default Gradle Version to 8.14.2 ([#891](https://github.com/getsentry/sentry-android-gradle-plugin/pull/891))
- Bump Android SDK from v8.14.0 to v8.21.1 ([#936](https://github.com/getsentry/sentry-android-gradle-plugin/pull/936), [#943](https://github.com/getsentry/sentry-android-gradle-plugin/pull/943), [#958](https://github.com/getsentry/sentry-android-gradle-plugin/pull/958), [#962](https://github.com/getsentry/sentry-android-gradle-plugin/pull/962), [#967](https://github.com/getsentry/sentry-android-gradle-plugin/pull/967), [#981](https://github.com/getsentry/sentry-android-gradle-plugin/pull/981))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8211)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.14.0...8.21.1)
- Bump CLI from v2.46.0 to v2.53.0 ([#948](https://github.com/getsentry/sentry-android-gradle-plugin/pull/948), [#957](https://github.com/getsentry/sentry-android-gradle-plugin/pull/957), [#964](https://github.com/getsentry/sentry-android-gradle-plugin/pull/964), [#970](https://github.com/getsentry/sentry-android-gradle-plugin/pull/970))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2530)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.46.0...2.53.0)

## 5.12.2

### Fixes

- Fix compatibility with AGP 9.x when uploading proguard mappings ([#1021](https://github.com/getsentry/sentry-android-gradle-plugin/pull/1021))

## 5.12.1

### Fixes

- Fix `Modifier.sentryTag()` not found warning ([#997](https://github.com/getsentry/sentry-android-gradle-plugin/pull/997))

## 5.12.0

### Dependencies

- Bump Android SDK from v8.21.1 to v8.22.0 ([#989](https://github.com/getsentry/sentry-android-gradle-plugin/pull/989))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8220)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.21.1...8.22.0)

## 5.11.0

### Features

- Auto install Spring Boot 4 (`sentry-spring-boot-4`) and Spring 7 (`sentry-spring-7`) modules ([#980](https://github.com/getsentry/sentry-android-gradle-plugin/pull/980))
- Include version in dependency auto install messages ([#979](https://github.com/getsentry/sentry-android-gradle-plugin/pull/979))

### Fixes

- Sentry dependencies intended for Spring Boot 3 / Spring 6 will no longer be installed for Spring Boot 4 / Spring 7 ([#980](https://github.com/getsentry/sentry-android-gradle-plugin/pull/980))

### Dependencies

- Bump Android SDK from v8.20.0 to v8.21.1 ([#981](https://github.com/getsentry/sentry-android-gradle-plugin/pull/981))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8211)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.20.0...8.21.1)

## 5.10.0

### Dependencies

- Bump Android SDK from v8.19.0 to v8.20.0 ([#967](https://github.com/getsentry/sentry-android-gradle-plugin/pull/967))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8200)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.19.0...8.20.0)

## 5.9.0

### Dependencies

- Bump Android SDK from v8.14.0 to v8.19.0 ([#936](https://github.com/getsentry/sentry-android-gradle-plugin/pull/936), [#943](https://github.com/getsentry/sentry-android-gradle-plugin/pull/943), [#958](https://github.com/getsentry/sentry-android-gradle-plugin/pull/958))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8190)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.14.0...8.19.0)
- Bump CLI from v2.46.0 to v2.51.1 ([#948](https://github.com/getsentry/sentry-android-gradle-plugin/pull/948), [#957](https://github.com/getsentry/sentry-android-gradle-plugin/pull/957))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2511)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.46.0...2.51.1)

## 5.8.1

### Fixes

- Add support for Kotlin 2.2.0 for Sentry Kotlin Compiler Plugin ([#944](https://github.com/getsentry/sentry-android-gradle-plugin/pull/944))

## 5.8.0

### Dependencies

- Bump Android SDK from v8.12.0 to v8.14.0 ([#919](https://github.com/getsentry/sentry-android-gradle-plugin/pull/919))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8140)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.12.0...8.14.0)

## 5.7.0

### Dependencies

- Bump CLI from v2.45.0 to v2.46.0 ([#897](https://github.com/getsentry/sentry-android-gradle-plugin/pull/897))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2460)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.45.0...2.46.0)

## 5.6.0

### Dependencies

- Bump CLI from v2.43.1 to v2.45.0 ([#879](https://github.com/getsentry/sentry-android-gradle-plugin/pull/879))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2450)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.43.1...2.45.0)
- Bump Android SDK from v8.11.1 to v8.12.0 ([#880](https://github.com/getsentry/sentry-android-gradle-plugin/pull/880))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8120)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.11.1...8.12.0)

## 5.5.0

### Fixes

- Fix another API incompatibility with Kotlin 2.1.20 ([#871](https://github.com/getsentry/sentry-android-gradle-plugin/pull/871))

### Dependencies

- Bump CLI from v2.43.0 to v2.43.1 ([#872](https://github.com/getsentry/sentry-android-gradle-plugin/pull/872))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2431)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.43.0...2.43.1)
- Bump Android SDK from v8.9.0 to v8.11.1 ([#870](https://github.com/getsentry/sentry-android-gradle-plugin/pull/870), [#875](https://github.com/getsentry/sentry-android-gradle-plugin/pull/875))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#8111)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.9.0...8.11.1)

## 5.4.0

### Fixes

- Kotlin Compiler Plugin: Fix API incompatibility with Kotlin 2.1.20 ([#857](https://github.com/getsentry/sentry-android-gradle-plugin/pull/857))
- Make `SentryGenerateIntegrationListTask` configuration-cache compatible ([#866](https://github.com/getsentry/sentry-android-gradle-plugin/pull/866))

### Internal

- Migrate Dependencies to Gradle version catalog ([#712](https://github.com/getsentry/sentry-android-gradle-plugin/pull/712))
- Integrate spotless + ktfmt instead of ktlint ([#849](https://github.com/getsentry/sentry-android-gradle-plugin/pull/849))

### Dependencies

- Bump CLI from v2.42.2 to v2.43.0 ([#851](https://github.com/getsentry/sentry-android-gradle-plugin/pull/851), [#854](https://github.com/getsentry/sentry-android-gradle-plugin/pull/854), [#860](https://github.com/getsentry/sentry-android-gradle-plugin/pull/860))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2430)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.42.2...2.43.0)
- Bump Android SDK from v8.3.0 to v8.9.0 ([#852](https://github.com/getsentry/sentry-android-gradle-plugin/pull/852), [#853](https://github.com/getsentry/sentry-android-gradle-plugin/pull/853), [#865](https://github.com/getsentry/sentry-android-gradle-plugin/pull/865), [#867](https://github.com/getsentry/sentry-android-gradle-plugin/pull/867))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#890)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.3.0...8.9.0)

## 5.3.0

### Features

- Allow `sentry-opentelemetry-agentless` and `sentry-opentelemetry-agentless-spring` to determine the SDK version to install ([#841](https://github.com/getsentry/sentry-android-gradle-plugin/pull/841))

### Fixes

- Ensure `InjectSentryDebugMetaPropertiesTask` deletes the output folder before writing into it ([#838](https://github.com/getsentry/sentry-android-gradle-plugin/pull/838))
- Avoid excessive sentry-cli search logs at `info` level ([#842](https://github.com/getsentry/sentry-android-gradle-plugin/pull/842))

### Internal

- Switch to a newer `setup-gradle` github action ([#654](https://github.com/getsentry/sentry-android-gradle-plugin/pull/654))

### Dependencies

- Bump CLI from v2.41.1 to v2.42.2 ([#837](https://github.com/getsentry/sentry-android-gradle-plugin/pull/837), [#840](https://github.com/getsentry/sentry-android-gradle-plugin/pull/840))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2422)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.41.1...2.42.2)
- Bump Android SDK from v8.2.0 to v8.3.0 ([#844](https://github.com/getsentry/sentry-android-gradle-plugin/pull/844))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#830)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.2.0...8.3.0)

## 5.2.0

### Dependencies

- Bump Android SDK from v8.1.0 to v8.2.0 ([#835](https://github.com/getsentry/sentry-android-gradle-plugin/pull/835))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#820)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.1.0...8.2.0)

## 5.1.0

### Dependencies

- Bump Android SDK from v8.0.0 to v8.1.0 ([#832](https://github.com/getsentry/sentry-android-gradle-plugin/pull/832))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#810)
  - [diff](https://github.com/getsentry/sentry-java/compare/8.0.0...8.1.0)

## 5.0.0

### Intro

Version 5.0 of the `sentry-android-gradle-plugin` uses the latest major version of the Java/Android SDK (`8.0.0`).
We plan to do another major release within the next few months, which will contain more functional changes.
You can see what exactly we're planning and track progress in [#825](https://github.com/getsentry/sentry-android-gradle-plugin/issues/825).

### Fixes

- Ensure DexGuard flavor/buildtype mapping files are respected as well ([#822](https://github.com/getsentry/sentry-android-gradle-plugin/pull/822))

### Dependencies

- Bump CLI from v2.39.1 to v2.41.1 ([#818](https://github.com/getsentry/sentry-android-gradle-plugin/pull/818))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2411)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.39.1...2.41.1)
- Bump Android SDK from v7.18.0 to v8.0.0 ([#817](https://github.com/getsentry/sentry-android-gradle-plugin/pull/817))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#800)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.18.0...8.0.0)

## 4.14.1

### Dependencies

- Bump CLI from v2.39.0 to v2.39.1 ([#792](https://github.com/getsentry/sentry-android-gradle-plugin/pull/792))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2391)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.39.0...2.39.1)

## 4.14.0

### Features

- Add AutoInstallStrategy for graphql-22 ([#781](https://github.com/getsentry/sentry-android-gradle-plugin/pull/781))
- New experimental option to upload proguard mappings chunked. Set the env variable to try it out: `export SENTRY_EXPERIMENTAL_PROGUARD_CHUNK_UPLOAD=1`
  - This should prevent intermittent `502: Bad Gateway` errors when uploading proguard mappings

### Dependencies

- Bump CLI from v2.38.0 to v2.39.0 ([#786](https://github.com/getsentry/sentry-android-gradle-plugin/pull/786), [#791](https://github.com/getsentry/sentry-android-gradle-plugin/pull/791))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2390)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.38.0...2.39.0)
- Bump Android SDK from v7.16.0 to v7.18.0 ([#788](https://github.com/getsentry/sentry-android-gradle-plugin/pull/788))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#7180)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.16.0...7.18.0)

## 4.13.0

### Dependencies

- Bump CLI from v2.37.0 to v2.38.0 ([#777](https://github.com/getsentry/sentry-android-gradle-plugin/pull/777))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2380)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.37.0...2.38.0)
- Bump Android SDK from v7.15.0 to v7.16.0 ([#778](https://github.com/getsentry/sentry-android-gradle-plugin/pull/778))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#7160)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.15.0...7.16.0)

## 4.12.0

### Fixes

- Invalidate instrumentation cache when changing instrumentation features ([#753](https://github.com/getsentry/sentry-android-gradle-plugin/pull/753))

### Dependencies

- Bump Android SDK from v7.13.0 to v7.15.0 ([#754](https://github.com/getsentry/sentry-android-gradle-plugin/pull/754), [#775](https://github.com/getsentry/sentry-android-gradle-plugin/pull/775))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#7150)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.13.0...7.15.0)
- Bump CLI from v2.33.1 to v2.37.0 ([#757](https://github.com/getsentry/sentry-android-gradle-plugin/pull/757), [#761](https://github.com/getsentry/sentry-android-gradle-plugin/pull/761), [#773](https://github.com/getsentry/sentry-android-gradle-plugin/pull/773))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2370)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.33.1...2.37.0)

## 4.11.0

### Fixes

- Fix plugin for spring-dependency-management 1.1.6 ([#741](https://github.com/getsentry/sentry-android-gradle-plugin/pull/741))
- Make `SentryUploadNativeSymbolsTask` configuration-cache compatible ([#747](https://github.com/getsentry/sentry-android-gradle-plugin/pull/747))
- Fix `permission denied` error when extracting sentry-cli concurrently ([#748](https://github.com/getsentry/sentry-android-gradle-plugin/pull/748))
- Make `SentryGenerateProguardUuidTask` produce deterministic output based on the mapping file contents ([#750](https://github.com/getsentry/sentry-android-gradle-plugin/pull/748))
  - This disables caching for the `SentryGenerateProguardUuidTask` task in favour of deterministic UUID generation. The task will always run but will always produce the same UUID for the same mapping file.

### Dependencies

- Bump CLI from v2.32.2 to v2.33.1 ([#738](https://github.com/getsentry/sentry-android-gradle-plugin/pull/738), [#751](https://github.com/getsentry/sentry-android-gradle-plugin/pull/751))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2331)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.32.2...2.33.1)
- Bump Android SDK from v7.12.0 to v7.13.0 ([#746](https://github.com/getsentry/sentry-android-gradle-plugin/pull/746))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#7130)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.12.0...7.13.0)

## 4.10.0

### Features

- Session Replay Public Beta ([#3339](https://github.com/getsentry/sentry-java/pull/3339))

  The Gradle plugin pulls in the `io.sentry:sentry-android:7.12.0` dependency and enables Session Replay through it. To enable Replay use the `sessionReplay.sessionSampleRate` or `sessionReplay.errorSampleRate` experimental options.

  ```kotlin
  import io.sentry.SentryReplayOptions
  import io.sentry.android.core.SentryAndroid

  SentryAndroid.init(context) { options ->
   
    // Currently under experimental options:
    options.experimental.sessionReplay.sessionSampleRate = 1.0 // We suggest 0.1 in production (10% sessions sampled)
    options.experimental.sessionReplay.errorSampleRate = 1.0
  
    // To change default redaction behavior (defaults to true)
    options.experimental.sessionReplay.redactAllImages = true
    options.experimental.sessionReplay.redactAllText = true
  
    // To change quality of the recording (defaults to MEDIUM)
    options.experimental.sessionReplay.quality = SentryReplayOptions.SentryReplayQuality.MEDIUM // (LOW|MEDIUM|HIGH)
  }
  ```

  To learn more visit [Sentry's Mobile Session Replay](https://docs.sentry.io/product/explore/session-replay/mobile/) documentation page.

### Fixes

- Only apply Jetpack Compose instrumentation if `Modifier` class is available ([#727](https://github.com/getsentry/sentry-android-gradle-plugin/pull/727))

### Dependencies

- Bump CLI from v2.32.1 to v2.32.2 ([#732](https://github.com/getsentry/sentry-android-gradle-plugin/pull/732))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2322)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.32.1...2.32.2)
- Bump Android SDK from v7.11.0 to v7.12.0 ([#731](https://github.com/getsentry/sentry-android-gradle-plugin/pull/731))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#7120)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.11.0...7.12.0)

## 4.9.0

### Fixes

- Auto install and instrument sentry-okhttp instead of sentry-android-okhttp on v7+ ([#724](https://github.com/getsentry/sentry-android-gradle-plugin/pull/724))
- Fix source bundles with configuration cache on AGP 8+ ([#725](https://github.com/getsentry/sentry-android-gradle-plugin/pull/725)) 

### Dependencies

- Bump Android SDK from v7.10.0 to v7.11.0 ([#726](https://github.com/getsentry/sentry-android-gradle-plugin/pull/726))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#7110)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.10.0...7.11.0)

## 4.8.0

### Fixes

- Add missing copyFlutterAssets task dependency for Flutter ([#723](https://github.com/getsentry/sentry-android-gradle-plugin/pull/723))

### Dependencies

- Bump Android SDK from v7.9.0 to v7.10.0 ([#721](https://github.com/getsentry/sentry-android-gradle-plugin/pull/721))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#7100)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.9.0...7.10.0)
- Bump CLI from v2.31.2 to v2.32.1 ([#717](https://github.com/getsentry/sentry-android-gradle-plugin/pull/717))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2321)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.31.2...2.32.1)

## 4.7.1

### Fixes

- Fix support for Kotlin K2 compiler plugin ([#720](https://github.com/getsentry/sentry-android-gradle-plugin/pull/720))

## 4.7.0

### Features

- Add support for Kotlin K2 compiler plugin ([#716](https://github.com/getsentry/sentry-android-gradle-plugin/pull/716))

## 4.6.0

### Fixes

- Do not include `BuildConfig` into source bundles ([#705](https://github.com/getsentry/sentry-android-gradle-plugin/pull/705))
- Fix misleading auth-token error message in case "sentry-cli info" fails ([#708](https://github.com/getsentry/sentry-android-gradle-plugin/pull/708))

### Dependencies

- Bump CLI from v2.31.1 to v2.31.2 ([#702](https://github.com/getsentry/sentry-android-gradle-plugin/pull/702))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2312)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.31.1...2.31.2)
- Bump Android SDK from v7.8.0 to v7.9.0 ([#706](https://github.com/getsentry/sentry-android-gradle-plugin/pull/706))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#790)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.8.0...7.9.0)

## 4.5.1

### Fixes

- Fix auth-token error for ProGuard mapping upload, even when mapping upload is disabled (fixed with sentry-cli 2.31.1) 

### Dependencies

- Bump CLI from v2.31.0 to v2.31.1 ([#700](https://github.com/getsentry/sentry-android-gradle-plugin/pull/700))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2311)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.31.0...2.31.1)

## 4.5.0

### Fixes

- Remove excessive info logging ([#696](https://github.com/getsentry/sentry-android-gradle-plugin/pull/696))

### Dependencies

- Bump Android SDK from v7.6.0 to v7.8.0 ([#690](https://github.com/getsentry/sentry-android-gradle-plugin/pull/690))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#780)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.6.0...7.8.0)
- Bump CLI from v2.28.6 to v2.31.0 ([#684](https://github.com/getsentry/sentry-android-gradle-plugin/pull/684))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2310)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.28.6...2.31.0)

## 4.4.1

### Fixes

- Fix circular depencency issue between mergeAssets and minify tasks ([#682](https://github.com/getsentry/sentry-android-gradle-plugin/pull/682))
- Fix sentry-cli not being extracted prior to task execution ([#691](https://github.com/getsentry/sentry-android-gradle-plugin/pull/691))

## 4.4.0

### Fixes
- Do not pollute build classpath with groovy dependencies ([#677](https://github.com/getsentry/sentry-android-gradle-plugin/pull/677))
- Ensure sentry-cli works well with configuration cache ([#675](https://github.com/getsentry/sentry-android-gradle-plugin/pull/675))
- Fix circular task dependency in combination with DexGuard plugin ([#678](https://github.com/getsentry/sentry-android-gradle-plugin/pull/678))

### Dependencies

- Bump Android SDK from v7.5.0 to v7.6.0 ([#671](https://github.com/getsentry/sentry-android-gradle-plugin/pull/671))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#760)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.5.0...7.6.0)

## 4.3.1

### Fixes

- Do not pollute build classpath with groovy dependencies ([#660](https://github.com/getsentry/sentry-android-gradle-plugin/pull/660))
- Do not execute `minifyWithR8` task when running tests with `isIncludeAndroidResources` enabled ([#662](https://github.com/getsentry/sentry-android-gradle-plugin/pull/662))
- Make tasks with reproducible inputs Cacheable ([#664](https://github.com/getsentry/sentry-android-gradle-plugin/pull/664))
  - `SentryGenerateIntegrationListTask`
  - `SentryGenerateDebugMetaPropertiesTask`
  - `GenerateBundleIdTask`
  - `SentryGenerateProguardUuidTask`

### Dependencies

- Bump CLI from v2.28.0 to v2.28.6 ([#655](https://github.com/getsentry/sentry-android-gradle-plugin/pull/655), [#657](https://github.com/getsentry/sentry-android-gradle-plugin/pull/657))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2286)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.28.0...2.28.6)
- Bump Android SDK from v7.3.0 to v7.4.0 ([#659](https://github.com/getsentry/sentry-android-gradle-plugin/pull/659))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#740)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.3.0...7.4.0)

## 4.3.0

### Fixes

- Bundle ASM version within the plugin and bump it to `9.4` ([#637](https://github.com/getsentry/sentry-android-gradle-plugin/pull/637))
  - This should fix the `java.lang.AssertionError: Class with incorrect id found` exception when using `kotlinx.serialization`
- Fall back to `findTask` if `assembleProvider` of AndroidVariant is null when hooking source bundle and native symbols upload tasks ([#639](https://github.com/getsentry/sentry-android-gradle-plugin/pull/639))
- Hook source context tasks to also run after `install{Variant}` tasks ([#643](https://github.com/getsentry/sentry-android-gradle-plugin/pull/643))
- Do not run sentry-cli commands if telemetry is disabled ([#648](https://github.com/getsentry/sentry-android-gradle-plugin/pull/648))
- Proguard and source context tasks don't run on every build ([#634](https://github.com/getsentry/sentry-android-gradle-plugin/pull/634))
  - Proguard UUID task now depends on the proguard mapping file. I.e. it will only run if the mapping file has changed
  - Source context tasks now depend on source file changes, if there are no source changes, the tasks won't run

### Dependencies

- Bump CLI from v2.25.0 to v2.28.0 ([#638](https://github.com/getsentry/sentry-android-gradle-plugin/pull/638), [#640](https://github.com/getsentry/sentry-android-gradle-plugin/pull/640), [#642](https://github.com/getsentry/sentry-android-gradle-plugin/pull/642), [#647](https://github.com/getsentry/sentry-android-gradle-plugin/pull/647), [#652](https://github.com/getsentry/sentry-android-gradle-plugin/pull/652))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2280)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.25.0...2.28.0)
  Bump Android SDK from v7.2.0 to v7.3.0 ([#646](https://github.com/getsentry/sentry-android-gradle-plugin/pull/646))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#730)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.2.0...7.3.0)

## 4.2.0

### Features

- Consider `sentry-bom` version when auto-installing integrations and the SDK ([#625](https://github.com/getsentry/sentry-android-gradle-plugin/pull/625)) 

### Fixes

- Support Room kotlin codegen ([#630](https://github.com/getsentry/sentry-android-gradle-plugin/pull/630))
- Make sentry-cli path calculation configuration-cache compatible ([#631](https://github.com/getsentry/sentry-android-gradle-plugin/pull/631))
  - This will prevent build from failing when e.g. switching branches with stale configuration cache
- Fix `FacebookInitProvider` instrumentation ([#633](https://github.com/getsentry/sentry-android-gradle-plugin/pull/633))

### Dependencies

- Bump CLI from v2.23.1 to v2.25.0 ([#622](https://github.com/getsentry/sentry-android-gradle-plugin/pull/622), [#624](https://github.com/getsentry/sentry-android-gradle-plugin/pull/624), [#629](https://github.com/getsentry/sentry-android-gradle-plugin/pull/629))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2250)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.23.1...2.25.0)
- Bump Android SDK from v7.1.0 to v7.2.0 ([#632](https://github.com/getsentry/sentry-android-gradle-plugin/pull/632))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#720)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.1.0...7.2.0)

## 4.1.1

### Fixes

- Fix VerifyError when optimized code is instrumented ([#619](https://github.com/getsentry/sentry-android-gradle-plugin/pull/619))

### Dependencies

- Bump CLI from v2.23.0 to v2.23.1 ([#615](https://github.com/getsentry/sentry-android-gradle-plugin/pull/615))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2231)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.23.0...2.23.1)

## 4.1.0

### Features

- Do not consider user-defined sentry versions when auto-installing integrations. This is necessary because we want to align integrations versions to the same one as one of `sentry-android-core`/`sentry`/`sentry-android`/`sentry-spring-boot` to prevent runtime crashes due to binary incompatibility. ([#602](https://github.com/getsentry/sentry-android-gradle-plugin/pull/602))
    - If you have directly defined one of the core versions, we will use that to install integrations, otherwise `autoInstallation.sentryVersion` or the default bundled SDK version is used.

This means if you have defined something like that:
```kotlin
// direct deps
dependencies {
  implementation("io.sentry:sentry-android-core:7.0.0")
  implementation("io.sentry:sentry-android-okhttp:6.34.0")
}

// or with the gradle plugin
sentry {
  autoInstallation.sentryVersion = '7.0.0' // or the latest version bundled within the plugin
}

dependencies {
  implementation("io.sentry:sentry-android-okhttp:6.34.0")
}
```

Then in both cases it will use `7.0.0` when installing the `sentry-android-okhttp` integration and print a warning that we have overridden the version.

- Add aarch64 sentry-cli ([#611](https://github.com/getsentry/sentry-android-gradle-plugin/pull/611))
    - This is used when the build is executed inside a docker container on an Apple silicon chip (e.g. M1)

- Instrument ContentProvider/Application onCreate calls to measure app-start performance ([#565](https://github.com/getsentry/sentry-android-gradle-plugin/pull/565))
    - This feature requires the `sentry-java` SDK version `7.1.0` and is enabled by default
    - To disable the feature, set `sentry.tracingInstrumentation.appStart.enabled` to `false`
```kotlin
sentry {
  tracingInstrumentation {
    appStart {
      enabled.set(false)
    }
  }
}
```

### Fixes

- Fix sentry-cli url parameter position ([#610](https://github.com/getsentry/sentry-android-gradle-plugin/pull/610))

### Dependencies

- Bump CLI from v2.22.3 to v2.23.0 ([#607](https://github.com/getsentry/sentry-android-gradle-plugin/pull/607))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2230)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.22.3...2.23.0)
- Bump Android SDK from v7.0.0 to v7.1.0 ([#612](https://github.com/getsentry/sentry-android-gradle-plugin/pull/612))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#710)
  - [diff](https://github.com/getsentry/sentry-java/compare/7.0.0...7.1.0)

## 4.0.0

Version 4 of the Sentry Android Gradle plugin brings a variety of features and fixes. The most notable changes are:
- Bump Sentry Android SDK to `7.0.0`. Please, refer to the [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#700) of the SDK for more details
- Rename `experimentalGuardsquareSupport` flag to `dexguardEnabled`
- Add new `excludes` option to allow excluding certain classes from instrumentation. It's available under the `sentry.tracingInstrumentation` extension

## Sentry Android SDK Compatibility

Make sure to use Sentry Gradle plugin 4.+ together with the Sentry Android SDK 7.+, otherwise it might crash at runtime due to binary incompatibility. (E.g. if you're using `-timber`, `-okhttp` or other packages)

If you can't do that for some reason, you can specify sentry version via the plugin config block:

```kotlin
sentry {
  autoInstallation {
    sentryVersion.set("7.0.0")
  }
}
```

Similarly, if you have a Sentry SDK (e.g. `sentry-android-core`) dependency on one of your Gradle modules and you're updating it to 7.+, make sure the Gradle plugin is at 4.+ or specify the SDK version as shown in the snippet above.

## Breaking Changes

- Rename `experimentalGuardsquareSupport` flag to `dexguardEnabled` ([#589](https://github.com/getsentry/sentry-android-gradle-plugin/pull/589))
- Bump Sentry Android SDK to `7.0.0`

## Other Changes

### Features

- Print a warning if the Sentry plugin is not applied on the app module ([#586](https://github.com/getsentry/sentry-android-gradle-plugin/pull/586))
- Add new `excludes` option to exclude classes from instrumentation ([#590](https://github.com/getsentry/sentry-android-gradle-plugin/pull/590))
- Send telemetry data for plugin usage ([#582](https://github.com/getsentry/sentry-android-gradle-plugin/pull/582))
  - This will collect errors and timings of the plugin and its tasks (anonymized, except the sentry org id), so we can better understand how the plugin is performing. If you wish to opt-out of this behavior, set `telemetry = false` in the `sentry` plugin configuration block.

### Chores

- Change cli command from `upload-dif` to `debug-files upload` for native symbols ([#587](https://github.com/getsentry/sentry-android-gradle-plugin/pull/587))
- Use new AGP api for native symbols upload ([#592](https://github.com/getsentry/sentry-android-gradle-plugin/pull/592))

### Dependencies

- Bump Android SDK from v6.32.0 to v7.0.0 ([#588](https://github.com/getsentry/sentry-android-gradle-plugin/pull/588), [#593](https://github.com/getsentry/sentry-android-gradle-plugin/pull/593), [#597](https://github.com/getsentry/sentry-android-gradle-plugin/pull/597))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#700)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.32.0...7.0.0)
- Bump CLI from v2.21.2 to v2.22.3 ([#598](https://github.com/getsentry/sentry-android-gradle-plugin/pull/598), [#600](https://github.com/getsentry/sentry-android-gradle-plugin/pull/600))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2223)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.21.2...2.22.3)

## 3.14.0

### Features

- Add `url` option which is passed through to `sentry-cli` ([#572](https://github.com/getsentry/sentry-android-gradle-plugin/pull/572))
  - In case you are self hosting Sentry, you can set `url` to your self hosted instance if your org auth token does not contain a URL
- Provide detailed message for failed sentry-cli API requests ([#576](https://github.com/getsentry/sentry-android-gradle-plugin/pull/576)) 

### Fixes

- Use `spring-boot` instead of `spring-boot-starter` for auto install detection ([#543](https://github.com/getsentry/sentry-android-gradle-plugin/pull/543))
- Fix tracing instrumentation not working when configuration-cache is enabled on Gradle 8+ ([#568](https://github.com/getsentry/sentry-android-gradle-plugin/pull/568))
- Fix source context not working with configuration cache enabled on Gradle 8+ ([#570](https://github.com/getsentry/sentry-android-gradle-plugin/pull/570))
- Make proguard release association backward-compatible ([#576](https://github.com/getsentry/sentry-android-gradle-plugin/pull/576))

### Dependencies

- Bump CLI from v2.21.1 to v2.21.2 ([#569](https://github.com/getsentry/sentry-android-gradle-plugin/pull/569))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2212)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.21.1...2.21.2)
- Bump Android SDK from v6.30.0 to v6.32.0 ([#573](https://github.com/getsentry/sentry-android-gradle-plugin/pull/573), [#581](https://github.com/getsentry/sentry-android-gradle-plugin/pull/581))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6320)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.30.0...6.32.0)

## 3.13.0

### Features

- Auto install `sentry-quartz` if `quartz` is installed ([#562](https://github.com/getsentry/sentry-android-gradle-plugin/pull/562))

### Internal

- Change room span op name to `db.sql.room` ([#557](https://github.com/getsentry/sentry-android-gradle-plugin/pull/557))

### Fixes

- Reduce log level from warn to info for some auto install messages ([#553](https://github.com/getsentry/sentry-android-gradle-plugin/pull/553))
  - There was some confusion especially around our Spring and Spring Boot integrations where we offer a different set of dependencies for Spring 5 (`sentry-spring`), Spring 6 (`sentry-spring-jakarta`), Spring Boot 2 (`sentry-spring-boot`) and Spring Boot 3 (`sentry-spring-boot-jakarta`) where there's always going to be one that's installed and one that's not installed.

### Dependencies

- Bump CLI from v2.20.3 to v2.21.1 ([#540](https://github.com/getsentry/sentry-android-gradle-plugin/pull/540), [#545](https://github.com/getsentry/sentry-android-gradle-plugin/pull/545), [#550](https://github.com/getsentry/sentry-android-gradle-plugin/pull/550), [#556](https://github.com/getsentry/sentry-android-gradle-plugin/pull/556), [#561](https://github.com/getsentry/sentry-android-gradle-plugin/pull/561))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2211)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.20.3...2.21.1)
- Bump Android SDK from v6.28.0 to v6.30.0 ([#555](https://github.com/getsentry/sentry-android-gradle-plugin/pull/555), [#563](https://github.com/getsentry/sentry-android-gradle-plugin/pull/563))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6300)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.28.0...6.30.0)

## 3.12.0

### Features

- Add release information args to proguard mapping upload task ([#476](https://github.com/getsentry/sentry-android-gradle-plugin/pull/476))
  - Requires Sentry version `>=23.7.2` if you're using self-hosted
- Auto install Sentry integrations for Java Backend, Desktop, etc. ([#521](https://github.com/getsentry/sentry-android-gradle-plugin/pull/521))
- Use Spring Boot autoconfigure modules (`sentry-spring-boot` and `sentry-spring-boot-jakarta`) for auto install ([#542](https://github.com/getsentry/sentry-android-gradle-plugin/pull/542))

### Fixes

- Disable source context tasks if not enabled ([#536](https://github.com/getsentry/sentry-android-gradle-plugin/pull/536))

### Dependencies

- Bump CLI from v2.19.1 to v2.20.3 ([#520](https://github.com/getsentry/sentry-android-gradle-plugin/pull/520), [#531](https://github.com/getsentry/sentry-android-gradle-plugin/pull/531), [#537](https://github.com/getsentry/sentry-android-gradle-plugin/pull/537))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2203)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.19.1...2.20.3)
- Bump Android SDK from v6.22.0 to v6.28.0 ([#527](https://github.com/getsentry/sentry-android-gradle-plugin/pull/527), [#528](https://github.com/getsentry/sentry-android-gradle-plugin/pull/528), [#532](https://github.com/getsentry/sentry-android-gradle-plugin/pull/532), [#541](https://github.com/getsentry/sentry-android-gradle-plugin/pull/541))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6280)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.22.0...6.28.0)

## 3.11.1

### Fixes

- Fixed OkHttpEventListener crash at runtime with OkHttp4 ([#514](https://github.com/getsentry/sentry-android-gradle-plugin/pull/514))

### Dependencies

- Bump CLI from v2.18.1 to v2.19.1 ([#512](https://github.com/getsentry/sentry-android-gradle-plugin/pull/512))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2191)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.18.1...2.19.1)

## 3.11.0

### Features

- Add OkHttpEventListener automatically ([#504](https://github.com/getsentry/sentry-android-gradle-plugin/pull/504))
- New Sqlite instrumentation ([#502](https://github.com/getsentry/sentry-android-gradle-plugin/pull/502))
    - This integration replaces the old database instrumentation with the `sentry-android-sqlite` integration
    - Any implementation of SupportSQLiteOpenHelper.Factory is now supported

## 3.10.0

### Dependencies

- Bump Android SDK from v6.21.0 to v6.22.0 ([#506](https://github.com/getsentry/sentry-android-gradle-plugin/pull/506))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6220)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.21.0...6.22.0)

## 3.9.0

### Fixes

- Rename `project` to `projectName` in SentryPluginExtension ([#505](https://github.com/getsentry/sentry-android-gradle-plugin/pull/505))
- No longer ignore `org` and `projectName` in `sentry` config block ([#501](https://github.com/getsentry/sentry-android-gradle-plugin/pull/501))

## 3.8.0

### Features

- Create a new Sentry Gradle plugin with ID `io.sentry.jvm.gradle` for Java Backend, Desktop etc. ([#495](https://github.com/getsentry/sentry-android-gradle-plugin/pull/495)) 
- Source Context for Java ([#495](https://github.com/getsentry/sentry-android-gradle-plugin/pull/495))
  - To enable it apply the `io.sentry.jvm.gradle` plugin and set `includeSourceContext` to `true`
  - For more information on how to enable source context, please refer to [#633](https://github.com/getsentry/sentry-java/issues/633#issuecomment-1465599120)
- Allow setting sentry properties via the `sentry` plugin extension ([#500](https://github.com/getsentry/sentry-android-gradle-plugin/pull/500))

### Dependencies

- Bump CLI from v2.17.5 to v2.18.1 ([#493](https://github.com/getsentry/sentry-android-gradle-plugin/pull/493))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2181)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.17.5...2.18.1)
- Bump Android SDK from v6.19.0 to v6.21.0 ([#499](https://github.com/getsentry/sentry-android-gradle-plugin/pull/499))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6210)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.19.0...6.21.0)

## 3.7.0

### Features

- Bundle Java Sources and upload to Sentry ([#472](https://github.com/getsentry/sentry-android-gradle-plugin/pull/472))
    - For more information on how to enable source context, please refer to [#633](https://github.com/getsentry/sentry-java/issues/633#issuecomment-1465599120)
    - Requires Sentry version `>=23.5.0` if you're using self-hosted
- New `debug` option to enable debug logging for sentry-cli ([#472](https://github.com/getsentry/sentry-android-gradle-plugin/pull/472))

### Fixes

- Add missing Kotlin Compiler Plugin Marker config ([#488](https://github.com/getsentry/sentry-android-gradle-plugin/pull/488))

### Dependencies

- Bump Android SDK from v6.18.1 to v6.19.0 ([#490](https://github.com/getsentry/sentry-android-gradle-plugin/pull/490))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6190)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.18.1...6.19.0)

## 3.6.0

### Features

- Add Kotlin Compiler plugin to enrich Composable functions ([#452](https://github.com/getsentry/sentry-android-gradle-plugin/pull/452))

### Fixes

- Do not transform the sdk name to Int in BootstrapAndroidSdk ([#478](https://github.com/getsentry/sentry-android-gradle-plugin/pull/478))

### Dependencies

- Bump CLI from v2.16.1 to v2.17.5 ([#469](https://github.com/getsentry/sentry-android-gradle-plugin/pull/469), [#475](https://github.com/getsentry/sentry-android-gradle-plugin/pull/475), [#480](https://github.com/getsentry/sentry-android-gradle-plugin/pull/480))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2175)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.16.1...2.17.5)
- Bump Android SDK from v6.17.0 to v6.18.1 ([#481](https://github.com/getsentry/sentry-android-gradle-plugin/pull/481))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6181)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.17.0...6.18.1)

## 3.5.0

### Features

- Add support for Logcat ([#455](https://github.com/getsentry/sentry-android-gradle-plugin/pull/455))
- Write enabled instrumentations to manifest ([#441](https://github.com/getsentry/sentry-android-gradle-plugin/pull/441))

### Dependencies

- Bump CLI from v2.15.2 to v2.16.1 ([#458](https://github.com/getsentry/sentry-android-gradle-plugin/pull/458))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2161)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.15.2...2.16.1)
- Bump Android SDK from v6.16.0 to v6.17.0 ([#462](https://github.com/getsentry/sentry-android-gradle-plugin/pull/462))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6170)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.16.0...6.17.0)

## 3.4.3

### Fixes

- Make plugin Gradle 8 compatible ([#428](https://github.com/getsentry/sentry-android-gradle-plugin/pull/428))
- Fix `uploadSentryNativeSymbols` task for Gradle 8 ([#447](https://github.com/getsentry/sentry-android-gradle-plugin/pull/447))

### Dependencies

- Bump Android SDK from v6.13.0 to v6.16.0 ([#442](https://github.com/getsentry/sentry-android-gradle-plugin/pull/442), [#449](https://github.com/getsentry/sentry-android-gradle-plugin/pull/449))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6160)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.13.0...6.16.0)
- Bump CLI from v2.12.0 to v2.15.2 ([#439](https://github.com/getsentry/sentry-android-gradle-plugin/pull/439), [#443](https://github.com/getsentry/sentry-android-gradle-plugin/pull/443), [#446](https://github.com/getsentry/sentry-android-gradle-plugin/pull/446), [#450](https://github.com/getsentry/sentry-android-gradle-plugin/pull/450))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2152)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.12.0...2.15.2)

## 3.4.2

### Fixes

- Fix failing room 2.5.0 instrumentation ([#435](https://github.com/getsentry/sentry-android-gradle-plugin/pull/435))

### Dependencies

- Bump CLI from v2.11.0 to v2.12.0 ([#433](https://github.com/getsentry/sentry-android-gradle-plugin/pull/433))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2120)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.11.0...2.12.0)

## 3.4.1

### Fixes

- Fix AGP 7.4.0 incompatibility when merging assets ([#431](https://github.com/getsentry/sentry-android-gradle-plugin/pull/431))

### Dependencies

- Bump Android SDK from v6.11.0 to v6.13.0 ([#427](https://github.com/getsentry/sentry-android-gradle-plugin/pull/427), [#432](https://github.com/getsentry/sentry-android-gradle-plugin/pull/432))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6130)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.11.0...6.13.0)

## 3.4.0

### Features

- Support configuration cache in dependencies report task from Gradle `7.5` onwards ([#423](https://github.com/getsentry/sentry-android-gradle-plugin/pull/423))

### Fixes

- Do not register dependencies report task if it's disabled ([#422](https://github.com/getsentry/sentry-android-gradle-plugin/pull/422))
- Ensure clean state before generating a new uuid by deleting the old `sentry-debug-meta.properties` file ([#420](https://github.com/getsentry/sentry-android-gradle-plugin/pull/420))

### Dependencies

- Bump Android SDK from v6.7.0 to v6.11.0 ([#406](https://github.com/getsentry/sentry-android-gradle-plugin/pull/406), [#408](https://github.com/getsentry/sentry-android-gradle-plugin/pull/408), [#411](https://github.com/getsentry/sentry-android-gradle-plugin/pull/411), [#414](https://github.com/getsentry/sentry-android-gradle-plugin/pull/414), [#424](https://github.com/getsentry/sentry-android-gradle-plugin/pull/424))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#6110)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.7.0...6.11.0)
- Bump CLI from v2.8.1 to v2.11.0 ([#405](https://github.com/getsentry/sentry-android-gradle-plugin/pull/405), [#413](https://github.com/getsentry/sentry-android-gradle-plugin/pull/413), [#418](https://github.com/getsentry/sentry-android-gradle-plugin/pull/418))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#2110)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.8.1...2.11.0)

## 3.3.0

### Features

- Populate events with dependencies metadata ([#396](https://github.com/getsentry/sentry-android-gradle-plugin/pull/396))
- Add auto-instrumentation for compose navigation ([#392](https://github.com/getsentry/sentry-android-gradle-plugin/pull/392))

### Dependencies

- Bump Android SDK from v6.6.0 to v6.7.0 ([#402](https://github.com/getsentry/sentry-android-gradle-plugin/pull/402))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#670)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.6.0...6.7.0)

## 3.2.1

### Fixes

- Ignore minified classes from any instrumentation ([#389](https://github.com/getsentry/sentry-android-gradle-plugin/pull/389))
- Fix short class names should not be flagged as minified ([#398](https://github.com/getsentry/sentry-android-gradle-plugin/pull/398))

### Dependencies

- Bump CLI from v2.7.0 to v2.8.1 ([#394](https://github.com/getsentry/sentry-android-gradle-plugin/pull/394), [#397](https://github.com/getsentry/sentry-android-gradle-plugin/pull/397))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#281)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.7.0...2.8.1)
- Bump Android SDK from v6.5.0 to v6.6.0 ([#393](https://github.com/getsentry/sentry-android-gradle-plugin/pull/393))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#660)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.5.0...6.6.0)

## 3.2.0

### Dependencies

- Bump CLI from v2.6.0 to v2.7.0 ([#383](https://github.com/getsentry/sentry-android-gradle-plugin/pull/383))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#270)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.6.0...2.7.0)
- Bump Android SDK from v6.4.3 to v6.5.0 ([#385](https://github.com/getsentry/sentry-android-gradle-plugin/pull/385))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#650)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.4.3...6.5.0)

## 3.1.7

### Features

- Bump AGP to v7.3.0 ([#378](https://github.com/getsentry/sentry-android-gradle-plugin/pull/378))
- Bump CLI from v2.5.2 to v2.6.0 ([#379](https://github.com/getsentry/sentry-android-gradle-plugin/pull/379))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#260)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.5.2...2.6.0)
- Bump Android SDK from v6.4.2 to v6.4.3 ([#384](https://github.com/getsentry/sentry-android-gradle-plugin/pull/384))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#643)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.4.2...6.4.3)

## 3.1.6

### Features

- Bump Android SDK from v6.4.0 to v6.4.2 ([#372](https://github.com/getsentry/sentry-android-gradle-plugin/pull/372), [#377](https://github.com/getsentry/sentry-android-gradle-plugin/pull/377))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#642)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.4.0...6.4.2)

### Fixes

- Update DirectoryProperty to use @InputDirectory ([#374](https://github.com/getsentry/sentry-android-gradle-plugin/pull/374))

## 3.1.5

### Features

- Bump CLI from v2.5.0 to v2.5.2 ([#368](https://github.com/getsentry/sentry-android-gradle-plugin/pull/368))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#252)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.5.0...2.5.2)
- Bump Android SDK from v6.3.1 to v6.4.0 ([#369](https://github.com/getsentry/sentry-android-gradle-plugin/pull/369))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#640)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.3.1...6.4.0)

## 3.1.4

### Features

- Bump AGP to 7.2.1 and Gradle to 7.5.0 ([#363](https://github.com/getsentry/sentry-android-gradle-plugin/pull/363))
- Bump Android SDK to v6.3.1 ([#365](https://github.com/getsentry/sentry-android-gradle-plugin/pull/365))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#631)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.3.0...6.3.1)
- Bump CLI to v2.5.0 ([#358](https://github.com/getsentry/sentry-android-gradle-plugin/pull/358))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#250)
  - [diff](https://github.com/getsentry/sentry-cli/compare/2.4.1...2.5.0)

### Fixes

- Detect minified classes and skip instrumentation to avoid build problems ([#362](https://github.com/getsentry/sentry-android-gradle-plugin/pull/362))

## 3.1.3

### Features

- Bump CLI to v2.4.1 ([#338](https://github.com/getsentry/sentry-android-gradle-plugin/pull/338), [#341](https://github.com/getsentry/sentry-android-gradle-plugin/pull/341), [#343](https://github.com/getsentry/sentry-android-gradle-plugin/pull/343), [#350](https://github.com/getsentry/sentry-android-gradle-plugin/pull/350))
  - [changelog](https://github.com/getsentry/sentry-cli/blob/master/CHANGELOG.md#241)
  - [diff](https://github.com/getsentry/sentry-cli/compare/1.72.0...2.4.1)
- Bump Android SDK to v6.3.0 ([#357](https://github.com/getsentry/sentry-android-gradle-plugin/pull/357))
  - [changelog](https://github.com/getsentry/sentry-java/blob/main/CHANGELOG.md#630)
  - [diff](https://github.com/getsentry/sentry-java/compare/6.1.3...6.3.0)

### Fixes

- Skip jar processing on AGP < 7.1.2 for signed multi release jars ([#334](https://github.com/getsentry/sentry-android-gradle-plugin/pull/334))
- Fix `OkHttp` version `3.x` was not instrumented ([#351](https://github.com/getsentry/sentry-android-gradle-plugin/pull/351))

## 3.1.2

### Features

- Bump sentry runtime SDK version to `6.1.3` ([#333](https://github.com/getsentry/sentry-android-gradle-plugin/pull/333))

## 3.1.1

### Features

- Bump sentry runtime SDK version to `6.1.0` ([#321](https://github.com/getsentry/sentry-android-gradle-plugin/pull/321))

### Fixes

- Fix `OkHttp` auto-instrumentation crash, when `sentry-android-okhttp` is not present on classpath ([#327](https://github.com/getsentry/sentry-android-gradle-plugin/pull/327))

## 3.1.0

### Features
* Auto-install sentry-android SDK and integration dependencies (fragment, timber, okhttp) (#282)
* `OkHttp` auto-instrumentation (#288)

### Fixes

* Ignore R8 minified libs from instrumentation (#316)
* obfuscated libs instrumentation (adcolony) (#307)

## 3.1.0-beta.2

### Fixes

* Ignore R8 minified libs from instrumentation (#316)

## 3.1.0-beta.1

* Fix: obfuscated libs instrumentation (adcolony) (#307)

## 3.0.1

* Fix: obfuscated libs instrumentation (gms) (#303)

## 3.1.0-alpha.1

* Feature: Auto-install sentry-android SDK and integration dependencies (fragment, timber, okhttp) (#282)
* Feature: `OkHttp` auto-instrumentation (#288)

## 3.0.0

* Bump: AGP to 7.1.2 (#287)
* Feature: Add support for GuardSquare's Proguard (#263) by @cortinico
* Feature: Add support for GuardSquare's Dexguard (#267) by @cortinico
* Bump: sentry-cli 1.72.0 which prevent daemonize mode from crashing upload process (#262) by @cortinico
* Introduce the `includeProguardMapping` option to exclude the proguard logic, and deprecate `autoUpload` in favor of `autoUploadProguardMapping` (#240) by @cortinico
* Feature: New File I/O auto-instrumentation (#249)
* Feature: Add compile-time check for sentry-android SDK presence (#243)
* Fix: Correctly add the proguard UUID output directory to the source set (#226)
* Feature: Make the ignoreXXX properties in SentryPluginExtension sets (#225)
* Add support for dry-run on upload native symbols (#209)
* Feature: Add support for M1 Macs (#204)
* Feature: Auto-instrumentation for `androidx.sqlite` and `androidx.room` (#180)

**Breaking changes**

* The min AGP version required is `7.0.0`

See the migration guide on our [documentation](https://docs.sentry.io/platforms/android/migration/#migrating-from-iosentrysentry-android-gradle-plugin-2x-to-iosentrysentry-android-gradle-plugin-300).

## 3.0.0-rc.3

* Fix MetaInfStripTransform breaking Kotlin Gradle and IDE plugin (#291)

## 3.0.0-rc.2

* Bump: AGP to 7.1.2 (#287)

## 3.0.0-rc.1

* Feature: Add support for GuardSquare's Proguard (#263)
* Feature: Add support for GuardSquare's Dexguard (#267)
* Fix: Do not resolve dependencies at configuration time (#278)

## 3.0.0-beta.4

* Fix: Strip out unsupported java classes from META-INF/ (so AGP does not fail before our code is reached) (#264)
* Bump sentry-cli 1.72.0 which prevent daemonize mode from crashing upload process (#262)
* Fix: Incompatibilities with other Gradle plugins using the same API from AGP for bytecode instrumentation (#270)

## 3.0.0-beta.3

* Introduce the `includeProguardMapping` option to exclude the proguard logic, and deprecate `autoUpload` in favor of `autoUploadProguardMapping` (#240)
* Feature: New File I/O auto-instrumentation (#249)
* Feature: Add compile-time check for sentry-android SDK presence (#243)
* Feature: New configuration option `tracingInstrumentation.features` to allow enabling/disabling certain features for auto-instrumentation (#245)

## 3.0.0-beta.2

* Fix: Correctly add the proguard UUID output directory to the source set (#226)
* Feature: Make the ignoreXXX properties in SentryPluginExtension sets (#225)
* Expose SentryPluginExtension.tracingInstrumentation (#229)
* Ref: Change Room queries description to Dao class name (#232)
* Fix: Log broken bytecode when build fails (#233)
* Ref: Change db operation names (#237)

## 3.0.0-beta.1

* Fix: Associate spans and events when it throws (#219)

## 3.0.0-alpha.2

* Fix: Do not throw exceptions in case something goes wrong with instrumentation (#217)
* Add support for dry-run on upload native symbols (#209)

## 3.0.0-alpha.1

* Feat: Add support for M1 Macs (#204)
* Feat: Auto-instrumentation for `androidx.sqlite` and `androidx.room` (#180)

**Breaking changes**

* The min AGP version required is `7.0.0`
* The min Sentry's Android SDK is `4.0.0`

See the migration guide on our [documentation](https://github.com/getsentry/sentry-docs/pull/4281).

## 2.1.5

* Bump: AGP to 7.0.2 (#193)
* Bump sentry-cli 1.69.1 which includes a fix for Dart debug symbols (#191)

## 2.1.4

* Fix: Pass buildDir as task input (#166)

## 2.1.3

* Fix: Use task logger instead of project logger (#165)

## 2.1.2

* Bump: AGP to 4.2.2 (#106)
* Fix: missing sentry-cli on embedded resources (#162)

## 2.1.1

* Enhancement: Avoid Eager Task Configuration (#156)
* Fix: Do not hardcode the build/ folder (#158)

## 2.1.1-beta.2

- No documented changes.

## 2.1.1-beta.1

- No documented changes.

## 2.1.0

* Feature: Add support for variant filtering. (#140)

## 2.0.1

* Fix: Only upload debug symbols for non debuggable App. (#139)

## 2.0.0

This release comes with a full rewrite of the Sentry Gradle Plugin.

Here is the [Migration Guide](https://docs.sentry.io/platforms/android/migration/#migrating-from-iosentrysentry-android-gradle-plugin-1x-to-iosentrysentry-android-gradle-plugin-200).

Improvements:

* Using lazily Providers
* Support for Configuration Avoidance
* Only try to upload mapping file if `minifyEnabled` is enabled
* Plugin Marker is published, so you may use the `plugins` block
* Rewritten in Kotlin
* Unit and Integration tests
* CI Matrix that runs against different AGP/Gradle/Java and OS versions

Breaking changes:

* Sentry Android Gradle Plugin requires Android Gradle Plugin >= 4.0.0
* The `autoProguardConfig` flag has been removed

Changes:

* Bump: sentry-cli to 1.65.0 (#133)
* Bump: Gradle 7.0.2 (#135)

Thank you:

* @cortinico for coding most of it.
* @ansman for driving the first PoC of the full rewrite.
* @cerisier for EA and small fixes.

## 2.0.0-beta.3

* Enhancement: Clean up deprecated/removed Dex and Transform tasks (#130)

## 2.0.0-beta.2

* Enhancement: Use pluginManager instead of project.afterEvaluate (#119)
* Enhancement: Use assembleTaskProvider lazily (#121)
* Enhancement: Use packageProvider lazily (#125)
* Enhancement: Use mappingFileProvider lazily (#128)

## 2.0.0-beta.1

* Feat: Support Configuration Avoidance (#112)
* Fix: Silence the warning for missing mapping file on variants that don't enable minification (#111)
* Bump: sentry-cli to 1.64.1

## 2.0.0-alpha.3

* Fix: Only wire upload mapping task if minifyEnabled (#86) @cerisier

## 2.0.0-alpha.2

* Fix: Publish Plugin Marker on maven central @marandaneto

## 2.0.0-alpha.1

* Feat: Gradle plugin v2 (#50) @cortinico
* Enhancement: Allow module level sentry properties file (#33) @MatthewTPage

## 1.x

* See GH releases https://github.com/getsentry/sentry-android-gradle-plugin/releases
