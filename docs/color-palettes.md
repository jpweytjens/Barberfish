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

| Palette    | Grade bands                            | Descents | Flat band  |
| ---------- | -------------------------------------- | -------- | ---------- |
| Karoo      | ![](palettes/palette-grade-karoo.svg)  |          | from 0     |
| Barberfish | ![](palettes/palette-grade-barberfish.svg) | colored | spans zero |
| Turbo      | ![](palettes/palette-grade-turbo.svg)  | colored  | from 0     |
| Wahoo      | ![](palettes/palette-grade-wahoo.svg)  |          | from 0     |
| Garmin     | ![](palettes/palette-grade-garmin.svg) |          | from 0     |
| HSLuv      | ![](palettes/palette-grade-hsluv.svg)  |          | from 0     |
| Zwift      | ![](palettes/palette-grade-zwift.svg)  |          | from 0     |

Barberfish and Turbo color descents; the other palettes stop
at flat. On those a descent takes no color anywhere: the Grade field shows
its value plain, the elevation profile leaves the stretch unfilled, and the
[grade map](grade-map.md#shared-climbing-settings) draws it in its neutral, the same as
flat road. The two columns also set what [Emphasis](algorithms.md#emphasis)
can reach: a descent handle only where descents are colored, and a stop that
colors the flat band only where it spans zero.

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
