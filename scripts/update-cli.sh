#!/bin/sh
# Updater script for getsentry/github-workflows/updater. Pins the Sentry CLI version and the
# SHA-256 of every binary that the plugin downloads.
set -eu

script_dir=$(dirname "$0")
cd "$script_dir/.."
file='plugin-build/sentry-cli.properties'
# The CLI shares its repository with other products, so its tags look like cli@4.6.0.
tag_prefix='cli@'

case "${1:-}" in
get-version)
    version=$(sed -n 's/^version *= *//p' "$file")
    printf '%s%s\n' "$tag_prefix" "$version"
    ;;
get-repo)
    printf '%s\n' 'https://github.com/getsentry/toolkit'
    ;;
set-version)
    version=${2#"$tag_prefix"}
    spec=$(curl --fail --silent --show-error --location --max-time 60 \
        "https://release-registry.services.sentry.io/apps/sentry/$version")
    assets=$(sed -n 's/^\(sentry-[^ =]*\) *=.*$/\1/p' "$file")
    content="version = $version"
    for asset in $assets; do
        checksum=$(printf '%s' "$spec" | jq -er --arg asset "$asset" '.files[$asset].checksums["sha256-hex"]')
        content=$(printf '%s\n%s = %s' "$content" "$asset" "$checksum")
    done
    printf '%s\n' "$content" >"$file"
    ;;
*)
    printf 'Unknown argument %s\n' "${1:-}" >&2
    exit 1
    ;;
esac
