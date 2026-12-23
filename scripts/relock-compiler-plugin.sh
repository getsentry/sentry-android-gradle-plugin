#!/usr/bin/env bash
set -euo pipefail

# Regenerate the sentry-kotlin-compiler-plugin dependency verification metadata.
# Run after bumping one of its dependencies, otherwise verification rejects any new
# artifact that isn't covered by a trusted key. See CONTRIBUTING.md.
#
# No --export-keys, for the same reason as relock-plugin-build.sh.
cd "$(dirname "$0")/.."

./gradlew -p sentry-kotlin-compiler-plugin resolveAll spotlessCheck \
  --write-verification-metadata pgp,sha256
