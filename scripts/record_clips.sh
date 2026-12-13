#!/usr/bin/env bash
# Record the docs clips on a connected Karoo and encode them for the web.
#
# hud_config: the HUD card's live preview answering four taps, 3 -> 4 columns, profile
# Off, On, back to 3. The taps undo each other, so the HUD ends as it started; the script
# expects it to start on 3 columns with the profile On.
#
# Usage:
#   scripts/record_clips.sh                          # stage to screencaps/clips/
#   OUTDIR=docs/screenshots scripts/record_clips.sh  # write the committed set
set -euo pipefail
cd "$(dirname "$0")/.."
STAGE=$(mktemp -d)
source scripts/_karoo.sh
require_device
keep_awake
screen_size
outdir=${OUTDIR:-screencaps/clips}
mkdir -p "$outdir"

# encode <raw mp4> <name>: H.264 for every browser, no audio, metadata up front so it starts
# before it has fully loaded, and the first frame as the poster.
encode() {
    ffmpeg -v error -y -i "$1" -an -c:v libx264 -pix_fmt yuv420p -crf 28 -r 30 \
        -movflags +faststart "$outdir/$2.mp4"
    ffmpeg -v error -y -i "$1" -frames:v 1 -q:v 3 "$outdir/$2_poster.jpg"
    echo "  -> $outdir/$2.mp4"
}

# --- hud_config ------------------------------------------------------------------
config_open
tap chevron HUD
settle 2
scroll_to text "ELEVATION PROFILE"
# The column switch, the profile switch and the preview on one screen: a slow drag moves the
# content by its own length, so it puts the column heading at y 139 from wherever it is.
dump
y=$(ui box text "NUMBER OF COLUMNS" | awk '{print $2}')
A shell input swipe $((W / 2)) $((H / 2)) $((W / 2)) $((H / 2 - y + 139)) 1500
settle 2
dump
echo "  column heading at y $(ui box text "NUMBER OF COLUMNS" | awk '{print $2}') (aim 139)"
four=$(ui tap text "4"); three=$(ui tap text "3")
off=$(ui tap text "Off"); on=$(ui tap text "On")

A shell rm -f /sdcard/clip.mp4
A shell screenrecord --time-limit 12 /sdcard/clip.mp4 &
rec=$!
settle 3; tap_xy $four
settle 2.2; tap_xy $off
settle 2.2; tap_xy $on
settle 2.2; tap_xy $three
wait $rec
settle 1
A pull /sdcard/clip.mp4 "$STAGE/hud_config.mp4" >/dev/null
encode "$STAGE/hud_config.mp4" hud_config

rm -rf "$STAGE"
