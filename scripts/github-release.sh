#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
#
# Builds the signed APK and puts it on a GitHub release, for installing until the app is on Google Play.
# Without --publish it only builds and checks; nothing leaves this computer.
#
#   AURYNK_SIGNING=/path/to/key.properties scripts/github-release.sh [--publish]
set -euo pipefail

REPO=IshuSinghSE/aurynk-mobile
# The website links to releases/latest/download/<this>, so the name never changes
APK=aurynk-companion.apk

cd "$(dirname "$0")/.."
fail() { echo "error: $*" >&2; exit 1; }

publish=false
case "${1:-}" in
    --publish) publish=true ;;
    "") ;;
    *) fail "unknown option $1" ;;
esac
[ -f "${AURYNK_SIGNING:-}" ] || fail "set AURYNK_SIGNING to the signing key.properties"

version=$(sed -nE 's/^[[:space:]]*versionName = "([^"]+)".*/\1/p' build.gradle.kts)
code=$(sed -nE 's/^[[:space:]]*versionCode = ([0-9]+).*/\1/p' build.gradle.kts)
[ -n "$version" ] && [ -n "$code" ] || fail "couldn't read the version from build.gradle.kts"
# The app's version number, so each release needs a new versionName
tag="v$version"
commit=$(git rev-parse HEAD)

# The release's tag must be the source of the APK, as the GPL asks
source_problem=""
if [ -n "$(git status --porcelain)" ]; then
    source_problem="there are uncommitted changes"
else
    git fetch -q origin
    [ -n "$(git branch -r --contains "$commit" --list 'origin/*')" ] || source_problem="this commit is not pushed to origin"
fi
if $publish; then
    [ -z "$source_problem" ] || fail "$source_problem"
    # The fork also carries KDE's tags, and GitHub would silently release from an existing one
    if [ -n "$(git ls-remote --tags origin "refs/tags/$tag")" ]; then
        fail "tag $tag exists; raise versionName"
    fi
fi

./gradlew assembleRelease -q "-Paurynk.signing=$AURYNK_SIGNING"

sdk=${ANDROID_HOME:-$HOME/Library/Android/sdk}
apksigner=$(ls "$sdk"/build-tools/*/apksigner | sort -V | tail -1)
out=build/github-release
rm -rf "$out" && mkdir -p "$out"
cp build/outputs/apk/release/kdeconnect-android-release.apk "$out/$APK"
certificate=$("$apksigner" verify --print-certs "$out/$APK") || fail "the APK is not signed"
case "$certificate" in *"CN=Android Debug"*) fail "the APK is signed with the debug key" ;; esac
(cd "$out" && shasum -a 256 "$APK" > checksums.txt)

echo "$tag from $commit"
echo "$certificate" | grep -E "certificate (DN|SHA-256)"
cat "$out/checksums.txt"

if ! $publish; then
    echo "Not published.${source_problem:+ Publishing would stop: $source_problem.} Files are in $out/"
    exit 0
fi
# A normal release, not a pre-release, or the "latest" link skips it
gh release create "$tag" "$out/$APK" "$out/checksums.txt" -R "$REPO" --target "$commit" --latest \
    --title "Aurynk for Android $version ($code)" \
    --notes "Install \`$APK\` on your phone. Check it against \`checksums.txt\`. Source code: this release's tag."
