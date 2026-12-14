#!/usr/bin/env bash
# Reproduce the on-device README/gallery screenshots so they don't go stale on
# version bumps. Each "shot" navigates a pre-staged Karoo to a known screen and
# captures it. This is the LIVE-DEVICE set only; the fixture-rendered set
# (all_fields, grade/profile states, palettes) stays with render_previews.sh.
# The Barberfish config-screen shots (config, hud_config, design_barberfish)
# are rendered from Compose instead, by scripts/render_config_shots.sh, which
# also adds a palette_config shot. threshold_config is retired entirely.
#
# Pre-staged device assumption: the Barberfish profile, data pages, and per-field
# config are already set up as you want them shown. This script navigates and
# captures; it does not mutate your config, with one exception: the ride shots
# briefly set the HUD and palette config to drive the on-device fields (the
# Barberfish palettes unless a shot shows others), then restore the snapshot
# taken at session start.
#
# Ride shots additionally assume: the Barberfish profile is selected in
# ride-replay with its four data pages, and Climber off on it (its panel would
# cover the map on a climb); replay sensors are paired to that
# profile; the Tranquilo ride is starred in ride-replay and its recording is
# at /sdcard/FitFiles/tranquilo.fit; pages 3-4 field colorMode is pre-staged
# per shot; the debug APK (with HardwareActionReceiver / ConfigReceiver) is
# installed. K3 only (single device). hud_hr_missing also needs a ride-replay build with
# per-sensor states ("Separate sensors" on, its four devices paired to the profile).
#
# Taps and crops are anchored on element *text* via _shot_ui.py + uiautomator,
# not fixed coordinates, so a reordered or restructured settings screen still
# resolves, except the in-ride rideapp screens (ride_start/ride_load_route/
# ride_end/goto_page), which don't dump reliably and use fixed coordinates
# instead.
#
# Usage:
#   scripts/capture_shots.sh                 # all shots below
#   OUTDIR=docs/screenshots scripts/capture_shots.sh   # write straight to the committed dir
#
# Shots (increment 1, no ride needed):
#   design_karoo add_field_picker app_config
# Shots (increment 2, share one discardable ride session):
#   hud_sparkline hud_hr_missing barberfish_fields palettes karoo_vs_barberfish grade_map_width grade_map
# Surveys, for picking a shot's replay second: a map frame every 20 s to screencaps/survey/
#   survey_hairpins survey_summit survey_descent survey_rolling
#   MODES=day scripts/capture_shots.sh survey_summit   # one theme only
# Each ride shot is a day/night pair, <name>_night.jpg and <name>_day.jpg, from one ride per theme.
set -Eeuo pipefail
# Most helpers discard adb's output, so an unhandled failure would end the run without a word.
# Name the line and command instead. Quiet inside $(...), where the caller handles the failure.
trap 'rc=$? cmd=$BASH_COMMAND; if [[ $BASH_SUBSHELL -eq 0 ]]; then echo "  ! line $LINENO: $cmd (exit $rc)" >&2; fi' ERR
cd "$(dirname "$0")/.."

OUTDIR="${OUTDIR:-screencaps/shots}"
STAGE="$(mktemp -d)"
UI="$STAGE/ui.xml"
on_exit() { # a failed shot still ends the ride and restores the config, then drops the snapshot
    local rc=$?
    set +e
    if (( SESSION_UP )); then
        (( rc )) && echo "  ! run failed; ending the ride and restoring the config" >&2
        session_end || echo "  ! cleanup incomplete: check the ride and config on the device" >&2
    fi
    restore_theme   # a no-op unless a ride session saved the theme
    A shell dumpsys deviceidle enable >/dev/null 2>&1
    rm -rf "$STAGE"
}
trap on_exit EXIT
mkdir -p "$OUTDIR"

FONT=/System/Library/Fonts/Supplemental/Arial.ttf

W=480; H=800   # K3 physical size (verified via `wm size`)

source scripts/_karoo.sh

CFG_PUSH=/sdcard/Android/data/$PKG/files/bf_config.json   # app external files dir: readable
                                                          # by the app under scoped storage;
                                                          # an arbitrary /sdcard path is not
                                                          # (EACCES on Android 12 / targetSdk 34)
config_set() { # config_set <name> <local json file> — push and apply, wait for re-render
    [[ -f "$2" ]] || { echo "  ! no such fixture: $2" >&2; return 1; }
    A push "$2" "$CFG_PUSH" >/dev/null 2>&1
    bcast ConfigReceiver SET_CONFIG --es name "$1" --es file "$CFG_PUSH"
    settle 2
}
config_get() { # config_get <name> <local out file> — dump live config and pull
    bcast ConfigReceiver GET_CONFIG --es name "$1"; settle 1
    A pull /sdcard/Android/data/$PKG/files/"$1"_config.json "$2" >/dev/null 2>&1
}
set_hud() { config_set hud "$1"; }
get_hud() { config_get hud "$1"; }
own_hud() { set_hud "$STAGE/hud_saved.json"; }   # the user's HUD, snapshotted at session start
set_profile() { config_set field_sparkline "$1"; }   # the Profile field (the HUD strip rides with hud)
set_zone() { config_set zone "$1"; }   # power, HR and grade palettes
get_zone() { config_get zone "$1"; }
# The replay drives GPS, not the barometer, so a live Grade reads 0.0% all ride; pin it for
# shots that show the field, and clear it again (session_end clears it too).
# Written twice: the first pin after a live reading was seen not to reach a running Grade view,
# while a pin replacing another pin did, every time (K3, 2026-09-21). The first write is a
# throwaway value, which has to differ or the second write changes nothing.
pin_grade() { # pin_grade <fixture json> — the first write is a throwaway (see above)
    echo '{"percent": 0.3}' > "$STAGE/grade_pin_first.json"
    config_set grade_pin "$STAGE/grade_pin_first.json"
    config_set grade_pin "$1"
}
unpin_grade() { config_set grade_pin scripts/fixtures/grade_pin_off.json; }

# ---- ride-replay control (it.gangitano.karooridereplay) ----------------------
RR=it.gangitano.karooridereplay/.MainActivity
# ride-replay's adb interface (a receiver it registers at runtime; adb's shell user may send to it):
# LOAD --es file <path under /sdcard>, PLAY, PAUSE, SEEK --es seconds <s>, SPEED --es multiplier
# <x>, STATUS (replies "state=... elapsed=<s> total=<s> ..."). Seconds run on the FIT's own clock.
replay_cmd() { A shell am broadcast -a "it.gangitano.karooridereplay.$1" "${@:2}" | tail -1; }
replay_elapsed() { replay_cmd STATUS | sed -n 's/.*elapsed=\([0-9]*\).*/\1/p'; }
replay_open() { A shell am start -n "$RR" >/dev/null 2>&1; settle 2; wake; }
replay_pause() {
    replay_open; dump
    if ui has text "Pause" >/dev/null 2>&1; then tap text "Pause"; settle 1; fi
}
replay_resume() { # resume playback and go back to the ride; otherwise the next capture
    # shows the replay screen with the HUD reading "No data"
    dump; ui has text "Play" >/dev/null 2>&1 && { tap text "Play"; settle 1; }
    dump
    if ui has text "To ride" >/dev/null 2>&1; then tap text "To ride"; settle 3; fi
    ride_front
}
replay_seek() { # replay_seek <fraction 0..1> — tap the scrubber track at that fraction
    replay_open
    # The track spans x 34 to 445 (thumb centre at 0 and at the ride's end; K3, 2026-09-25).
    local x; x=$(awk -v f="$1" 'BEGIN{printf "%d", 34 + f*(445-34) + 0.5}')
    tap_xy "$x" 312; settle 1   # track y verified on-device; adjust if the thumb does not move
    # Scrubbing pauses playback and leaves the replay app in front.
    replay_resume
}

# ---- rideapp ride lifecycle (fixed coords where the ride screen won't dump) --
ride_start() { # from ride-replay's replay screen: To ride -> start the ride
    dump
    ui has text "To ride" >/dev/null 2>&1 && { tap text "To ride"; settle 3; }
    start_ride Barberfish
}
ride_front() { # "To ride" only sends the replay to the back, so the screen beneath it comes up:
    # the home screen, or the route list the route was loaded from. Starting the ride screen's
    # component brings the running ride's task forward from any of them.
    (( RIDE_UP )) || return 0
    local i
    for i in $(seq 1 10); do
        if ride_in_front; then return 0; fi
        if (( i == 2 )); then
            A shell am start -n io.hammerhead.rideapp/.views.ride.RideActivity \
                -a android.intent.action.MAIN -c android.intent.category.LAUNCHER >/dev/null 2>&1
        fi
        settle 1
    done
    echo "  ! ride screen not in front" >&2; return 1
}
cc_ride_panel() { # open the control center on its Ride panel
    # It opens on whichever panel was last shown and auto-closes after ~10 s. In-ride the
    # panels run System, Display, Ride, Devices; only Ride carries a yellow tab icon at
    # (403,53), so go to the left end and step right until that pixel is yellow.
    local i px
    press_button control_center; settle 1.2
    for i in 1 2 3; do A shell input swipe 80 300 400 300 200; settle 0.7; done
    for i in 1 2 3 4; do
        A exec-out screencap -p > "$STAGE/cc.png"
        px=$(magick "$STAGE/cc.png" -format '%[fx:int(255*p{403,53}.r)] %[fx:int(255*p{403,53}.g)] %[fx:int(255*p{403,53}.b)]' info:)
        read -r r g b <<< "$px"
        if (( r > 180 && g > 160 && b < 120 )); then return 0; fi
        A shell input swipe 400 300 80 300 300; settle 1.2
    done
    echo "  ! control center Ride panel not found" >&2; return 1
}
ride_load_route() { # ride_load_route <route name> — control center -> ADD Route -> search -> Follow
    cc_ride_panel || return 1
    tap_xy 239 184; settle 3            # ADD Route tile
    tap_xy 37 89; settle 2              # search (the full list is too long to scroll through)
    A shell input text "${1// /%s}"; settle 2   # input text ends at a space; %s types one
    tap_xy 443 747; settle 3            # keyboard search key
    # Open the first result by position: in a dump the route name matches the search box first,
    # and tapping that only reopens the keyboard. The detail screen confirms it is the right route.
    tap_xy 240 600; settle 3
    dump
    if ! { ui has text "$1" && ui has text "Follow route"; } >/dev/null 2>&1; then
        echo "  ! route not found: $1" >&2; return 1
    fi
    tap text "Follow route"; settle 5
}

# ---- data-page navigation ----------------------------------------------------
goto_page() { # goto_page <n> — swipe left to reach data page n (1-based), counted from the map
    # page, which goto_map_page recognizes; the ride can be on any page when this is called
    goto_map_page
    local i
    for (( i=1; i<$1; i++ )); do A shell input swipe 400 400 80 400 250; settle 1; done
}
settle_drawer() { settle "${1:-6}"; }   # the bottom pill auto-hides after a few idle seconds
map_extensions_toggle() { # flip the puzzle toggle (extension map effects) in the map layers menu
    tap_xy 63 452; settle 1             # layers button, left edge of the map
    tap_xy 160 548; settle 1            # puzzle icon, second row of the menu
    tap_xy 63 452; settle 1             # close the menu
}

# ---- profile editor (Karoo's data page layout screen) ------------------------
# In a ride, a seek puts the Karoo off route for good, so route-driven HUD states (the climb counter
# and profile) cannot be reached by seeking. The editor's HUD preview plays a synthetic climb
# instead, cycling hidden, counter, profile; the climb shots are taken there. The editor stops
# redrawing the preview after a while, and a config change starts it again (K3, 2026-10-02).
editor_page() { # editor_page <page name> — open that data page of the Barberfish profile's layout
    # Taps only: the profile and page lists delete an entry on a swipe. The configurator reopens
    # where it was left, so stop it first to start at the profile list (unsaved edits are dropped;
    # the shots make none).
    A shell am force-stop io.hammerhead.profileconfiguratorapp >/dev/null 2>&1
    A shell input keyevent KEYCODE_HOME; settle 2
    dump
    if ! ui has text "Profiles" >/dev/null 2>&1; then A shell input keyevent KEYCODE_BACK; settle 1.5; fi
    tap text "Profiles"; settle 2
    tap text "Barberfish"; settle 2     # exact match, so not "Barberfish sweep"
    tap text "DATA PAGES"; settle 2
    tap text "$1"; settle 3
}

# ---- capture / crop ----------------------------------------------------------
cap() { wake; A exec-out screencap -p > "$STAGE/$1.png"; }

# Each ride shot is a day/night pair, taken in two ride sessions: one per theme, set before the
# ride starts. Switching the theme under a running ride makes Android rebuild the ride screen: the
# map reloads and resets its extension toggle, and the fields restart their streams. Both sessions
# seek to the same replay points, so the two shots of a pair show the same moment of the ride.
MODE=night   # the theme of the session running now
cap_as() { # cap_as <name> — capture and write <name>_<MODE>.jpg
    cap "${1}_$MODE"
    magick "$STAGE/${1}_$MODE.png" -quality 92 "$OUTDIR/${1}_$MODE.jpg"
    echo "  -> $OUTDIR/${1}_$MODE.jpg"
}

crop_band() { # crop_band <src.png> <y1> <y2> <out> — full width minus scrollbar
    magick "$1" -crop "$((W-12))x$(( $3 - $2 ))+0+$2" +repage -quality 92 "$4"
}

box_y1() { ui box "$@" | awk '{print $2}'; }   # top edge of a matched node

frame_heading() { # scroll TEXT heading into the upper viewport; echo its y1.
    # Puts the heading high enough that its ~150px panel (help + toggle) sits
    # fully on screen and clear of the bottom Back FAB.
    local t=0 y
    while (( t < 6 )); do
        dump; y=$(box_y1 text "$1")
        if [[ -n "$y" ]] && (( y > 60 && y < H*45/100 )); then echo "$y"; return 0; fi
        scroll_step; settle; (( t++ ))
    done
    dump; box_y1 text "$1"   # best effort
}


# ============================= ride session ==================================
# The ride shots share one discardable ride: snapshot the user's HUD, start the
# replay + ride, load the route once (RIDE REMAINING / OVERVIEW / PROFILE / climbs
# all need it), capture, then end+discard and restore the HUD.
RIDE_SHOTS=(hud_sparkline hud_hr_missing barberfish_fields palettes karoo_vs_barberfish grade_map_width grade_map
    survey_hairpins survey_summit survey_descent survey_rolling)
SESSION_UP=0   # the config snapshot is taken, so session_end has something to restore
RIDE_UP=0      # our ride is running, so session_end has a ride to end
config_snapshot() { # snapshot the config the shots change, so session_end can restore it
    (( SESSION_UP )) && return 0
    get_hud "$STAGE/hud_saved.json"
    get_zone "$STAGE/zone_saved.json"
    config_get field_sparkline "$STAGE/profile_saved.json"
    config_get grade_map "$STAGE/grade_map_saved.json"
    SESSION_UP=1
    set_zone scripts/fixtures/zone/barberfish.json   # house palettes unless a shot sets others
}
# Ride sessions, each a replay from its start with the matching route loaded once the ride runs.
# Tranquilo: the whole ride. The others are short stretches cut by scripts/fixtures/trim_fit.py,
# each with a route made from the same points: a ride started partway along a route stays a free
# ride (K3, 2026-12-13), so a stretch needs a route of its own that starts where its ride does.
# Hero: 11 km of the 3 May ride from 95 s before the foot of the Molenberg. Hairpins, summit and
# descent: three stretches of the Tranquilo climb, so the map shows only that road, with no grey
# lines from skimming the whole route and no reroute. Their recordings are personal ride data,
# kept out of git: cut them locally (km ranges in shot order: 5.7-8.7, 10.2-12.8, 14.2-15.8) and
# sync each route to the Karoo under its file name.
TRANQUILO_FIT=FitFiles/20acea00-daca-4f4c-8173-8426237929d8.fit
SESSION_KIND=tranquilo
SESSION_KINDS=(tranquilo hero rolling hairpins summit descent)
stretch_fixture() { # stretch_fixture <kind> — the local recording a short session pushes
    case "$1" in
        hero) echo scripts/fixtures/molenberg.fit ;;
        *) echo "scripts/fixtures/tranquilo_$1.fit" ;;
    esac
}
stretch_route() { # stretch_route <kind> — one word: the route search finds nothing for a name with spaces
    case "$1" in
        hero) echo Molenberg ;;
        *) echo "tranquilo_$1" ;;
    esac
}
session_kind() {
    case "$1" in
        hud_sparkline | hud_hr_missing) echo hero ;;
        barberfish_fields | survey_rolling) echo rolling ;;
        grade_map | grade_map_width | survey_hairpins) echo hairpins ;;
        palettes | survey_summit) echo summit ;;
        survey_descent) echo descent ;;
        *) echo tranquilo ;;
    esac
}
session_start() {
    (( RIDE_UP )) && return 0
    if ride_running; then
        echo "  ! a ride is already running; end it on the device first" >&2; return 1
    fi
    config_snapshot
    # A fresh ride app: it keeps every ride screen a day/night switch replaces, about 9 MB each,
    # and runs out of memory after about five (K3, 2026-12-13). Safe only with no ride running.
    A shell am force-stop io.hammerhead.rideapp >/dev/null 2>&1
    A shell input keyevent KEYCODE_HOME; settle 5
    replay_cmd PAUSE >/dev/null
    if [[ $SESSION_KIND == tranquilo ]]; then
        replay_cmd LOAD --es file "$TRANQUILO_FIT" >/dev/null; settle 2
        replay_cmd PLAY >/dev/null; settle 2
        ride_start; RIDE_UP=1
        ride_load_route Tranquilo
    else
        local fixture remote
        fixture=$(stretch_fixture "$SESSION_KIND")
        [[ -f $fixture ]] || { echo "  ! $fixture missing: cut it with trim_fit.py" >&2; return 1; }
        remote="Download/$(basename "$fixture")"
        A push "$fixture" "/sdcard/$remote" >/dev/null
        replay_cmd LOAD --es file "$remote" >/dev/null; settle 2
        # A stretch's shots come early in its replay: play only once the ride follows the route.
        ride_start; RIDE_UP=1
        ride_load_route "$(stretch_route "$SESSION_KIND")"
        replay_cmd PLAY >/dev/null
    fi
    check_sensors
}
session_end() { # restore the config first: it is the part a half-finished run must not lose
    (( SESSION_UP )) || return 0
    SESSION_UP=0
    unpin_grade
    [[ -f "$STAGE/hud_saved.json" ]] && set_hud "$STAGE/hud_saved.json"
    [[ -f "$STAGE/zone_saved.json" ]] && set_zone "$STAGE/zone_saved.json"
    [[ -f "$STAGE/time_saved.json" ]] && config_set time "$STAGE/time_saved.json"
    [[ -f "$STAGE/profile_saved.json" ]] && set_profile "$STAGE/profile_saved.json"
    [[ -f "$STAGE/grade_map_saved.json" ]] && config_set grade_map "$STAGE/grade_map_saved.json"
    (( RIDE_UP )) || return 0
    RIDE_UP=0
    ride_front
    ride_end
}
check_sensors() { # stop before shooting if the replay sensors are not reaching the ride
    # Shown on the hero's HUD (Speed, HR, 3s Power), as the ride screen does not dump: the label
    # row must match the hero's, which it does not when a column is dropped (RMSE 0.035 or less
    # on a match, 0.40 or more with HR dropped), and each value must be digit-tall, not a
    # "Searching…" line (57 px against 25 px; K3, 2026-09-30).
    local i c h d ok
    # Ink: how far a pixel is from the ground, light digits on black at night, dark or coloured
    # digits on white by day (a grey threshold loses the lighter zone colours on white).
    local ink='max(max(u.r,u.g),u.b)'
    [[ $MODE == day ]] && ink='1-min(min(u.r,u.g),u.b)'
    set_hud scripts/fixtures/hud/hud_sparkline.json
    goto_map_page
    magick "scripts/fixtures/pages/map_page_$MODE.jpg" -crop 480x32+0+72 +repage "$STAGE/labels_hero.png"
    for i in $(seq 1 12); do
        cap sensors
        magick "$STAGE/sensors.png" -crop 480x32+0+72 +repage "$STAGE/labels_live.png"
        d=$(magick compare -metric RMSE "$STAGE/labels_live.png" "$STAGE/labels_hero.png" null: 2>&1 \
            | sed 's/.*(\(.*\))/\1/' || true)
        ok=0
        if awk -v d="$d" 'BEGIN{exit !(d < 0.15)}'; then
            ok=1
            for c in 0 1 2; do
                h=$(magick "$STAGE/sensors.png" -crop 160x100+$((c*160))+105 +repage \
                    -fx "$ink" -threshold 40% -trim -format "%h" info: 2>/dev/null || echo 0)
                (( h >= 45 )) || ok=0
            done
        fi
        (( ok )) && return 0
        settle 5
    done
    echo "  ! HUD shows no live HR or Power: are the replay sensors paired to the profile?" >&2
    mkdir -p screencaps; cp "$STAGE/sensors.png" screencaps/check_sensors_failed.png
    echo "    last frame: screencaps/check_sensors_failed.png" >&2
    return 1
}
needs_session() { # true if any requested target is a ride shot
    local t s
    for t in "$@"; do for s in "${RIDE_SHOTS[@]}"; do [[ "$t" == "$s" ]] && return 0; done; done
    return 1
}

# ============================= shots =========================================

shot_design_karoo() {
    echo "design_karoo: Karoo native Data Icons + Label Size (day mode, cropped pair)"
    save_theme; set_day
    A shell am force-stop io.hammerhead.settingsapp >/dev/null 2>&1 || true
    A shell am start -n "$KAROO_DFD" >/dev/null 2>&1
    settle 2; wake

    # Screen order is Data Boundaries -> Label Size -> Data Icons, and scroll_to
    # only goes down, so capture Label Size first, then Data Icons.
    # Order is Data Boundaries -> Label Size -> Data Icons; scroll_to only goes
    # down, so capture Label Size first. frame_heading puts each heading high
    # enough that its panel is fully visible and clear of the Back FAB.
    local ly iy
    ly=$(frame_heading "Label Size")
    cap dk_label
    crop_band "$STAGE/dk_label.png" $((ly-10)) $((ly+150)) "$STAGE/ls.png"

    scroll_to text "Data Icons"
    iy=$(frame_heading "Data Icons")
    cap dk_icons
    crop_band "$STAGE/dk_icons.png" $((iy-10)) $((iy+150)) "$STAGE/di.png"

    # stack Data Icons over Label Size to match the reference composition
    magick "$STAGE/di.png" "$STAGE/ls.png" -append -background white \
        -quality 92 "$OUTDIR/design_karoo.jpg"
    echo "  -> $OUTDIR/design_karoo.jpg"
    restore_theme
}

shot_app_config() {
    echo "app_config, app_palettes, app_hud_profile: the Barberfish app as the rider sees it, header and all"
    save_theme
    for MODE in day night; do
        set_theme $MODE
        config_open; settle 3; wake   # the first frames after a cold start are blank
        cap_as app_config
        tap chevron PALETTES; settle 3
        cap_as app_palettes
        tap chevron PALETTES; settle 2   # fold it again, so the HUD card opens at the top
        tap chevron HUD; settle 3
        cap_as app_hud_profile
        tap chevron HUD; settle 2        # leave the app folded, as found
    done
    restore_theme
}

shot_hud_sparkline() { # page 1: map + 3-col HUD + elevation profile strip (README/gallery hero)
    echo "hud_sparkline: map page, HUD 3-col Speed/HR/Power, sparkline on"
    session_start
    set_hud scripts/fixtures/hud/hud_sparkline.json
    if [[ -n ${MATCH_TO:-} && $MATCH_TO != "$MODE" ]]; then
        place_at $(( HERO_AT_S - 3 )) || return 1
        cap_matching hud_sparkline "$OUTDIR/hud_sparkline_$MATCH_TO.jpg"
    else
        place_hero; cap_as hud_sparkline
    fi
}
# MATCH_TO=<day|night>: retake a map shot to show the same second of road as that theme's shot
# already in OUTDIR, so the pair does not flicker when the site switches theme. The map draws the
# same in both themes, so the map area can be compared pixel for pixel; the numbers come from the
# same second of the recording once the map agrees. The ride clock may still differ by a second:
# it counts from the ride's start, and the replay starts a few variable seconds after it.
cap_matching() { # cap_matching <name> <reference jpg> — burst of frames, keep the closest map
    local i d best="" best_d=9 map=480x500+0+290
    magick "$2" -crop "$map" +repage "$STAGE/match_ref.png"
    for (( i=0; i<8; i++ )); do
        cap "burst_$i"
        magick "$STAGE/burst_$i.png" -crop "$map" +repage "$STAGE/match_now.png"
        d=$(magick compare -metric RMSE "$STAGE/match_now.png" "$STAGE/match_ref.png" null: 2>&1 \
            | sed 's/.*(\(.*\))/\1/' || true)
        echo "  ... frame $i at $(replay_elapsed)s: map RMSE $d"
        if awk -v d="$d" -v b="$best_d" 'BEGIN{exit !(d < b)}'; then best_d=$d; best=$i; fi
        settle 1
    done
    magick "$STAGE/burst_$best.png" -quality 92 "$OUTDIR/${1}_$MODE.jpg"
    echo "  -> $OUTDIR/${1}_$MODE.jpg (frame $best, map RMSE $best_d)"
}
HERO_AT_S=95   # the replay second shot (molenberg.fit): just past the crossing at the foot of the Molenberg
place_hero() { place_at "$HERO_AT_S"; }
place_at() { # place_at <s> — the map page once the replay reaches <s>; no seek, which would lose the route
    goto_map_page
    local t
    if (( $(replay_elapsed) > $1 + 5 )); then
        echo "  ! replay already past ${1}s: run this shot before the later ones" >&2; return 1
    fi
    for (( t=0; t<900; t++ )); do (( $(replay_elapsed) >= $1 )) && return 0; settle 1; done
    echo "  ! replay never reached ${1}s" >&2; return 1
}
survey() { # survey <kind> — the map page every 20 s through a stretch, for picking a shot's second
    local dir="screencaps/survey" s=0 end
    mkdir -p "$dir"
    end=$(( $(stretch_seconds "$1") ))
    s=$(( ($(replay_elapsed) / 20 + 1) * 20 ))   # the first mark still ahead once the ride is up
    goto_map_page
    while (( s <= end )); do
        # A gap in the recording (a stop) makes the replay jump: skip the marks it jumped over.
        while (( $(replay_elapsed) > s + 5 && s <= end )); do s=$(( s + 20 )); done
        place_at "$s" || return 1
        cap "survey"; magick "$STAGE/survey.png" -quality 85 "$dir/${1}_${MODE}_$(printf %03d "$s").jpg"
        s=$(( s + 20 ))
    done
    echo "  -> $dir/${1}_${MODE}_*.jpg"
}
stretch_seconds() { case "$1" in hairpins) echo 754 ;; summit) echo 663 ;; descent) echo 198 ;; rolling) echo 750 ;; esac; }
shot_survey_hairpins() { session_start; survey hairpins; }
shot_survey_summit() { session_start; survey summit; }
shot_survey_descent() { session_start; survey descent; }
shot_survey_rolling() { session_start; survey rolling; }

PALETTES_AT_S=400   # summit replay second (survey_summit, K3, 2026-12-14): the last ramp in orange
                    # and red, the descent past the top beyond it, where Turbo colours and Garmin does not
shot_palettes() { # page 1: the hud_sparkline layout under two non-house palette pairs
    echo "palettes: hud_sparkline layout below the summit, Turbo + Wahoo (Text), Garmin + Intervals.icu (Fill)"
    session_start
    local pair hud zone at="$PALETTES_AT_S"
    for pair in "hud_sparkline turbo_wahoo" "hud_sparkline_fill garmin_intervals"; do
        read -r hud zone <<<"$pair"
        # Set while playing, then hold: a config change restarts the fields, and a paused replay
        # would leave them reading No data. The second pair stands a few seconds of road later.
        set_hud "scripts/fixtures/hud/$hud.json"
        set_zone "scripts/fixtures/zone/$zone.json"
        if (( at )); then place_at "$at" || return 1; fi
        settle 3; replay_cmd PAUSE >/dev/null; settle 2
        cap_as "palette_$zone"
        replay_cmd PLAY >/dev/null
        at=0   # the second pair shoots as soon as its configs are in
    done
    set_zone scripts/fixtures/zone/barberfish.json
}

shot_add_field_picker() { # editor: the Karoo's field picker with the Barberfish fields listed
    # One shot: the profile editor stays light in night mode. The picker only opens; cancel
    # leaves the page as it was, and editor_page's force-stop drops the editor next time.
    echo "add_field_picker: Barberfish page in the profile editor, ADD FIELD, Barberfish category"
    editor_page "Barberfish"
    # By position: the page's live previews never idle, so a UI dump of the editor fails.
    tap_xy $((W/2)) 735; settle 2     # ADD FIELD, bottom middle
    scroll_to text "BARBERFISH"
    # Drag the category header up to just under the sensor icons (slow, so it does not fling),
    # then open it: its field list fills the screen below.
    local y1
    read -r _ y1 _ _ <<<"$(ui box text "BARBERFISH")"
    A shell input swipe $((W/2)) "$y1" $((W/2)) 190 1500; settle 1.5
    dump; tap text "BARBERFISH"; settle 1.5
    cap add_field_picker
    magick "$STAGE/add_field_picker.png" -quality 92 "$OUTDIR/add_field_picker.jpg"
    echo "  -> $OUTDIR/add_field_picker.jpg"
    tap_xy 40 735; settle 1     # the red cancel button, bottom left
}




FIELDS_AT_S=240   # rolling replay second (K3, 2026-12-14): about km 20, with the descent's
                  # last 5 km ahead, mostly blue, flat stretches left plain and two short rises
shot_barberfish_fields() { # page 2: full data page (HUD row + profile + fields), the second hero
    echo "barberfish_fields: data page 2 on the rolling descent"
    session_start
    set_hud scripts/fixtures/hud/barberfish_fields.json
    config_get time "$STAGE/time_saved.json"
    config_set time scripts/fixtures/time_racing.json
    # The replay drives GPS, not the barometer, so live Grade would read 0.0 %: pin a descent.
    pin_grade scripts/fixtures/grade_pin_descent.json
    place_at "$FIELDS_AT_S" || return 1
    # Pause the ride for a minute so moving time falls behind elapsed time and the two average
    # speeds separate; with no stop they read the same. Pausing the replay app instead does not
    # pause the ride (K3, 2026-09-22).
    press_button bottom_right; settle 60; press_button bottom_right; settle 3
    goto_page 2; settle_drawer
    cap_as barberfish_fields
    unpin_grade
}

shot_karoo_vs_barberfish() { # page 3: native vs Barberfish paired single fields (no HUD row)
    echo "karoo_vs_barberfish: data page 3"
    session_start
    own_hud   # the HUD is one config for every page; show the one set up for this page
    place_page 3; cap_as karoo_vs_barberfish
}
place_page() { # place_page <n> — the hero's spot on the big climb, where power and HR have values
    replay_seek 0.236; settle 20
    goto_page "$1"; settle_drawer
}

# Hairpins replay seconds, picked from survey_hairpins (K3, 2026-12-13). The width trio comes first:
# a session runs its shots in order, and the replay cannot go back.
GRADE_MAP_WIDTH_AT_S=160   # hairpins just ahead, green into orange into red, a chevron on every leg
GRADE_MAP_AT_S=440         # a red zigzag of hairpins straight ahead, clear of the POI banner at 480 s
shot_grade_map_width() { # page 1: one moment at Narrow, Medium and Wide (grade map settings)
    echo "grade_map_width: map page on the hairpins, the band at each width"
    session_start
    set_hud scripts/fixtures/hud/hud_sparkline.json
    place_at "$GRADE_MAP_WIDTH_AT_S" || return 1
    local width
    for width in NARROW MEDIUM WIDE; do
        # A config change restarts the fields, and a paused replay sends nothing to refill them:
        # the HUD would read No data. Change the width while playing, then hold, so the three
        # shots stand about 3 s of road apart.
        set_grade_map_width "$width"; settle 3
        replay_cmd PAUSE >/dev/null; settle 2
        cap_as "grade_map_$(tr '[:upper:]' '[:lower:]' <<<"$width")"
        replay_cmd PLAY >/dev/null
    done
    config_set grade_map "$STAGE/grade_map_saved.json"
}
set_grade_map_width() { # set_grade_map_width NARROW|MEDIUM|WIDE — the rider's own map config at that width
    python3 -I -c 'import json, sys; c = json.load(open(sys.argv[1])); c["width"] = sys.argv[2]; json.dump(c, open(sys.argv[3], "w"))' \
        "$STAGE/grade_map_saved.json" "$1" "$STAGE/grade_map_width.json"
    config_set grade_map "$STAGE/grade_map_width.json"
}
shot_grade_map() { # page 1: the same map view with the grade map on, then off (grade map page hero pair)
    echo "grade_map: map page on the hairpins, grade map on then off"
    session_start
    set_hud scripts/fixtures/hud/hud_sparkline.json
    place_at "$GRADE_MAP_AT_S" || return 1
    replay_cmd PAUSE >/dev/null; settle 2   # hold the moment: on and off show the same road
    # Assumes the map's extension effects are on at entry (the puzzle toggle is a flip, its state
    # cannot be read).
    cap_as grade_map_on
    map_extensions_toggle; settle 3
    cap_as grade_map_off
    map_extensions_toggle; settle 3    # leave the map as found
    replay_cmd PLAY >/dev/null
}

# The replay's HR sensor, stepped through its tap cycle (streaming, searching, missing) on the
# replay screen until its readout shows <state>: "···" searching, "--" missing, a number streaming.
# Needs the forked replay with "Separate sensors" on and its four devices paired to the profile;
# with one combined device the readouts do not respond to taps.
replay_hr() { # replay_hr streaming|searching|missing
    local i now
    replay_open
    for i in 1 2 3; do
        dump
        if ui has text "--" >/dev/null 2>&1; then now=missing
        elif ui has text "···" >/dev/null 2>&1; then now=searching
        else now=streaming; fi
        [[ "$now" == "$1" ]] && return 0
        tap text "HR"; settle 1
    done
    echo "  ! replay HR never reached $1 (Separate sensors off?)" >&2; return 1
}
to_ride() { dump; if ui has text "To ride" >/dev/null 2>&1; then tap text "To ride"; settle 3; fi; ride_front; }

HR_MISSING_AT_S=200   # Molenberg replay second, at the earliest; the search and the drop take minutes
shot_hud_hr_missing() { # page 1: the hero's HUD while the Karoo searches for HR, then without it
    echo "hud_hr_missing: map page, HR searching in its own column, then the 2-column HUD"
    session_start
    set_hud scripts/fixtures/hud/hud_sparkline.json
    # Any moment from here on will do: the replay jumps the stops in the recording, and one
    # after the hero's second can carry it past this mark before the shot starts.
    (( $(replay_elapsed) >= HR_MISSING_AT_S )) || place_at "$HR_MISSING_AT_S"
    # A sensor that goes missing is searched for first, keeping its column; the Karoo gives up
    # after a while, reports it not available, and the column drops. It retries a few minutes
    # later and the column returns as searching (K3, 2026-09-25).
    replay_hr missing; to_ride
    goto_map_page; settle_drawer
    cap_as hud_hr_searching
    # Watch the HUD label row, which holds still while values tick and moves only with the
    # columns. No seek back to the hero's spot: seeking pauses the replay, and the live fields
    # read No data for a while after.
    local band="480x32+0+72" t d
    magick "$STAGE/hud_hr_searching_$MODE.png" -crop "$band" +repage "$STAGE/labels_ref.png"
    for (( t=0; t<600; t+=5 )); do
        settle 5
        A exec-out screencap -p > "$STAGE/labels_probe.png"
        magick "$STAGE/labels_probe.png" -crop "$band" +repage "$STAGE/labels_now.png"
        d=$(magick compare -metric RMSE "$STAGE/labels_now.png" "$STAGE/labels_ref.png" null: 2>&1 \
            | sed 's/.*(\(.*\))/\1/' || true)
        if awk -v d="$d" 'BEGIN{exit !(d > 0.05)}'; then break; fi
    done
    echo "  ... label row moved after about ${t}s of searching"
    settle_drawer
    cap_as hud_hr_hidden
    replay_hr streaming; to_ride
}

# ============================= main ==========================================
ALL=(design_karoo add_field_picker app_config hud_sparkline hud_hr_missing barberfish_fields palettes
    karoo_vs_barberfish grade_map_width grade_map)
targets=("$@"); [[ ${#targets[@]} -eq 0 ]] && targets=("${ALL[@]}")

require_device || { echo "no device" >&2; exit 1; }
keep_awake
echo "capturing to $OUTDIR"

run_shot() {
    if declare -F "shot_$1" >/dev/null; then "shot_$1"
    else echo "unknown shot: $1 (known: ${ALL[*]})" >&2; fi
}
for s in "${targets[@]}"; do needs_session "$s" || run_shot "$s"; done
if needs_session "${targets[@]}"; then
    save_theme
    for MODE in ${MODES:-night day}; do
        set_theme $MODE
        for SESSION_KIND in "${SESSION_KINDS[@]}"; do
            todo=()
            for s in "${targets[@]}"; do
                needs_session "$s" && [[ $(session_kind "$s") == "$SESSION_KIND" ]] && todo+=("$s")
            done
            (( ${#todo[@]} )) || continue
            echo "ride session, $SESSION_KIND, $MODE"
            session_start
            for s in "${todo[@]}"; do run_shot "$s"; done
            session_end
        done
    done
    restore_theme
fi
echo "done."
