# Color palettes

Every field has a color mode: None, the default, Text, which colors the value, or Fill, which paints the cell and picks black or white for the value on top. Any palette stays legible in both modes on either Karoo theme; [how the colors are tuned](color-tuning.md) explains how.

<table>
  <tr>
    <th></th>
    <td align="center">Text</td>
    <td align="center">Fill</td>
  </tr>
  <tr>
    <th>Color mode</th>
    <td align="center"><img src="screenshots/power_zone_text.jpg" alt="Power field in Text mode, zone-colored orange value on the dark cell background"></td>
    <td align="center"><img src="screenshots/power_zone_fill.jpg" alt="Power field in Fill mode, orange zone-colored cell with auto-picked white value"></td>
  </tr>
</table>

Each palette below is shown in three rows: Text mode on the light theme, Text mode on the dark theme, each with its colors tuned for that background, and Fill mode, which renders the same in either theme.

## Zone palettes

| Palette       | Power zones                          | HR zones                          |
| ------------- | ------------------------------------ | --------------------------------- |
| Karoo         | ![](palettes/palette-power-karoo.svg)     | ![](palettes/palette-hr-karoo.svg)     |
| Barberfish    | ![](palettes/palette-power-barberfish.svg) | ![](palettes/palette-hr-barberfish.svg) |
| Wahoo         | ![](palettes/palette-power-wahoo.svg)     | ![](palettes/palette-hr-wahoo.svg)     |
| Wahoo (legacy)  | ![](palettes/palette-power-wahoo-legacy.svg) | ![](palettes/palette-hr-wahoo-legacy.svg) |
| Zwift         | ![](palettes/palette-power-zwift.svg)     | ![](palettes/palette-hr-zwift.svg)     |
| Intervals.icu | ![](palettes/palette-power-intervals.svg) | ![](palettes/palette-hr-intervals.svg) |
| HSLuv         | ![](palettes/palette-power-hsluv.svg)     | ![](palettes/palette-hr-hsluv.svg)     |

The table shows seven power zones and five HR zones, the Karoo's defaults. A profile
with another number of zones still gets a color for every zone, and
[Zone counts](zone-counts.md) charts each palette from five to nine.

Wahoo is the palette of the Wahoo app. Wahoo (legacy) is the palette of the older
ELEMNT app.

The Barberfish zone palette is its grade gradient sliced the way Karoo's is:
the flat band is Zone 1 and the six climb bands are Zones 2 to 7, with HR taking
the same five-zone subset. [How the colors are tuned](color-tuning.md#perceptually-uniform-palettes) describes how
that gradient is built.

## Grade palettes

| Palette    | Grade bands |
| ---------- | ----------- |
| Karoo | ![](palettes/palette-grade-karoo.svg) |
| Barberfish | ![](palettes/palette-grade-barberfish.svg) |
| Turbo | ![](palettes/palette-grade-turbo.svg) |
| Wahoo | ![](palettes/palette-grade-wahoo.svg) |
| Garmin | ![](palettes/palette-grade-garmin.svg) |
| HSLuv | ![](palettes/palette-grade-hsluv.svg) |
| Zwift | ![](palettes/palette-grade-zwift.svg) |

Barberfish and Turbo color descents; the other palettes stop
at flat. On those a descent takes no color anywhere: the Grade field shows
its value plain, the elevation profile leaves the stretch unfilled, and the
[grade map](grade-map.md#shared-climbing-settings) draws it in its neutral, the same as
flat road. Barberfish's flat band also spans zero, where the others start their
first band at 0. Both differences set what [Emphasis](#emphasis) can reach.

<table>
  <tr>
    <th></th>
    <td align="center">Turbo</td>
    <td align="center">Garmin</td>
  </tr>
  <tr>
    <th>Descent</th>
    <td align="center"><img src="screenshots/palette_turbo_wahoo_profile.jpg" alt="HUD with an elevation profile over a summit, the climb in Turbo's yellows and reds and the descent beyond in blues and purple"></td>
    <td align="center"><img src="screenshots/palette_garmin_intervals_profile.jpg" alt="The same HUD layout in the Garmin palette, the climb colored and the descent beyond the summit left black"></td>
  </tr>
</table>

## Emphasis

Emphasis picks the grades that take a color, so flat road stays quiet and the climbs stand out. It is a handle on the palette bar in the Profile card and the Grade Map card, snapped to the palette's bands: the climb handle colors its band and every steeper one, the descent handle its band and every steeper descent. Parking a handle at the end of the bar turns that side off.

<table>
  <tr>
    <th></th>
    <td align="center">Handles met</td>
    <td align="center">Default</td>
    <td align="center">Karoo palette</td>
  </tr>
  <tr>
    <th>Profile</th>
    <td align="center"><img src="screenshots/emphasis_all.jpg" alt="Barberfish palette bar with both handles at -2 percent, so every band from the flat band up and every descent band is colored"></td>
    <td align="center"><img src="screenshots/emphasis_default.jpg" alt="Barberfish palette bar with the climb handle at 2 percent and the descent handle at -2 percent, the flat band between them an empty outline"></td>
    <td align="center"><img src="screenshots/emphasis_climbs.jpg" alt="Karoo palette bar starting at 0 percent with a single climb handle at 5 percent, the stretch below it an empty outline, and no descent side"></td>
  </tr>
  <tr>
    <th>Grade map</th>
    <td align="center"><img src="screenshots/emphasis_map_all.jpg" alt="The same Barberfish bar as the Grade Map card shows it: every band colored, so no neutral appears"></td>
    <td align="center"><img src="screenshots/emphasis_map_default.jpg" alt="Barberfish bar as the Grade Map card shows it: the flat band between the handles painted in the map's muted green neutral"></td>
    <td align="center"><img src="screenshots/emphasis_map_climbs.jpg" alt="Karoo bar as the Grade Map card shows it: the stretch from 0 to 5 percent painted grey"></td>
  </tr>
</table>

Road the handles leave quiet is the one difference between the rows. The profile leaves it unfilled, an outline over its silhouette; the grade map draws it in [its neutral](grade-map.md#shared-climbing-settings). With the handles met nothing stays quiet, so the first column is the same picture twice.

What a handle can reach follows from the two palette differences above. A descent handle exists only on a palette that colors descents, Barberfish and Turbo. On Barberfish, whose flat band spans zero, the climb handle has one more stop, at the band's lower edge, which colors the flat band too and puts every color of the palette on the road.

## Threshold colors

Threshold coloring ([Speed, average speed, and cadence](data-fields.md#thresholds))
uses a fixed scale rather than the palettes above, continuous where zones are
stepped. Target mode fades from red below the target through neutral to green
above it, and the neutral matches the cell background, so an at-target field
blends into its neighbors. Range mode is green inside the range and red
outside, with orange warning bands at both ends. In Text mode the scale colors
the value instead, contrast-tuned per theme like the palettes.

| Mode                  | Scale                                        |
| --------------------- | -------------------------------------------- |
| Target (30 km/h)      | ![](palettes/threshold-legend-target.svg)    |
| Range (20 to 30 km/h) | ![](palettes/threshold-legend-range.svg)     |

## Where the colors come from

| Palette       | Source                                                                 |
| ------------- | ---------------------------------------------------------------------- |
| Karoo         | The zone editor on a Karoo 3, December 2026                            |
| Wahoo         | [Wahoo's guide to zones in the Wahoo app](https://support.wahoofitness.com/hc/en-us/articles/14466728076178-HR-Power-and-Pace-zones-Wahoo-app) |
| Wahoo (legacy)  | The ELEMNT app's zones, as shown in a [TrainerRoad forum post](https://www.trainerroad.com/forum/t/wahoo-elemnt-bolt-v2-color/59095/168) |
| Zwift         | The zone colors on [zwift.com](https://www.zwift.com/)                 |
| Intervals.icu | The zone colors on [intervals.icu](https://intervals.icu/)             |

Barberfish and HSLuv are built rather than borrowed, as [how the colors are tuned](color-tuning.md#perceptually-uniform-palettes) describes.
