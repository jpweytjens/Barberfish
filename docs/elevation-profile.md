# Elevation profile

The elevation profile shows the next 2 to 20 km or miles of your route side on: a strip of terrain colored by grade, with a dot where you are. Where the [grade map](grade-map.md) shows which bend a climb starts at, the profile shows how long it lasts and how high it goes, early enough to shift or eat before its foot.

<img src="screenshots/hud_sparkline.jpg" alt="3-column HUD with the elevation profile strip over the map view">

The profile renders in three places, each with its own settings in the Barberfish app:

- The HUD strip, drawn below the 3- or 4-column [HUD](hud.md). Its mode is Off, Climbs, or On: On shows the profile whenever a route is loaded or you are riding to a destination, and Climbs keeps it hidden until a climb nears, then [frames that climb foot to summit](gallery.md#climbs-mode).
- The Profile field, the same lookahead profile as a standalone data field on any page layout.
- The [Overview field](#the-overview-field), the whole route as a plain outline with your position on it: no grade colors, no climbs or POIs, just how far along you are.

## Reading it

The fill uses the same [gradient palette](color-palettes.md) as the Grade field, so steepness reads as color before the shape registers. The gentlest grades stay uncolored, which keeps flat roads quiet and makes the climbs stand out; how much stays quiet is the [Emphasis](color-palettes.md#emphasis) setting.

<table>
  <tr>
    <th></th>
    <td align="center">Handles met</td>
    <td align="center">Default</td>
  </tr>
  <tr>
    <th>Emphasis</th>
    <td align="center"><img src="screenshots/profile_emphasis_off.jpg" alt="Route-start window with the Emphasis handles met: gentle rises are colored along with the steep sections"></td>
    <td align="center"><img src="screenshots/profile_emphasis_default.jpg" alt="The same window at the default Emphasis: gentle rises stay uncolored so the steep sections stand out"></td>
  </tr>
</table>

Each colored stretch is a simplified segment averaged over its length, so the color reflects the trend of the road rather than the number on the Grade field, and on rolling terrain the two can disagree ([how the coloring works](algorithms.md#simplification)).

Climbs detected by Karoo tint the outline blue, and points of interest on the route appear as markers at their distance down the road.

<table>
  <tr>
    <th></th>
    <td align="center">Off</td>
    <td align="center">On</td>
  </tr>
  <tr>
    <th>POI markers</th>
    <td align="center"><img src="screenshots/profile_pois_off.jpg" alt="Elevation profile without POI markers"></td>
    <td align="center"><img src="screenshots/profile_poi.jpg" alt="The same elevation profile with POI markers at the two climb summits"></td>
  </tr>
</table>

The strip shows a fixed window of road ahead: 2, 5, 10, or 20 km, or miles if your Karoo uses imperial units. Tapping the profile cycles through the four, on the HUD strip and the Profile field alike. The new view shows at once, with its distance in a pill over it for 2 s, in the colour of the position dot.

## The position dot

For most of a ride the dot sits an eighth of the way in from the left and the road scrolls past it, so a short stretch behind you stays in view and the road in front gets the most pixels, with the terrain ahead compressing gently into the distance. Only the ends differ: the dot starts at the left edge with the whole window ahead and slides to its anchor over the first kilometres, and once less than one window of route remains the window pins to the finish and the dot travels on to the right edge.

<table>
  <tr>
    <th></th>
    <td align="center">Start</td>
    <td align="center">Mid-ride</td>
    <td align="center">Finish</td>
  </tr>
  <tr>
    <th>Position dot</th>
    <td align="center"><img src="screenshots/profile_dot_start.jpg" alt="Position dot at the far left edge at the route start"></td>
    <td align="center"><img src="screenshots/profile_dot_anchor.jpg" alt="Position dot anchored about an eighth of the way in mid-ride"></td>
    <td align="center"><img src="screenshots/profile_dot_finish.jpg" alt="Position dot traversing toward the right edge near the route end"></td>
  </tr>
</table>

The dot is yellow while you are on the route, purple when Karoo is routing you to a destination without a planned route, and red when you are off route.

## Rerouting

Leaving the route turns the dot red. Karoo plots a rejoin line back to your route (the red line on the map) but provides no elevation data for it.

With [Offline maps](offline-maps.md) on and a map downloaded for the area, the profile shows the terrain of that line instead: from you to where it lands on the route, with the red dot at your position. A line shorter than the lookahead is fitted to the width of the strip. The view has no POI markers and no climb markers. This works on the HUD strip in On mode and on the Profile field, with or without the [grade map](grade-map.md), and the route's profile returns once you rejoin.

The heights come from the offline maps in steps of 2 m, so a short line can show coarse changes in color. Without a downloaded map, with the switch off, or when the line cannot be matched to the road, the profile holds your last on-route position as before, so the window stays put; once you rejoin, your position is recalculated and the window lands back where you actually are. The HUD strip's Climbs mode is unchanged off the route.

## The Overview field

The Overview field draws the entire route as a single outline with the same position dot: no grade coloring, no scrolling window, just where you are between start and finish. It answers a different question than the profile (how far along am I?) and pairs well with it on a long-ride page.

Its Simplification setting trims the outline to its broad shape, Medium by default.

<table>
  <tr>
    <th>Off</th>
    <td align="center"><img src="screenshots/overview_off.jpg" alt="Overview field at double width with Simplification Off: every point of the route, position dot at 45 percent"></td>
  </tr>
  <tr>
    <th>Medium</th>
    <td align="center"><img src="screenshots/overview_medium.jpg" alt="Overview field at double width with Simplification Medium: the default trim, small wiggles gone, position dot at 45 percent"></td>
  </tr>
  <tr>
    <th>Max</th>
    <td align="center"><img src="screenshots/overview_max.jpg" alt="Overview field at double width with Simplification Max: only the broad shape left, position dot at 45 percent"></td>
  </tr>
</table>

## Shaping the profile

The HUD strip and the Profile field carry the same settings, kept separately per surface. Besides Lookahead and the switches for the climb outline, the POI markers and the header, four of them change how the terrain is drawn:

| Setting | Effect |
| --- | --- |
| Emphasis | Grade at which color starts; gentler grades stay unfilled. What a handle can reach depends on the palette ([Emphasis](color-palettes.md#emphasis)). |
| Simplification | Floor on the smallest bump the profile keeps, from Off to Max ([Simplification](algorithms.md#simplification)). |
| X-warp | Fisheye magnification around the dot, from Off to Max: nearby road gets more pixels, distant road fewer. |
| Y-zoom | Zoom on elevation changes. Close amplifies minor bumps, Wide smooths them out. |

In Climbs mode the window is pinned to the climb rather than your position, so Lookahead and X-warp have no effect there.
