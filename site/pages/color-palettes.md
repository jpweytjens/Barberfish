# Color palettes

Every field has a color mode. None, the default, leaves the field as the Karoo draws it. Text colors the value, and Fill paints the cell and picks black or white for the value on top.

<table>
  <tr>
    <th></th>
    <td align="center">None</td>
    <td align="center">Text</td>
    <td align="center">Fill</td>
  </tr>
  <tr>
    <th>Color mode</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/power_zone_none_night.jpg"><img src="screenshots/power_zone_none_day.jpg" alt="Power field in None mode, the value in the Karoo's plain ink"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/power_zone_text_night.jpg"><img src="screenshots/power_zone_text_day.jpg" alt="Power field in Text mode, zone-colored orange value on the dark cell background"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/power_zone_fill_night.jpg"><img src="screenshots/power_zone_fill_day.jpg" alt="Power field in Fill mode, orange zone-colored cell with auto-picked white value"></picture></td>
  </tr>
</table>

Every palette is tuned to stay legible in both modes on either Karoo theme ([how the colors are tuned](color-tuning.md)), so each one below takes three rows: Text on the light theme and Text on the dark theme, each tuned for its background, then Fill, which looks the same on both.

## Zone palettes

Power and heart-rate fields color by zone. Power is shown for the Karoo's default seven zones:

<table>
  <tr>
    <th></th>
    <td>Power zones</td>
  </tr>
  <tr>
    <th>Karoo</th>
    <td><img src="palettes/palette-power-karoo.svg" alt="Karoo power zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Barberfish</th>
    <td><img src="palettes/palette-power-barberfish.svg" alt="Barberfish power zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Wahoo</th>
    <td><img src="palettes/palette-power-wahoo.svg" alt="Wahoo power zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Wahoo (legacy)</th>
    <td><img src="palettes/palette-power-wahoo-legacy.svg" alt="Wahoo (legacy) power zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Zwift</th>
    <td><img src="palettes/palette-power-zwift.svg" alt="Zwift power zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Intervals.icu</th>
    <td><img src="palettes/palette-power-intervals.svg" alt="Intervals.icu power zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>HSLuv</th>
    <td><img src="palettes/palette-power-hsluv.svg" alt="HSLuv power zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
</table>

Heart rate is shown for its default five:

<table>
  <tr>
    <th></th>
    <td>HR zones</td>
  </tr>
  <tr>
    <th>Karoo</th>
    <td><img src="palettes/palette-hr-karoo.svg" alt="Karoo heart-rate zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Barberfish</th>
    <td><img src="palettes/palette-hr-barberfish.svg" alt="Barberfish heart-rate zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Wahoo</th>
    <td><img src="palettes/palette-hr-wahoo.svg" alt="Wahoo heart-rate zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Wahoo (legacy)</th>
    <td><img src="palettes/palette-hr-wahoo-legacy.svg" alt="Wahoo (legacy) heart-rate zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Zwift</th>
    <td><img src="palettes/palette-hr-zwift.svg" alt="Zwift heart-rate zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Intervals.icu</th>
    <td><img src="palettes/palette-hr-intervals.svg" alt="Intervals.icu heart-rate zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>HSLuv</th>
    <td><img src="palettes/palette-hr-hsluv.svg" alt="HSLuv heart-rate zones: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
</table>

A profile with another number of zones still gets a color for every zone; [Zone counts](zone-counts.md) charts each palette from five to nine.

The Barberfish zone palette is its grade gradient sliced the way Karoo's is: the flat band is Zone 1 and the six climb bands are Zones 2 to 7, with HR taking the same five-zone subset. [How the colors are tuned](color-tuning.md#three-palettes-built-from-scratch) describes how that gradient is built.

## Grade palettes

The Grade field, the elevation profile and the grade map share one grade palette, so a color means the same grade on all three:

<table>
  <tr>
    <th></th>
    <td>Grade bands</td>
  </tr>
  <tr>
    <th>Karoo</th>
    <td><img src="palettes/palette-grade-karoo.svg" alt="Karoo grade bands: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Barberfish</th>
    <td><img src="palettes/palette-grade-barberfish.svg" alt="Barberfish grade bands: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Turbo</th>
    <td><img src="palettes/palette-grade-turbo.svg" alt="Turbo grade bands: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Wahoo</th>
    <td><img src="palettes/palette-grade-wahoo.svg" alt="Wahoo grade bands: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Garmin</th>
    <td><img src="palettes/palette-grade-garmin.svg" alt="Garmin grade bands: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>HSLuv</th>
    <td><img src="palettes/palette-grade-hsluv.svg" alt="HSLuv grade bands: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
  <tr>
    <th>Zwift</th>
    <td><img src="palettes/palette-grade-zwift.svg" alt="Zwift grade bands: as text on the light theme, as text on the dark theme, and as Fill"></td>
  </tr>
</table>

The palettes differ in two ways, both at the bottom of the bar. First, only Barberfish and Turbo color descents. On the others a descent looks like flat road: the Grade field shows its value plain, the elevation profile leaves it unfilled, and the [grade map](grade-map.md#reading-the-grade-map) draws it in its neutral. Over a summit, that decides whether the far side reads at all:

<table>
  <tr>
    <th></th>
    <td align="center">Turbo</td>
    <td align="center">Garmin</td>
  </tr>
  <tr>
    <th>Descent</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/palette_turbo_wahoo_profile_night.jpg"><img src="screenshots/palette_turbo_wahoo_profile_day.jpg" alt="HUD with an elevation profile over a summit, the climb in Turbo's yellows and reds and the descent beyond in blues and purple"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/palette_garmin_intervals_profile_night.jpg"><img src="screenshots/palette_garmin_intervals_profile_day.jpg" alt="The same HUD layout in the Garmin palette, the climb colored and the descent beyond the summit left black"></picture></td>
  </tr>
</table>

Second, Barberfish's flat band runs from −2 to +2 per cent, so a false flat counts as flat whichever way it tilts. The other palettes start their first band at 0.

## Emphasis

Emphasis picks the grades that take a color, so flat road stays quiet and the climbs stand out. It is a handle on the palette bar in the Profile card and the Grade Map card, snapped to the palette's bands: the climb handle colors its band and every steeper one, the descent handle its band and every steeper descent. Parking a handle at the end of the bar turns that side off.

The two palette differences above set where the handles can go. A descent handle exists only on the palettes that color descents, Barberfish and Turbo. On Barberfish, whose flat band spans zero, the climb handle has one more stop, at the flat band's lower edge, where it meets the descent handle and puts every color of the palette on the road.

The profile and the grade map treat the road left quiet differently: the profile leaves it unfilled, an outline over its silhouette, and the grade map draws it in [its neutral](grade-map.md#reading-the-grade-map). The bars below show both, for the Barberfish palette with its handles met and at its default, then for the Karoo palette, which has no descent side:

<table>
  <tr>
    <th></th>
    <td align="center">Handles met</td>
    <td align="center">Default</td>
    <td align="center">Karoo palette</td>
  </tr>
  <tr>
    <th>Profile</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/emphasis_all_night.jpg"><img src="screenshots/emphasis_all_day.jpg" alt="Barberfish palette bar with both handles at -2 percent, so every band from the flat band up and every descent band is colored"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/emphasis_default_night.jpg"><img src="screenshots/emphasis_default_day.jpg" alt="Barberfish palette bar with the climb handle at 2 percent and the descent handle at -2 percent, the flat band between them an empty outline"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/emphasis_climbs_night.jpg"><img src="screenshots/emphasis_climbs_day.jpg" alt="Karoo palette bar starting at 0 percent with a single climb handle at 5 percent, the stretch below it an empty outline, and no descent side"></picture></td>
  </tr>
  <tr>
    <th>Grade map</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/emphasis_map_all_night.jpg"><img src="screenshots/emphasis_map_all_day.jpg" alt="The same Barberfish bar as the Grade Map card shows it: every band colored, so no neutral appears"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/emphasis_map_default_night.jpg"><img src="screenshots/emphasis_map_default_day.jpg" alt="Barberfish bar as the Grade Map card shows it: the flat band between the handles painted in the map's muted green neutral"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/emphasis_map_climbs_night.jpg"><img src="screenshots/emphasis_map_climbs_day.jpg" alt="Karoo bar as the Grade Map card shows it: the stretch from 0 to 5 percent painted grey"></picture></td>
  </tr>
</table>

## Threshold colors

Threshold coloring ([Speed, average speed, and cadence](data-fields.md#thresholds)) uses a fixed scale rather than the palettes above, continuous where zones are stepped. In Text mode the scale colors the value instead of the cell, contrast-tuned per theme like the palettes.

Target mode fades from red below the target through neutral to green above it, and the neutral matches the cell background, so an at-target field blends into its neighbors. Range mode is green inside the range and red outside, with orange warning bands at both ends:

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

---

The borrowed palettes come from where their makers show them: Karoo from the zone editor on a Karoo 3 (December 2026), Wahoo from [Wahoo's guide to zones](https://support.wahoofitness.com/hc/en-us/articles/14466728076178-HR-Power-and-Pace-zones-Wahoo-app), Wahoo (legacy) from the ELEMNT app as shown in a [TrainerRoad forum post](https://www.trainerroad.com/forum/t/wahoo-elemnt-bolt-v2-color/59095/168), and Zwift and Intervals.icu from [zwift.com](https://www.zwift.com/) and [intervals.icu](https://intervals.icu/). Barberfish and HSLuv are built rather than borrowed, as [how the colors are tuned](color-tuning.md#three-palettes-built-from-scratch) describes.
