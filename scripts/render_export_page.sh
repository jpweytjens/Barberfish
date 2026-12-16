#!/usr/bin/env bash
# Render the debug log's export page, the one a phone opens from the code on the Karoo, from a
# made-up log, and screenshot it at phone width for site/pages/debug-log.md.
#
# Usage:
#   scripts/render_export_page.sh                          # stage to screencaps/
#   OUTDIR=docs/screenshots scripts/render_export_page.sh  # write the committed image
set -euo pipefail
cd "$(dirname "$0")/.."
outdir=${OUTDIR:-screencaps}
stage=$(mktemp -d)
chrome="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

EXPORT_PAGE_OUT="$stage/export_page.html" ./gradlew -q :app:testDebugUnitTest \
    --tests com.jpweytjens.barberfish.ExportPageRenderTest --rerun
# 500 px wide, at 2x: headless Chrome lays out no narrower than that. Tall enough for the whole
# page; the background below it is trimmed.
"$chrome" --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=2 \
    --window-size=500,1400 --screenshot="$stage/page.png" "file://$stage/export_page.html" \
    >/dev/null 2>&1
mkdir -p "$outdir"
# Bottom edge only: a trim on every side also eats the yellow header above the logo.
magick "$stage/page.png" -define trim:edges=south -trim +repage \
    -gravity south -background '#f4f4f4' -splice 0x24 -quality 90 "$outdir/debug_export_page.jpg"
echo "  -> $outdir/debug_export_page.jpg"
rm -rf "$stage"
