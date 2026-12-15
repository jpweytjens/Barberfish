#!/usr/bin/env bash
# Build the docs site into site/build/site: assemble the Markdown, build, stamp the assets.
# The deploy workflow runs this too. BETA_RELEASE=x.y.z previews the beta pointers.
set -euo pipefail
cd "$(dirname "$0")"
# Release lookups go to the GitHub API, whose anonymous limit is 60 an hour; locally, borrow the
# GitHub CLI's login when it is there.
GITHUB_TOKEN=${GITHUB_TOKEN:-$(gh auth token 2>/dev/null || true)}
export GITHUB_TOKEN
python3 -I prepare.py
zensical build -f zensical.build.toml
python3 -I stamp.py
