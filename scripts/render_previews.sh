#!/usr/bin/env bash
# Render every field's picker preview to PNGs and build a contact sheet.
#
# Uses the manual instrument flow — never `connectedDebugAndroidTest`, which
# uninstalls the app, wipes DataStore, and leaves the appstore broker with a
# dead binding.
set -euo pipefail
FONT=/System/Library/Fonts/Supplemental/Arial.ttf
cd "$(dirname "$0")/.."
source scripts/_karoo.sh
keep_awake   # a USB drop on doze would cut the instrumentation run

devicedir=/sdcard/Android/data/com.jpweytjens.barberfish/files/previews
outdir=screencaps/previews

./gradlew assembleDebug assembleDebugAndroidTest
A install -r app/build/outputs/apk/debug/app-debug.apk
A install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

A shell rm -rf "$devicedir"
A shell am instrument -w \
    -e class com.jpweytjens.barberfish.AllFieldPreviewsRenderTest,com.jpweytjens.barberfish.FieldPreviewRenderSmokeTest,com.jpweytjens.barberfish.FieldStatesRenderTest,com.jpweytjens.barberfish.HudShotsRenderTest \
    com.jpweytjens.barberfish.test/androidx.test.runner.AndroidJUnitRunner

rm -rf "$outdir"
A pull "$devicedir" "$outdir"

# Every render comes in both Karoo themes, suffixed _day / _night, flattened onto that theme's
# field background (white / black); the montages use the same ground.
for mode in day night; do
    if [[ $mode == day ]]; then bg=white; fg=black; else bg=black; fg=white; fi

    # Grid of single-cell fields; the full-width HUD strips go in their own single-column montage
    # appended below so they don't break the 4-column grid.
    grid_pngs=()
    for f in "$outdir"/*_$mode.png; do
        [[ $f == *three-column* ]] || grid_pngs+=("$f")
    done
    hud_pngs=("$outdir/three-column_$mode.png" "$outdir/three-column-4col_$mode.png")

    # Contact sheet, labelled with typeIds (developer view).
    montage -label '%t' -font "$FONT" -background $bg -fill $fg -geometry +8+8 -tile 4x \
        "${grid_pngs[@]}" "$outdir/.sheet_grid.png"
    montage -label '%t' -font "$FONT" -background $bg -fill $fg -geometry +8+8 -tile 1x \
        "${hud_pngs[@]}" "$outdir/.sheet_hud.png"
    magick "$outdir/.sheet_grid.png" "$outdir/.sheet_hud.png" \
        -background $bg -gravity center -append \
        "screencaps/preview_contact_sheet_$mode.png"
    echo "contact sheet: screencaps/preview_contact_sheet_$mode.png"

    # Unlabeled variant for site/pages/data-fields.md: the field headers already name each tile, so
    # the typeId filename labels are developer noise there. -font is needed even without labels:
    # montage errors out when no default font is configured, and set -e would abort the script.
    montage -font "$FONT" -background $bg -geometry +8+8 -tile 4x \
        "${grid_pngs[@]}" "$outdir/.docs_grid.png"
    montage -font "$FONT" -background $bg -geometry +8+8 -tile 1x \
        "${hud_pngs[@]}" "$outdir/.docs_hud.png"
    magick "$outdir/.docs_grid.png" "$outdir/.docs_hud.png" \
        -background $bg -gravity center -append -depth 8 \
        "docs/screenshots/all_fields_$mode.png"
    rm "$outdir"/.sheet_grid.png "$outdir"/.sheet_hud.png "$outdir"/.docs_grid.png "$outdir"/.docs_hud.png
    echo "docs overview: docs/screenshots/all_fields_$mode.png"
done

# Per-state doc renders (Grade statuses, Profile and Overview states, duration formats, zone
# colour modes), already suffixed with their mode.
for f in "$outdir"/states/*.png; do
    name=$(basename "${f%.png}")
    magick "$f" "docs/screenshots/$name.jpg"
    echo "docs state: docs/screenshots/$name.jpg"
done
