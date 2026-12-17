# HUD

The HUD puts three or four fields side by side in one cell, with the [elevation profile](elevation-profile.md) as a strip underneath. It is laid out for the map page, where the Karoo gives a single row of data the full width and a good deal of height: the numbers fill the width, and the profile takes the height they would leave empty.

On a data page the rows are shorter and the page has room of its own, so turn the strip off there and place the Profile field as a cell of its own instead.

<table>
  <tr>
    <td align="center">On the map page, with the profile strip below</td>
    <td align="center">On a data page, with Profile as a separate field</td>
  </tr>
  <tr>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_sparkline_night.jpg"><img src="screenshots/hud_sparkline_day.jpg" alt="Map page with a 3-column HUD, the elevation profile strip below it, and the route colored by grade"></picture></td>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/barberfish_fields_night.jpg"><img src="screenshots/barberfish_fields_day.jpg" alt="Data page with a 3-column HUD at the top and the Profile field in the row below it"></picture></td>
  </tr>
</table>

## Slots

A slot holds power, heart rate, speed, cadence, grade, distance, time, or ETA, in the variants each comes in, from 3s Power to Lap Avg HR. Tap a column in the preview to pick its field and set its smoothing, zone coloring, thresholds, and format, the same options as the standalone field ([every field and its options](data-fields.md)), kept per slot. Tap the strip to set the profile's mode and shape.

<picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_config_night.jpg"><img src="screenshots/hud_config_day.jpg" alt="HUD config with a 4-column live preview and the Power column selected, its data field, smoothing, and zone color options below" width="480"></picture>

## A HUD per profile

A gravel bike with a power meter and a mountain bike without one want different HUDs, so each Karoo profile can have its own. Every profile starts on the shared HUD, the one these settings have always set. To change a profile's HUD, pick it under Profile at the top of the HUD settings and switch it from Shared to Custom. It starts as a copy of the shared HUD, and from then on its columns, slots and profile strip are its own. On a ride you get the HUD of the profile you started it in.

<picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/app_hud_profile_night.jpg"><img src="screenshots/app_hud_profile_day.jpg" alt="The HUD settings in the Barberfish app, the Profile picker at the top set to Shared, with 4 profiles found"></picture>

Barberfish learns your profiles as the Karoo selects them, so a fresh install lists none. Swipe once through the profiles on the Karoo home screen and they all appear. A profile switched back to Shared keeps its custom HUD for when it goes back to Custom. A profile deleted on the Karoo stays in the list, since Barberfish never hears that it is gone.

## Missing sensors

A slot whose sensor goes missing, a heart rate strap left at home or a power meter with a flat battery, keeps its column while the Karoo searches for it. Once the Karoo gives up, after about a minute, the column drops and the others widen to fill the cell, their values drawn larger. The Karoo looks for the sensor again from time to time, after a stop for instance, and the column returns while it searches. If every slot is missing its sensor, all of them stay, so the HUD never goes empty.

<table>
  <tr>
    <td align="center">The Karoo searching for the heart rate strap</td>
    <td align="center">A minute later, the HUD without it</td>
  </tr>
  <tr>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_hr_searching_night.jpg"><img src="screenshots/hud_hr_searching_day.jpg" alt="Map page with a 3-column HUD, Searching under HR between speed and 3s power, the elevation profile strip below"></picture></td>
    <td align="center" valign="top"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_hr_hidden_night.jpg"><img src="screenshots/hud_hr_hidden_day.jpg" alt="The same road a little later with a 2-column HUD of speed and 3s power, the heart rate column gone and the values drawn larger"></picture></td>
  </tr>
</table>

## The profile strip

The strip runs in one of three modes. On shows the profile whenever a route is loaded or you are riding to a destination. Climbs keeps it hidden until a climb nears, then [frames that climb foot to summit](#climbs-mode). Off leaves the HUD as numbers only. Tapping the strip cycles 2, 5, 10, or 20 km (or miles) of lookahead for the HUD on screen, so a custom profile keeps its own, and its other settings are those of the Profile field ([shaping the profile](elevation-profile.md#shaping-the-profile)), kept separately. The new distance shows in a pill over the profile for 2 s.

With the strip off, pick HUD (compact): the same HUD in the shorter row the Karoo gives its own fields. The numbers keep their size, and the map gets the room the HUD would leave empty.

<table>
  <tr>
    <th></th>
    <td align="center">HUD</td>
    <td align="center">HUD (compact)</td>
  </tr>
  <tr>
    <th>Strip off</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_strip_off_night.jpg"><img src="screenshots/hud_strip_off_day.jpg" alt="A 3-column HUD with the strip off: speed, HR and 3s power in a 216 px row"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_compact_strip_off_night.jpg"><img src="screenshots/hud_compact_strip_off_day.jpg" alt="The same HUD as HUD (compact): the same numbers in a 192 px row"></picture></td>
  </tr>
</table>

### Climbs mode

Before a climb the strip shows a counter, `Climb 1/2` below for the first of two climbs on the route, and harder climbs are flagged earlier. From the foot it frames the whole climb with your position on it, and it clears at the summit.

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
