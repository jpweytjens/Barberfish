# What's new in 5.0

5.0 is named Polished: most of it was written in Poland, and most of it is polish. These are the changes you can see; the [changelog](changelog.md) has all of them.

## Larger numbers

The HUD with 3 or 4 columns, Ride Remaining, and fields with longer values now fill more of their cell. The same values in both versions:

<table>
  <tr>
    <th></th>
    <td align="center">4.0</td>
    <td align="center">5.0</td>
  </tr>
  <tr>
    <th>HUD</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_4_0_night.jpg"><img src="screenshots/hud_4_0_day.jpg" alt="The 4.0 HUD with speed 27.0, heart rate 178 and 3s power 340"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_strip_off_night.jpg"><img src="screenshots/hud_strip_off_day.jpg" alt="The 5.0 HUD with the same values, drawn larger"></picture></td>
  </tr>
  <tr>
    <th>Ride Remaining</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/ride_remaining_4_0_night.jpg"><img src="screenshots/ride_remaining_4_0_day.jpg" alt="Ride Remaining in 4.0: 23.4 km and 540 m of climbing left"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/effort_distance_first_night.jpg"><img src="screenshots/effort_distance_first_day.jpg" alt="Ride Remaining in 5.0: the same values, drawn larger"></picture></td>
  </tr>
  <tr>
    <th>Elapsed Time</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/elapsed_time_4_0_night.jpg"><img src="screenshots/elapsed_time_4_0_day.jpg" alt="Elapsed Time in 4.0: 1 hour, 23 minutes and 45 seconds"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/time_racing_long_night.jpg"><img src="screenshots/time_racing_long_day.jpg" alt="Elapsed Time in 5.0: the same time, drawn larger"></picture></td>
  </tr>
</table>

## Grade map widths

The [grade map](grade-map.md) has a Width setting: Narrow, Medium (the old width) or Wide. With [Offline maps](offline-maps.md) on, it follows the road through the hairpins.

<table>
  <tr>
    <td align="center">Narrow</td>
    <td align="center">Medium</td>
    <td align="center">Wide</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_map_narrow_night.jpg"><img src="screenshots/grade_map_narrow_day.jpg" alt="Hairpins on the Tranquilo climb with the grade map's line as thin as the Karoo's, the Karoo's small yellow chevrons along it"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_map_medium_night.jpg"><img src="screenshots/grade_map_medium_day.jpg" alt="The same hairpins with the grade map's line wider, drawing its own yellow chevrons"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_map_wide_night.jpg"><img src="screenshots/grade_map_wide_day.jpg" alt="The same hairpins with the grade map's line at its widest, its chevrons covering the Karoo's"></picture></td>
  </tr>
</table>

## A HUD per profile

Each Karoo profile can have [its own HUD](hud.md#a-hud-per-profile): power on the road bike, none on the mountain bike without a power meter.

<table>
  <tr>
    <th></th>
    <td align="center">Road</td>
    <td align="center">MTB</td>
  </tr>
  <tr>
    <th>HUD</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_road_night.jpg"><img src="screenshots/hud_road_day.jpg" alt="A 4-column HUD with speed, heart rate, 3s power and grade"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_mtb_night.jpg"><img src="screenshots/hud_mtb_day.jpg" alt="A 3-column HUD with speed, heart rate and grade"></picture></td>
  </tr>
</table>

## The next 2 km

The [elevation profile](elevation-profile.md) can look 2 km ahead, next to 5, 10 and 20 km. Tap it to switch, on the Profile field and the HUD alike. In miles it now looks 2, 5, 10 or 20 mi ahead, where it was the km values converted to 3, 6 and 12.

<table>
  <tr>
    <th></th>
    <td align="center">Profile</td>
    <td align="center">HUD</td>
  </tr>
  <tr>
    <th>2 km</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/profile_lookahead_pill_2km_night.jpg"><img src="screenshots/profile_lookahead_pill_2km_day.jpg" alt="Profile field showing the next 2 km, a 2 km pill over it"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_lookahead_pill_2km_night.jpg"><img src="screenshots/hud_lookahead_pill_2km_day.jpg" alt="HUD with the next 2 km in its profile strip, a 2 km pill over it"></picture></td>
  </tr>
</table>

## A new Wahoo palette

Wahoo now has the colors of the Wahoo app. The earlier palette stays as Wahoo (legacy), and stays selected if you chose it. The [color palettes](color-palettes.md) page shows both for power and HR.

<table>
  <tr>
    <th>Wahoo (legacy)</th>
    <td><img src="palettes/palette-power-wahoo-legacy.svg" alt="Wahoo (legacy) power zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Wahoo</th>
    <td><img src="palettes/palette-power-wahoo.svg" alt="Wahoo power zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
</table>

## A log for bug reports

Barberfish keeps a [debug log](debug-log.md) as you ride, so a bug can be traced after the fact. Scan the code under Report a bug to get the log on your phone, then add it to your bug report. It stays on the Karoo until you do.

<p align="center"><img src="screenshots/debug_export_code_day.jpg" width="320" alt="The export section on the Karoo: a QR code with the Barberfish logo in the middle, and the address it opens below it"></p>

## Also new

- [HUD (compact)](hud.md) is the same HUD in a shorter row, which leaves more room for the map.
- [Thresholds](data-fields.md#thresholds) color Speed and Avg Speed in the HUD too.
- [Zone colors](zone-counts.md) cover up to nine power and HR zones.
- [The way back to the route](offline-maps.md#the-way-back-to-the-route) is colored by grade when you are off it, and the Profile shows its terrain.
- The [grade map](grade-map.md) and Overview follow navigation to a pin or POI.

Two settings reset with the update, and [the changelog](changelog.md) lists which.
