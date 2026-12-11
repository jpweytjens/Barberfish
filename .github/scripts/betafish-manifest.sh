#!/usr/bin/env bash
# Prints the manifest of Betafish's latest release. A 404 means Betafish has nothing published
# yet, which reads as versionCode 0; any other failure stops the release, because a guard that
# cannot see Betafish must not wave a release through.
set -euo pipefail

url=https://github.com/jpweytjens/Betafish/releases/latest/download/manifest.json
body=$(mktemp)
status=$(curl -sSL -o "$body" -w '%{http_code}' "$url")

case "$status" in
  200) ;;
  404) echo '{"latestVersion": null, "latestVersionCode": 0}'; exit 0 ;;
  *) echo "::error::Fetching Betafish's manifest returned HTTP $status." >&2; exit 1 ;;
esac

if ! jq -e '.latestVersionCode | type == "number"' "$body" > /dev/null; then
  echo "::error::Betafish's manifest has no numeric latestVersionCode." >&2
  exit 1
fi
cat "$body"
