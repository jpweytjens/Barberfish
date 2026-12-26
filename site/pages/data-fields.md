# Data fields

Every data field Barberfish provides, as the Karoo draws it: the single-cell fields first, then the 3- and 4-column HUD strips.

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/all_fields_night.png"><img src="screenshots/all_fields_day.png" alt="Every Barberfish field rendered from its live preview, with the 3-column and 4-column HUD strips at the bottom"></picture></p>

Barberfish adds three things to the Karoo's own fields: [color by zone or grade](#color-by-zone-or-grade), [threshold colors](#thresholds) for speed and cadence, and [duration formats](#duration-formats) for every time field. Each is set per field in the Barberfish app, with a live preview, and applies mid-ride. The [HUD](hud.md) sets them per slot, and [Profile and Overview](elevation-profile.md) have a page of their own. The navigation fields take no options.

Power, Speed and Cadence also let you pick one of the Karoo's smoothing windows, up to an hour for Power. Grade takes its slope over the last 30 m of road.

## Color by zone or grade

Every power and heart-rate field colors by zone, and Grade and the Profile color by grade. The palette is yours to pick, from the Karoo's own to Barberfish's, Wahoo's or Zwift's, and the color mode sets where it goes: Text colors the value, Fill the cell. Power Zone, HR Zone and Grade show a whole number (`3`) or one decimal (`3.4`), set per field, and Grade can drop its `%`. [Color palettes](color-palettes.md) shows every palette in both modes; here are two combinations on the last ramp before a summit:

<table>
  <tr>
    <td align="center">Turbo grade, Wahoo zones in Text mode</td>
    <td align="center">Garmin grade, Intervals.icu zones in Fill mode</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/palette_turbo_wahoo_night.jpg"><img src="screenshots/palette_turbo_wahoo_day.jpg" alt="Map page on the last ramp before a summit, the descent beyond it in Turbo's blues and purple, grade map and profile in the Turbo palette, HR and power values colored by the Wahoo zones"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/palette_garmin_intervals_night.jpg"><img src="screenshots/palette_garmin_intervals_day.jpg" alt="The same ramp in the Garmin palette, the descent beyond the summit left grey, grade map and profile in the Garmin palette, HR and power cells filled by the Intervals.icu zones"></picture></td>
  </tr>
</table>

<table>
  <tr>
    <th></th>
    <td align="center">Integer</td>
    <td align="center">Decimal</td>
  </tr>
  <tr>
    <th>Power Zone</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/power_zone_integer_night.jpg"><img src="screenshots/power_zone_integer_day.jpg" alt="Power Zone field reading 3"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/power_zone_decimal_night.jpg"><img src="screenshots/power_zone_decimal_day.jpg" alt="Power Zone field reading 3.4"></picture></td>
  </tr>
  <tr>
    <th>Grade</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_integer_percent_night.jpg"><img src="screenshots/grade_integer_percent_day.jpg" alt="Grade field reading 13%"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_decimal_bare_night.jpg"><img src="screenshots/grade_decimal_bare_day.jpg" alt="Grade field reading 13.0 without a percent sign"></picture></td>
  </tr>
</table>

## Thresholds

Speed, average speed, and cadence can color against a threshold. Speed compares with the target you type (Fixed) or with your own average so far (Avg total, Avg moving). Average speed and cadence compare with a fixed target or a min/max range with warning bands. Under and Over set how far below and above the target, as a percentage of it, the color reaches full red or full green. [Threshold colors](color-palettes.md#threshold-colors) shows the scale.

<table>
  <tr>
    <th></th>
    <td align="center">Below</td>
    <td align="center">Slightly below</td>
    <td align="center">Within</td>
    <td align="center">Slightly above</td>
    <td align="center">Above</td>
  </tr>
  <tr>
    <th>Target, 30 km/h</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_target_under_night.jpg"><img src="screenshots/threshold_target_under_day.jpg" alt="Speed field reading 25.0 in red"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_target_slightly_under_night.jpg"><img src="screenshots/threshold_target_slightly_under_day.jpg" alt="Speed field reading 28.8, a dark red"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_target_at_night.jpg"><img src="screenshots/threshold_target_at_day.jpg" alt="Speed field reading 30.4, close to neutral"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_target_slightly_over_night.jpg"><img src="screenshots/threshold_target_slightly_over_day.jpg" alt="Speed field reading 31.2, a dark green"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_target_over_night.jpg"><img src="screenshots/threshold_target_over_day.jpg" alt="Speed field reading 35.6 in green"></picture></td>
  </tr>
  <tr>
    <th>Range, 25 to 32 km/h</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_range_below_night.jpg"><img src="screenshots/threshold_range_below_day.jpg" alt="Avg Speed Moving field reading 22.0 in red"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_range_slightly_below_night.jpg"><img src="screenshots/threshold_range_slightly_below_day.jpg" alt="Avg Speed Moving field reading 24.5 in orange"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_range_inside_night.jpg"><img src="screenshots/threshold_range_inside_day.jpg" alt="Avg Speed Moving field reading 28.5 in green"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_range_slightly_above_night.jpg"><img src="screenshots/threshold_range_slightly_above_day.jpg" alt="Avg Speed Moving field reading 32.5 in orange"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_range_above_night.jpg"><img src="screenshots/threshold_range_above_day.jpg" alt="Avg Speed Moving field reading 34.0 in red"></picture></td>
  </tr>
</table>

## Grey values

A grey value is the last known one, or one based on old data. The field goes back to its own color as soon as it has a current value.

| Field | Grey while |
| --- | --- |
| Max HR, Avg HR, Max Power, Avg Power, NP | The sensor is out of reach. The value stays until the ride ends |
| Lap Avg HR, Lap Avg Power | The sensor is out of reach. The value stays until the lap ends |
| Grade | You stand still, or the slope [cannot be estimated reliably](algorithms.md#grade) |
| Wind | The forecast is more than two hours old |

Take the Karoo to lunch and leave the bike outside, and Avg Power and NP still show the morning's numbers. Live values, such as HR and Power themselves, are never kept: without the sensor they say "Searching…" or "No sensor". So does a total that Barberfish has not shown yet this ride, or since the Karoo restarted.

## Duration formats

Duration fields (time, ETA, daylight) use one of three formats, all unambiguous at any length:

<table>
  <tr>
    <th></th>
    <td align="center">Under an hour</td>
    <td align="center">Over an hour</td>
  </tr>
  <tr>
    <th>Racing</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/time_racing_short_night.jpg"><img src="screenshots/time_racing_short_day.jpg" alt="Elapsed Time field reading 23'45&quot;"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/time_racing_long_night.jpg"><img src="screenshots/time_racing_long_day.jpg" alt="Elapsed Time field reading 1h23'45&quot;"></picture></td>
  </tr>
  <tr>
    <th>Clock</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/time_clock_short_night.jpg"><img src="screenshots/time_clock_short_day.jpg" alt="Elapsed Time field reading 0:23:45"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/time_clock_long_night.jpg"><img src="screenshots/time_clock_long_day.jpg" alt="Elapsed Time field reading 1:23:45"></picture></td>
  </tr>
  <tr>
    <th>Segments</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/time_segments_short_night.jpg"><img src="screenshots/time_segments_short_day.jpg" alt="Elapsed Time field reading 23m45s"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/time_segments_long_night.jpg"><img src="screenshots/time_segments_long_day.jpg" alt="Elapsed Time field reading 1h23m45s"></picture></td>
  </tr>
</table>

## Average speed variants

Average speed comes in two variants: Total and Moving. Total includes paused time, useful for ultra-distance events and [ACP randonneuring](https://www.audax-club-parisien.com/en/welcomepage/) checkpoint speeds. Moving excludes paused time.

## Ride Remaining

Ride Remaining stacks the distance and the climbing left on the route in one field. Stack Order puts either one on top, for a rider who paces by the kilometres or by the metres still to climb.

<table>
  <tr>
    <td align="center">Distance</td>
    <td align="center">Climb</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/effort_distance_first_night.jpg"><img src="screenshots/effort_distance_first_day.jpg" alt="Ride Remaining field with 23.4 km above 540 m of climbing"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/effort_climb_first_night.jpg"><img src="screenshots/effort_climb_first_day.jpg" alt="Ride Remaining field with 540 m of climbing above 23.4 km"></picture></td>
  </tr>
</table>

## Wind

Wind reads the Headwind extension's forecast. Without it the field shows "No
wind data", and the map windsock (switched on in the Wind card) stays hidden.

As a HUD slot, Wind can also show your speed: turn on Show speed on the slot and
the speed sits above the arrow and headwind number, with its own smoothing. The
colour stays on the wind. Without wind data the slot shows plain speed.
