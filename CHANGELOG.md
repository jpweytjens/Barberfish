# Changelog

## 5.0

HUD:
- Each Karoo profile can have its own HUD, so every bike shows the numbers that suit it. Thanks to Theolean for the request.
- HUD (compact) is a second HUD in the field list: the same slots and settings in a shorter row, 24 px less on the Karoo 3 map page
- Less padding above the row of numbers
- Speed in the HUD can be colored against a target or your average speed, as the Speed field already could
- Speed and Avg Speed in the HUD let you choose between no color, colored text and a colored fill
- Smaller touch-ups: messages such as No GPS signal stay on one line in a 3 column HUD, a long distance in Ride Remaining no longer cuts off its icon, and the preview in the settings shows values at the size they have on the device

Easier to read:
- Numbers are larger: in the 3 and the 4 column HUD, in both rows of Ride Remaining, and in fields, where short values no longer shrink more than the cell requires
- HUD labels are larger too

Fields:
- On a one-column page, Barberfish fields take the same height as the Karoo's own, where they used to take more, up to twice as much with two rows. If a page keeps the old heights after the update, restart the Karoo
- Profile and Overview say No route when no route is loaded, where they used to stay blank
- The profile can show 2 km ahead, next to 5, 10 and 20 km, on the HUD strip and the Profile field alike
- With miles as your unit, the lookahead is 2, 5, 10 or 20 mi. It used to be 5, 10 and 20 km rounded down to 3, 6 and 12 mi
- Tapping the profile shows the new lookahead at once, with its distance in a pill in the colour of the position dot, on the HUD strip and now also the Profile field. The HUD strip used to hide the profile behind the distance for 2 s

Zone colors:
- Up to nine power or HR zones, the most a Karoo profile holds, are colored. Karoo, Barberfish and HSLuv have a color of their own for each zone, and HSLuv's five HR zones shift a little as a result
- New Wahoo palette with the colors of the Wahoo app. The earlier one is now Wahoo (legacy), and stays selected if you had chosen it

Grade map and Overview:
- Both now follow a route to a dropped pin or POI, as the HUD profile already did
- The grade map has a Width setting. Narrow is as thin as the Karoo's route line and leaves the arrows to the Karoo, Medium is the width it had, and Wide also covers the larger arrows the Karoo draws just ahead of you. Zoomed out far enough that the Karoo stops drawing those larger arrows, Medium and Wide draw as Narrow. Thanks to alessandrovalenti for the request.
- The grade map can follow the road through bends and hairpins, where it used to cut the corner. Turn on Offline maps in the new Karoo files section. It uses the offline maps on your Karoo, so Android asks for access to photos and media, which is where those maps are stored
- Off the route, the way back is colored by grade on the grade map, drawn along the road with a red edge, and the Profile field and the HUD strip show its terrain up to where it meets the route. It needs the Offline maps switch and a downloaded map; without one, the band stays red and the Profile holds its last position

Battery:
- With the grade map, the HUD's profile strip or the fourth HUD column turned off, Barberfish no longer reads the data behind them
- Fields redraw only when what they show has changed
- The grade map does less work per GPS fix on long routes

Debug log:
- Barberfish keeps a log on your Karoo, so a bug can be reported with the log of the ride where it happened. Nothing leaves the Karoo unless you export it
- Export it to your phone over Wi-Fi from the new Report a bug section, which also opens a bug report with your Karoo and version filled in. GitHub issues are public, so an attached log is too
- On by default. Turning it off deletes the log

Fixes:
- Avg Speed (moving) no longer shows an impossible value, such as 2386 mph, after the Karoo is switched off and on mid-ride. Thanks to bhcohen for the reports.
- Moving Time no longer runs while you stand still without a speed signal, so it can differ from the Karoo's ride timer. Avg Speed (moving) and ETA follow it

Settings:
- The Climbing section is now Map and holds the Grade Map card. The Profile card moved to Data fields, after Grade

Settings reset:
- If you last changed the HUD's profile strip before 3.1, it returns to its defaults after this update
- Thresholds set on the Speed and Avg Speed fields, and on Avg Speed in the HUD, are switched off by this update and need setting again. Smoothing and color choices are kept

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
