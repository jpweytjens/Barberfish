# Changelog

## Unreleased

Wind (needs the Headwind extension):
- A Wind field and HUD slot: the headwind or tailwind speed, colored by the threshold scale, with an arrow showing where the wind blows relative to you
- A windsock on the map ahead of your position, longer with more wind, switched on in the Wind card
- The Wind card greys out with an install hint when the Headwind extension is missing
- The Wind HUD slot can show your speed above the wind: turn on Show speed on the slot, with its own speed smoothing. Thanks to Aryeh95 for the contribution.

Distance fields:
- Distance, Distance Remaining and Ride Remaining show two decimals below 100, as the Karoo's own fields do: the last 50 m of a route no longer reads 0.0
- The two icons in Ride Remaining are grey, line up, and stay in place as the numbers get shorter

## 5.0 Polished

HUD:
- Each Karoo profile can have its own HUD. Thanks to Theolean and u/docLenz for the request.
- New HUD (compact): the same HUD in a shorter row
- Speed and Avg Speed can be colored against a threshold, as text or a fill, as the fields already could
- A column dropped for a missing sensor no longer comes back as "Searching…" after a pause
- Smaller touch-ups: No GPS signal fits on one line in a 3 column HUD, long distances in Ride Remaining keep their icon, and the settings preview shows values at their size on the Karoo

Easier to read:
- Larger numbers in the 3 and 4 column HUD, in Ride Remaining, and in data fields with values longer than three characters. Thanks to jspv and u/Pleasant-Carbon for the request.
- Larger HUD labels, and less space above the HUD's numbers
- On a one-column page, data fields take the same height as the Karoo's own. If a page keeps the old height, restart the Karoo

Profile:
- 2 km lookahead, next to 5, 10 and 20 km. Thanks to DavidGarciaLLion and u/OkConversation1960 for the request.
- In miles the lookahead is 2, 5, 10 or 20 mi, where it was 3, 6 and 12
- Tapping the profile shows the new lookahead at once, on the HUD strip and the Profile field
- Profile and Overview say No route when no route is loaded

Zone colors:
- Up to nine power and HR zones are colored, the most a Karoo profile holds. HSLuv's five HR zones shift a little. Thanks to bartTC for the report and the fix.
- New Wahoo palette from the Wahoo app. The earlier one is now Wahoo (legacy), and stays selected if you chose it
- Karoo, Wahoo (legacy), Zwift and Intervals.icu use their exact colors, where they were close estimates. The Karoo grade colors follow
- Barberfish's orange is a little lighter, for even steps from yellow to red

Grade map:
- Follows the road through bends and hairpins with Offline maps on, in the new Karoo files section. Android asks for access to photos and media, where the Karoo keeps its maps. Thanks to timklge for the idea.
- Off route, the way back is colored by grade, and the Profile and HUD strip show its terrain. Needs Offline maps
- New Width setting: Narrow, Medium (the old width) or Wide. Thanks to alessandrovalenti, u/mitja_bonca and u/mimimimimi2 for the request.
- The grade map and Overview follow navigation to a pin or POI

Efficiency:
- A grade map, HUD profile strip or fourth HUD column you turned off no longer reads data
- Fields redraw only when their value changes
- The grade map does less work on long routes

Debug log:
- Barberfish keeps a debug log on the Karoo, for bug reports. Nothing leaves the Karoo unless you export it
- The new Report a bug section exports it to your phone over Wi-Fi and opens a bug report with your Barberfish version filled in. GitHub issues are public, and so is an attached log
- On by default. Turning it off deletes the log

Updates:
- A notice on the Karoo tells you when a new version is out, and opens its page in the extension store

Settings:
- Climbing is now Map, and holds the Grade Map card. The Profile card moved to Data fields

Settings reset:
- A HUD profile strip last changed before 3.1 returns to its defaults
- Thresholds on Speed, Avg Speed, and Avg Speed in the HUD are switched off and need setting again. Smoothing and colors are kept

## 4.0

Grade map (beta, feedback welcome):
- While navigating, the route line on the map is colored by grade, in the same colors as the elevation profile, so climbs and descents show without leaving the map
- Chevrons along the line point the way. They can bunch on the steepest road, where the grade changes, or sit in between
- Road already ridden loses its chevrons, and on out-and-backs and laps the road ahead is drawn on top
- Off route, the Karoo's path back is drawn in red until you rejoin
- Turn it on in the new Grade Map card under Climbing, which also sets which grades are colored

New data fields:
- Distance, Distance Remaining, Ascent Remaining and Descent Remaining, also available as HUD slots
- Ride Remaining: the distance and climbing left, stacked in one field
- Overview: the whole route's elevation profile, with a dot for where you are

Palettes and colors:
- New Barberfish palette for grade, power and HR zones: Karoo's climb colors in even steps, a muted flat band, and blue descents
- Emphasis, which picks the grades that get color, is set by dragging handles on the palette bar, separately for climbs and descents. The handles snap to the palette's bands, and the profile and map color exactly what the bar shows

Fields:
- The elevation sparkline field is now called Profile
- Fields can follow Karoo's Data Icons and Label Size settings, set once in the new Data Field Design section
- Grade shows a whole number or one decimal, with or without the % sign, on the field and in the HUD
- Profile and Overview can hide their header, giving the elevation line the whole cell
- Fields say why data is missing, like the native ones: No sensor, No route, Off route
- A HUD column whose sensor isn't paired is dropped, and the others share its width

Config screen:
- Previews play one simulated ride, so related fields show values that belong together
- The Global section is split into Palettes and Time

New defaults (saved settings are kept):
- Speed starts unsmoothed instead of at 3s
- Power Zone and HR Zone start with one decimal

Fixes:
- Global POIs now show on the elevation profile, not only the route's own. Thanks to Theolean for the report.
- Profile no longer goes blank when the HUD sparkline is set to Climbs or Off. Thanks to Jamie Bishop for the report.
- Climb highlights on the profile hold steady as you enter a climb and while off route. Thanks to timklge's karoo-routegraph for the inspiration.
- Off route, the profile holds your last on-route position instead of jumping back to the start
- On a route ridden in reverse, POIs show where you meet them, not mirrored to the far end
- The elevation profile no longer leaves black gaps: short colored stretches toward the far end, and flat road at exactly 0% with Emphasis off, are now filled
- In Fill mode, Grade keeps its color while it holds its last value, and the greyed value is readable in light mode
- A min or max range with only one end set is no longer invisible in Text mode on light theme
- Smaller touch-ups: time field icons turn green when the ride starts, threshold text colors adjust to the theme, the position dot stays inside the field at the route ends, POI dots are solid, placeholder text sits at the native height, green icons use Karoo's darker shade in light mode

Beta testers:
- Thanks to Theolean for testing the 4.0 betas.
- Want to try new features before they ship? Betafish, the beta channel, gets them first: github.com/jpweytjens/Betafish

## 3.3.1

Fixes:
- The HUD and grade no longer freeze on a slow climb, and one stuck field can no longer freeze the rest of the HUD. Thanks to NevBailey for the report.
- Grade and other decimal values are no longer cut off on devices set to Spanish, German, and similar languages; they now show a dot, like the native fields. Thanks to Sasker for the report.

## 3.3

New data fields:
- Max Power
- Power Zone, integer or with one decimal
- Max HR
- % Max HR
- HR Zone, integer or with one decimal. Thanks to Holdthedoor440 for the request.
- All five also selectable as HUD slots

Grade:
- Steadier reading, follows the road instead of lagging or jittering
- Shows "Searching…" while it warms up, then holds the last value in grey across stops, instead of going blank
- No more drift after pauses
- Grade bands aligned with Karoo build 1.634.2440

Coloring:
- New light-mode color palettes for zone and grade fields, tuned for daylight readability
- Palettes switch automatically with the system theme on both ride pages and config previews
- Value text in fill mode picks black or white per zone, whichever reads better. Thanks to Sasker for the suggestion.
- Speed can be colored against a fixed target or its own running average, like Avg Speed. Thanks to max-t-d for the request.
- Threshold coloring on Speed, Avg Speed, and Cadence respects text vs fill mode like zoned fields do

Sparkline:
- New Climbs mode for the HUD sparkline, a third setting next to Off and On: it stays hidden on flat ground and appears only as you come up on a climb, framed from the foot to the top
- Harder climbs reveal sooner, so a long ascent gives more notice than a short ramp
- Works while navigating a route, since that's where the climbs come from

Config screen:
- All configurable fields gathered into one Data fields section; threshold controls live with the fields they belong to
- Climbing and Sparkline use the same expand-and-collapse layout as the other fields
- Numeric inputs commit when you tap away, not only when you press Done
- Brand colors on active controls, selection borders, and the sparkline current-position dot
- Smaller touch-ups: card animation plays again, HUD preview width matches the sparkline, grade upper-bound shows ≥ instead of +

Fixes:
- Cadence shows "Searching…" while waiting for a sensor, instead of "Not available"
- Sparkline no longer stalls when settings load slowly

## 3.2

Sparkline:
- Smoother rendering near the current position dot
- Default lookahead lowered to 5 km
- Detected uphill climbs are tinted blue along the outline (Climber-style highlight)
- Route POIs now appear as outline markers; past POIs fade to grey
- Symmetric flat-band skipping on descents for cleaner gradient bands near zero grade
- New config toggles: show climbs, show POIs, and an independent descent-skip strength

Palettes:
- New Turbo grade palette, with full negative-grade coloring across 10 distinct descent shades

General:
- Fix value text clipping when the rerouting navigation toast appears mid-ride with key icons off. Thanks to LucasHuber for the report. 
- Improved data field rendering: values are now bitmap-rendered for pixel-accurate baseline alignment with native Karoo fields, on both Karoo 2 and Karoo 3
- More Karoo-like streaming state: header icon stays visible during "Searching…", stream-state text is sized to match, and is correctly centered.
- "No Laps Yet" placeholder on last-lap fields during the first lap

Config UI:
- Renamed the sparkline emphasis section and corrected its readout
- HUD preview uses on-device font sizing so it more closely matches the rendered field
- Grade band bar shows zone boundary labels for clearer reading


## 3.1 — Sparkline update

Accuracy:

The sparkline looked right in most cases but could drift or flatten in a few real-world ones. This release fixes those.

- Position now tracks distance-to-destination instead of distance-ridden, so the "you are here" marker stays correct after reroutes and restarts
- Lowered the default minimum elevation range to 50 m so small rollers actually look like rollers instead of a flat line (now configurable via Y-zoom)

Sparkline config:

Make the sparkline more configurable

- Profile detail  
  Control how much similar gradient segments are combined into one for a better a glance view
- X-axis warp  
  control how much the view stretches toward what's immediately ahead versus showing the full lookahead evenly
- Y-zoom  
  Close amplifies minor bumps, Wide smooths them out

Sparkline rendering:

- Smoother edges: segments near the window boundaries are now partially drawn instead of popping in, and the outline connects cleanly through the current position dot

Standalone sparkline field:

- New standalone elevation sparkline data field available outside the HUD

Visual:

- Desaturated past-section gradient fills in light mode
- Enlarged current-position dot for easier tracking

Config UI:

- Reorganized data fields: Grade moved to a "Climbing" subsection, NP moved to end of power fields
- Renamed "Climber" section to "Climbing"
- Clearer sparkline labels: Off / Mild / Medium / Max
- Default color palettes now use the original Karoo colors instead of the readability-corrected variants
- Clarified that the "Gradient colors" palette drives both the Grade data field and the sparkline gradient overlay

## 3.0

Elevation sparkline:

A tiny mountain profile now lives below your HUD.  

Only when a route is loaded, you see the past on the left, current gradient in the middle, upcoming elevation on the right. Tap to look 5, 10, or 20 km ahead. 

New data fields:

The field list was starting to feel like it only cared about your current moment. Now it also cares about your recent and average moments.

- (Last) Lap Power
- (Last) Lap Time
- (Last) Lap HR
- Average HR
- Cadence threshold coloring — set a target RPM or min/max zone, same system as average speed

ETA:

Three new ETA data fields powered by DEWMA.
- Remaining ride time (excluding paused time)
- Time to destination (including paused time)
- Clock-on-the-wall arrival time.

Elapsed/paused time fix:

Somebody at Karoo named the moving-time field `ELAPSED_TIME` and the total-time field `RIDE_TIME` and I got confused.

- Fixed elapsed time showing no values
- Fixed paused time showing large values

Zone colors:

Tweaked color palettes for increased readability in dark mode.

- APCA contrast tuning and HSLuv lightness correction per palette
- New HSLuv palette designed for readability in dark mode
- Zwift grade palette for indoor climb sessions

Compatibility:

- Light mode support
- Karoo 2 support

Config screen:

 - Config UI has more organisation and new UI to follow Karoo UI more closely.


## 2.0
- Configurable HUD slots  
each column independently selectable from Speed, HR, Power, Cadence, Avg Power, Normalized Power, or Grade; per-slot zone color mode
- Four-column HUD  
optional 4th column for an extra metric at a glance
- New fields: Cadence (instant, 3 s, 5 s, 10 s), Average Power, Normalized Power, Grade (EWMA smoothing, α=0.15, ~6 s time constant)
- Grade coloring  
gradient palette with Wahoo, Garmin, and Hammerhead styles
- Rendering overhaul  
Glance removed; pure RemoteViews with IBM Plex Sans Condensed headers, native font-size lookup, and correct value centering

## 1.0
Initial release with 15 data fields for power, heart rate, speed, time, navigation, and daylight — all with zone coloring and native Karoo styling.
- HR zones above the fifth and power zones above the seventh showed white. Thanks to bartTC
- The Karoo, Intervals.icu, Zwift and Wahoo (legacy) palettes now show the colors of their own apps
- The Karoo grade palette has its two greens in the Karoo's order, the lighter one on the gentlest climbs
