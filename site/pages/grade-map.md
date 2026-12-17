# Grade map

The grade map colors your route by grade: it draws its own wide line over the Karoo's, with chevrons for direction. The profile tells you how long a climb lasts; the map tells you where it starts: behind the next corner, or halfway up the hairpins.

<table>
  <tr>
    <td align="center">The Karoo's own line on the <a href="https://climbfinder.com/en/climbs/coll-de-la-garga-riu-de-xalo">Coll de la Garga</a>, blue for a detected climb</td>
    <td align="center">The same switchbacks with the grade map on</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_map_off_night.jpg"><img src="screenshots/grade_map_off_day.jpg" alt="Karoo map page with the route drawn as a thin blue line with small direction chevrons up a series of switchbacks"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/grade_map_on_night.jpg"><img src="screenshots/grade_map_on_day.jpg" alt="The same map with the route drawn as a wide line colored green, yellow, orange, and red by grade, with yellow direction chevrons on top"></picture></td>
  </tr>
</table>

Turn it on in the Grade Map card under Map in the Barberfish app. It draws on every route the Karoo navigates: a loaded route, a breadcrumb, and navigation to a pin or POI. Off the route, the grade map also draws the way back to it: in the map's rerouting red, or colored by grade with [Offline maps](offline-maps.md#the-way-back-to-the-route) on.

## Reading the grade map

Each stretch of route takes the color of its grade, so the road ahead reads before you ride it. On the Molenberg below, the climb eases to green 200 m past the rider.

<picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/hud_sparkline_night.jpg"><img src="screenshots/hud_sparkline_day.jpg" alt="Map page on the Molenberg, the route orange under the rider, yellow past the next crossing and green beyond" width="320"></picture>

The colors come from the [grade palette](color-palettes.md#grade-palettes) the Grade field and the Profile use, so a color means the same grade on all three. Road gentler than the [Emphasis](color-palettes.md#emphasis) handles is still drawn, in a neutral: the flat band's muted green on Barberfish, grey on the other palettes. Left to the Karoo's own line it would be ambiguous, since that line is yellow and so is a moderate climb in nearly every palette. On a palette that [does not color descents](color-palettes.md#grade-palettes), descents draw in the neutral too.

The colors are for the direction you are about to ride. Karoo's Climber marks a detected climb in blue whichever way you ride it; on an out-and-back, the grade map shows a climb you descend on the way out in descent colors, and switches it to climb colors once it drops out of view, before you come back to it. Road already ridden keeps its colors but loses its chevrons.

## Settings

The map shares its palette, Emphasis and [Simplification](algorithms.md#simplification) with the Profile field, and keeps them in step as you change them there. Set Tuning to Independent to tune the map on its own.

The Karoo's line carries its own chevrons, and the grade map's line can only go over them, never under ([drawing on the map](map-drawing.md)). So the grade map's line either covers them and draws its own chevrons, or matches the Karoo's line and lets its chevrons show either side. Width picks which, and Chevron spacing places the grade map's own:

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

| Setting | Effect |
| --- | --- |
| Width | Narrow matches the Karoo's line and keeps its chevrons. Medium covers most of them and draws its own, Wide covers them fully. Zoomed far out, Medium and Wide draw as Narrow. |
| Chevron spacing | Bunch chevrons on the steepest road (Gradient), where the gradient shifts (Changes), or in between (Balanced). |

When a route starts, and after a zoom on a long one, the Karoo's line can show through for a second or two while the grade map draws its own.
