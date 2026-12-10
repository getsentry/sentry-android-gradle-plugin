# AGENTS.md

Guidance for AI agents and new contributors working in this repo. For human-facing
setup and debugging instructions, see [CONTRIBUTING.md](CONTRIBUTING.md).

## What this is

The Sentry Android Gradle Plugin (SAGP). It uploads ProGuard/R8 mappings, debug files,
and source context, and performs bytecode instrumentation (e.g. Room, OkHttp, file I/O).

## Repository layout

This is a **Gradle composite build**, not a single project. The root
`settings.gradle.kts` orchestrates the sample apps under `examples/` and pulls in three
separate builds via `includeBuild`:

- `plugin-build/` — the actual plugin source lives here, under `plugin-build/src`. It has
  its own `settings.gradle.kts` and `gradle.properties`. Look here first for plugin code.
- `sentry-kotlin-compiler-plugin/` — Kotlin compiler plugin which performs Jetpack Compose instrumentation, substituted into samples
  without publishing.
- `sentry-snapshots-runtime/` — snapshots runtime, also substituted into samples.

`buildSrc/` holds version and dependency definitions (`Dependencies.kt`, plugin versions).

## Requirements

- JDK **17** and the Android SDK.

## Common commands

Run from the repo root (the root build delegates into the included builds):

- `make format` → `./gradlew spotlessApply` — apply formatting (ktfmt, Google style).
  Run this before committing; `spotlessCheck` runs in CI.
- `make preMerge` → `./gradlew preMerge --continue` — the full local verification that
  mirrors CI: `check` on the root, the compiler plugin, the snapshots runtime, and each
  sample app.
- `./gradlew integrationTest` — runs the plugin's integration tests (publishes the
  compiler plugin to a local test repo first).
- Plugin unit tests live in `plugin-build`: `./gradlew :plugin-build:test` (or via the
  `plugin-build` included build).
- Both published builds verify their dependencies with PGP signatures, with checksums only as
  the fallback for unsigned artifacts. Trust lives in each build's
  `gradle/verification-metadata.xml` plus an armored `verification-keyring.keys`. Verification
  runs with key servers off, so a new signed dependency needs its key added to the keyring by
  hand: regeneration records the `trusted-key` entry but not the key, and the build fails until
  someone adds it. Each file's header comment lists trust scopes deliberately narrower than the
  ones Gradle's bootstrap infers — regeneration preserves them, don't widen them back.
  Regenerate with:
  - `plugin-build`: `scripts/relock-plugin-build.sh`. It also pins resolved versions in
    `plugin-build/gradle.lockfile` with STRICT-mode locking, so adding, removing, or bumping a
    dependency fails the build until both files are regenerated.
  - `sentry-kotlin-compiler-plugin`:
    `./gradlew -p sentry-kotlin-compiler-plugin resolveAll spotlessCheck --write-verification-metadata pgp,sha256 --export-keys`
  Verification only applies when a build runs standalone (`-p <build>`), not via the root
  composite, which is why CI has dedicated `verify-plugin-build-dependencies` and
  `verify-compiler-plugin-dependencies` jobs. See [CONTRIBUTING.md](CONTRIBUTING.md).

Some tests upload mappings/source context and fail without an auth token:

```bash
export SENTRY_AUTH_TOKEN=<your_token>
```

## Testing conventions

- Prefer [Google Truth](https://truth.dev/) for assertions in new unit tests
  (`import com.google.common.truth.Truth.assertThat`). Much of the existing suite still
  uses `kotlin.test`/JUnit assertions; don't rewrite those wholesale, but reach for Truth
  when adding new tests or touching assertions in a test you're already editing.

```kotlin
import com.google.common.truth.Truth.assertThat

assertThat(actual).isEqualTo(expected)
assertThat(list).containsExactly("a", "b").inOrder()
```

## Local Sentry CLI

The plugin doesn't bundle the CLI. It resolves the Sentry CLI v4 (`sentry`) archive for the build
host as the Maven Central dependency `io.sentry:sentry-cli:<version>`, from the project's own
repositories. Gradle picks the host's variant by the OS, architecture and libc attributes in the
module's Gradle module metadata. The `unpackSentryCli` task checks it against the SHA-256 pinned in
`plugin-build/sentry-cli.properties` and unpacks it into `build/sentry/cli/`. Until the pinned
version is on Maven Central, plugin-build's `stageSentryCli` task stages it in `build/mavenTestRepo`.
The integration tests run it themselves. Before you build a sample app, run
`./gradlew -p plugin-build stageSentryCli` once. To test against a local build, set `cli.executable`
in the target project's `sentry.properties`. It must be a v4 binary, and not named `sentry-cli`: v4
refuses to run under its v3 name.

```properties
cli.executable=/path/to/your/local/sentry
```

## Debugging the plugin

Run a sample build with the debug agent attached, then connect a Remote JVM debug
configuration from the IDE:

```bash
./gradlew :examples:android-instrumentation-sample:assembleDebug -Dorg.gradle.debug=true --no-daemon
```

If breakpoints in task actions don't hit, the tasks may be up-to-date or served from the
build cache — `./gradlew clean` and add `--no-build-cache`.

## Pull request conventions

- **Changelog is enforced** by [dangerfile.js](dangerfile.js): every PR must add an entry
  to the "Unreleased" section of [CHANGELOG.md](CHANGELOG.md) that references the PR
  number (e.g. `- Fix X ([#1234](...))`). To opt out, add `#skip-changelog` to the PR
  description. The entry needs the PR number, which you can get with
  `gh pr view --json number -q '.number'` (or `gh pr view <branch> ...`).
  - When rebasing, a release cut on `main` may have renamed the old "Unreleased" heading
    to a version number, leaving your entry under a released section. Move it back into an
    `## Unreleased` section at the top of the file (add the heading if it's missing).
- `feat:` PRs get a reminder to update [sentry-docs](https://github.com/getsentry/sentry-docs).
- Commit subjects use conventional-commit style with a scope, e.g. `fix(snapshots): ...`,
  `build(deps): ...`.
