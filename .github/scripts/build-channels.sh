#!/usr/bin/env bash
# Builds the release once per update channel, into <out>/main and <out>/betafish. Expects the
# release notes in <out>/notes.md. Run from the root of the repo,
# with ANDROID_HOME set.
set -euo pipefail

out=$1
RELEASE_NOTES=$(cat "$out/notes.md")
export RELEASE_NOTES

build() {
  local channel=$1 repository=$2
  export BASE_URL="https://github.com/$repository/releases/latest/download"
  export MANIFEST_URL="$BASE_URL/manifest.json"

  ./gradlew --no-daemon assembleRelease generateManifest

  mkdir -p "$out/$channel"
  cp app/build/outputs/apk/release/app-release.apk "$out/$channel/barberfish.apk"
  cp app/src/stable/res/drawable/ic_extension.png app/manifest.json "$out/$channel/"

  # The second build reuses the first one's output. Were the address among what it reused, a
  # rider would move to the other channel without a word.
  local aapt2 android_manifest
  aapt2=$(find "$ANDROID_HOME/build-tools" -name aapt2 | sort -V | tail -n 1)
  android_manifest=$("$aapt2" dump xmltree --file AndroidManifest.xml "$out/$channel/barberfish.apk")
  if [[ "$android_manifest" != *"\"$MANIFEST_URL\""* ]]; then
    echo "::error::The $channel APK does not poll $MANIFEST_URL."
    exit 1
  fi
}

build main jpweytjens/barberfish
build betafish jpweytjens/Betafish
