# Algorithms

Barberfish's fields run on documented algorithms, so what they show is something you can predict. Three carry most of the weight: the fit behind the Grade field, the simplification behind the elevation profile and the grade map, and the speed estimate behind ETA.

## Grade

Grade is the slope of a [least squares](https://en.wikipedia.org/wiki/Ordinary_least_squares) line fitted through the last 30 m of road, so it reads the same at any speed and stops moving when you do. An average over the last few seconds would jitter with every pedal stroke when short, and smear the foot and crest of a climb when long. Before the first 30 m it shows "Searching…", and when you stop it holds the last reading in grey rather than going blank.

<table>
  <tr>
    <th></th>
    <td align="center">First 30 m</td>
    <td align="center">Riding</td>
    <td align="center">Stopped</td>
  </tr>
  <tr>
    <th>Grade</th>
    <td align="center"><img src="screenshots/grade_searching.jpg" alt="Grade data field showing Searching before it has 30 m of road to fit"></td>
    <td align="center"><img src="screenshots/grade_color.jpg" alt="Grade data field in fill mode, orange cell at 13 percent"></td>
    <td align="center"><img src="screenshots/grade_stale.jpg" alt="Grade data field in fill mode holding the last reading in grey when no reliable estimate is available"></td>
  </tr>
</table>

## Simplification

The elevation profile and the grade map color stretches of steady grade, found by dropping the points that barely shape the road. A route's elevation is a list of points a few metres apart, and colored point by point, a rolling road would flicker between colors.

The Paterberg, from the finale of the 2025 Ronde van Vlaanderen, at three levels:

<img src="figures/simplification.svg" alt="The Paterberg drawn three times, each stretch filled by its grade. Off: every point, each labelled with its triangle's area, and the flat run before the climb flickering between blue and green. Mild: three points dropped, marked in red, two of them in the flat run. Max: nine points left, a short descent and a flat stretch, the climb at 5, 26, 5, 14 and 5 percent, and one descent.">

Simplification drops the point that matters least first. Each point forms a triangle with its two neighbours, and the triangle's area, metres along the road times metres up, measures how far the line would move without that point. The smallest triangle goes, its neighbours are measured again, and this repeats until every triangle left reaches the level's floor: 25 m² at Mild, 60 at Medium, 120 at Max. On the Paterberg, the two flattest wobbles before the climb, at 0 and 1 m², go first, already at Mild. The foot of the climb makes a triangle of 640 m² and survives every level. Triangles also grow as their neighbours go: the summit starts at 67 m² and reaches 1116, so Max keeps it too. This is [Visvalingam–Whyatt](https://en.wikipedia.org/wiki/Visvalingam%E2%80%93Whyatt_algorithm) simplification.

Each stretch left becomes one segment, colored by its average grade. The color shows the trend of the road rather than the number on the Grade field: on rolling terrain, a gentle descent broken by short rises can average uphill while the field reads negative. Lower Simplification narrows that gap, at the cost of a profile that changes color more often. Which grades take a color at all is [Emphasis](color-palettes.md#emphasis).

### Where it runs

The same simplification runs wherever Barberfish draws a route's terrain, with a stopping rule to suit each place:

- The [Profile field and the HUD strip](elevation-profile.md#shaping-the-profile) stop at the level's floor, as above, and so does the terrain of [the way back to the route](grade-map.md#the-way-back-to-the-route).
- The [Overview field](elevation-profile.md#the-overview-field) keeps a fixed number of points instead: 120 at Mild, 50 at Medium, 20 at Max. At the scale of a whole route a floor in m² only removes noise too small to see, while a point count makes a 40 km route and a 200 km one equally coarse.
- The [grade map](grade-map.md) raises the floor as you zoom out, in step with the ground each pixel covers, so the band does not change color every few pixels.

The Overview at Off, Medium and Max:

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

## ETA

ETA divides the distance left by an estimate of your speed. The estimate blends two [exponentially weighted averages](https://en.wikipedia.org/wiki/Exponential_smoothing) of your riding, 30 % of one over the last 5 minutes and 70 % of one over the last hour. Both start at the Prior speed setting, so the arrival time makes sense from the first metre, and your own riding takes over as the ride goes on: one fast descent no longer swings it. The estimate looks back, not ahead. On hilly terrain a descent pulls the arrival time in just before the climb pushes it out again.
