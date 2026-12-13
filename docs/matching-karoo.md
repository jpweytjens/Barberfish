# Match Barberfish to your Karoo

Barberfish fields are built to sit beside the native ones without looking
out of place. Most of that happens on its own: the fields follow your
Karoo's light or dark theme, render in your metric or imperial units, and
color zones using the power and heart rate zones from your Karoo profile.
The Barberfish app follows the units too, down to the labels on its
settings:

<table>
  <tr>
    <td align="center">Metric</td>
    <td align="center">Imperial</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_controls_night.jpg"><img src="screenshots/threshold_controls_day.jpg" alt="Speed threshold settings with the target in km/h"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/threshold_controls_imperial_night.jpg"><img src="screenshots/threshold_controls_imperial_day.jpg" alt="The same settings with the target in mph"></picture></td>
  </tr>
</table>

One group of settings cannot follow along. Karoo's Data Field Design
settings are not visible to extensions, so Barberfish keeps its own copy
of the two that shape how a field renders: Data Icons and Label Size.
Until they are mirrored, Barberfish fields can show icons the native
fields hide, or labels at a different size.

## Mirror the Data Field Design settings

1. On the Karoo, open the Data Field Design settings and note your choices
   for Data Icons and Label Size.
2. Open the Barberfish app, expand its Data Field Design section, and set
   DATA ICONS and LABEL SIZE to the same values.

<img src="screenshots/design_karoo.jpg" alt="Karoo Data Field Design settings with Data Icons on and Label Size small">

Changes apply immediately, including mid-ride. Karoo's other Data Field
Design settings need no mirroring: they change the size and framing of the
cells themselves, which Barberfish adapts to automatically.

## What the two settings change

Data Icons hides the icon in each field header. Label Size changes only the
densest pages, with two columns and five rows: Large gives the label more
room and the value a little less, as the native fields do.

<table>
  <tr>
    <td align="center">Icons on, Small labels</td>
    <td align="center">Icons off</td>
    <td align="center">Large labels</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/design_default_night.jpg"><img src="screenshots/design_default_day.jpg" alt="Avg Speed Moving field with its icon and small label"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/design_icons_off_night.jpg"><img src="screenshots/design_icons_off_day.jpg" alt="The same field without its icon"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/design_label_large_night.jpg"><img src="screenshots/design_label_large_day.jpg" alt="The same field with a larger label and a smaller value"></picture></td>
  </tr>
</table>
