# Gallery

## HUD and elevation profile

The [HUD](hud.md) and the [elevation profile](elevation-profile.md) each have a page of their own.

<table>
  <tr>
    <td align="center">Elevation profile below a 3-column HUD on the map view</td>
    <td align="center">HUD config with the Power column tapped to set its smoothing and zone color</td>
  </tr>
  <tr>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_sparkline_night.jpg"><img src="screenshots/hud_sparkline_day.jpg" alt="Map page with a 3-column HUD, the elevation profile, and the route drawn as a grade-colored band with chevrons up the Molenberg"></picture></td>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_config_night.jpg"><img src="screenshots/hud_config_day.jpg" alt="HUD config screen with a 4-column preview, the Power column selected, and its data field, smoothing, and zone color options below"></picture></td>
  </tr>
</table>

## Climbs mode

The profile stays hidden until a climb nears, flags it with a heads-up counter (`Climb 1/1` below: the first and only climb on that route), then frames it foot to summit until it clears at the top. The overlay appears earlier for harder climbs.

<table>
  <tr>
    <td align="center">Climbs mode flags the next climb before it arrives</td>
    <td align="center">Climbs mode frames the climb foot to summit</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/climbs_counter_night.jpg"><img src="screenshots/climbs_counter_day.jpg" alt="Climbs mode heads-up showing the next climb on the route"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/climbs_profile_night.jpg"><img src="screenshots/climbs_profile_day.jpg" alt="Climbs mode profile framing a climb foot to summit with the position dot partway up"></picture></td>
  </tr>
</table>

## Grade

Grade colors its cell by the gradient palette, searches until it has 30 m of road, and greys out when the estimate is not reliable, holding the last reading instead of going blank ([how the estimate works](algorithms.md#grade)).

<table>
  <tr>
    <th></th>
    <td align="center">First 30 m</td>
    <td align="center">Riding</td>
    <td align="center">Stopped</td>
  </tr>
  <tr>
    <th>Grade</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_searching_night.jpg"><img src="screenshots/grade_searching_day.jpg" alt="Grade data field showing Searching before it has 30 m of road to fit"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_color_night.jpg"><img src="screenshots/grade_color_day.jpg" alt="Grade data field in fill mode, orange cell at 13 percent"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_stale_night.jpg"><img src="screenshots/grade_stale_day.jpg" alt="Grade data field in fill mode holding the last reading in grey when no reliable estimate is available"></picture></td>
  </tr>
</table>

## Other palettes

The grade palette and the power and HR palettes are picked separately, and each field and HUD slot chooses Text or Fill on its own, so any pairing works ([all palettes](color-palettes.md)). Two pairings on the switchbacks of one climb:

<table>
  <tr>
    <td align="center">Turbo grade, Wahoo zones in Text mode</td>
    <td align="center">Garmin grade, Intervals.icu zones in Fill mode</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/palette_turbo_wahoo_night.jpg"><img src="screenshots/palette_turbo_wahoo_day.jpg" alt="Map page on a switchback climb, grade map and profile in the Turbo palette, HR and power values colored by the Wahoo zones"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/palette_garmin_intervals_night.jpg"><img src="screenshots/palette_garmin_intervals_day.jpg" alt="Map page on a switchback climb, grade map and profile in the Garmin palette, HR and power cells filled by the Intervals.icu zones"></picture></td>
  </tr>
</table>

## Themes and the native comparison

Light and dark mode are both supported, with [each palette tuned per theme](color-palettes.md).

<table>
  <tr>
    <td align="center">Light mode with the HUD and route fields</td>
    <td align="center">Karoo native fields beside their Barberfish counterparts</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/route_fields_night.jpg"><img src="screenshots/route_fields_day.jpg" alt="Light mode data page with the HUD, Overview, Ride Remaining, HR Zone and Grade"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/karoo_vs_barberfish_night.jpg"><img src="screenshots/karoo_vs_barberfish_day.jpg" alt="Karoo native fields next to Barberfish equivalents on a 5-row data page"></picture></td>
  </tr>
</table>

## Config screens

Every option lives in the Barberfish app with live previews, and changes apply mid-ride.

<table>
  <tr>
    <td align="center"><a href="data-fields.md">Data fields</a>, grouped by category</td>
    <td align="center"><a href="color-palettes.md">Palette</a> pickers with live previews</td>
  </tr>
  <tr>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/config_night.jpg"><img src="screenshots/config_day.jpg" alt="Main Barberfish config screen with its seven collapsed sections"></picture></td>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/palette_config_night.jpg"><img src="screenshots/palette_config_day.jpg" alt="Palettes section with power, HR, and grade palette pickers and their previews"></picture></td>
  </tr>
  <tr>
    <td align="center"><a href="matching-karoo.md">Data field design</a>, set to match the Karoo's own</td>
    <td align="center"><a href="data-fields.md#thresholds">Threshold</a> controls on the Speed field</td>
  </tr>
  <tr>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/design_barberfish_night.jpg"><img src="screenshots/design_barberfish_day.jpg" alt="Barberfish Data Field Design section with icons on and label size small"></picture></td>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_controls_night.jpg"><img src="screenshots/threshold_controls_day.jpg" alt="The Speed field's threshold controls: a source picker offering Fixed, Avg total and Avg moving, a target of 30 km/h, and under and over margins of 10 percent"></picture></td>
  </tr>
</table>
