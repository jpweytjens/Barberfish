# Algorithms

Barberfish's fields run on documented algorithms, so what they show is something you can reason about. Three carry most of the weight: the simplification behind the elevation profile and the grade map, the fit behind the Grade field, and the speed estimate behind ETA. The simplification works on the whole route at once. Grade and ETA are worked out as you ride, from the road already behind you, so like anything worked out that way, each trades how quickly it follows a change against how steady it reads. Every choice is laid out here and in the [source code](https://github.com/jpweytjens/Barberfish), and questions about any of them, or ideas for better ones, are welcome on [GitHub](https://github.com/jpweytjens/Barberfish/issues).

## Simplification

The elevation profile and the grade map color stretches of steady grade, found by dropping the points that barely shape the road. A route's elevation is a list of points a few metres apart, and colored point by point, a rolling road would flicker between colors.

The Paterberg, the last cobbled climb of the Ronde van Vlaanderen, as ridden on a day out in the Flemish Ardennes: its outline with every point's triangle, the foot close up and stretched in height, then the stretches drawn at Off, Mild and Max.

<picture><source media="(prefers-color-scheme: dark)" srcset="figures/simplification_night.svg"><img src="figures/simplification_day.svg" alt="The Paterberg drawn four times. First its outline, every point labelled with its triangle's area in square metres, from 5 to 109. Below it, the foot close up and stretched in height: the 105 square metre triangle where the road turns up is a clear wedge, its neighbours of 29, 24 and 30 thin slivers. Then the stretches filled by grade: Off with all 19 points, Mild with 11, and Max with 7, where the climb reads 11 and 15 percent."></picture>

Simplification drops the point that matters least first. Each point forms a triangle with its two neighbours, and the triangle's area, metres along the road times metres up, measures how far the line would move without that point. The smallest triangle goes, its neighbours are measured again, and this repeats until every triangle left reaches the level's floor: 25 m² at Mild, 60 at Medium, 120 at Max. This is [Visvalingam–Whyatt](https://en.wikipedia.org/wiki/Visvalingam%E2%80%93Whyatt_algorithm) simplification.

On the Paterberg, the first points to go sit in the middle of a steady grade, on both descents and up the climb: the road runs straight through them, so their triangles stay under 25 m², and Mild drops 8 of the 19. The foot, where the road turns up, starts at 105 m² and grows to 1115 as the points around it go. It survives Max, where 7 points are left and the steepest stretch averages 15 per cent instead of 17.

Each stretch left becomes one segment, colored by its average grade, so the colors show the trend of the road rather than the number on the Grade field. Just past the Paterberg's summit, Off draws 3 per cent and then -1; Max merges the two into one stretch of 1 per cent, while the Grade field reads -1 on its second half. Lower Simplification narrows that gap, at the cost of a profile that changes color more often. Which grades take a color at all is [Emphasis](color-palettes.md#emphasis).

### Where it runs

The same simplification runs wherever Barberfish draws a route's terrain, with a stopping rule to suit each place:

- The [Profile field and the HUD strip](elevation-profile.md#shaping-the-profile) stop at the level's floor, as above, and so does the terrain of [the way back to the route](offline-maps.md#the-way-back-to-the-route).
- The [Overview field](elevation-profile.md#the-overview-field) keeps a fixed number of points instead: 120 at Mild, 50 at Medium, 20 at Max. At the scale of a whole route a floor in m² only removes noise too small to see, while a point count makes a 40 km route and a 200 km one equally coarse.
- The [grade map](grade-map.md) raises the floor as you zoom out, in step with the ground each pixel covers, so its line does not change color every few pixels.

The Overview at Off, Medium and Max:

<table>
  <tr>
    <th>Off</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/overview_off_night.jpg"><img src="screenshots/overview_off_day.jpg" alt="Overview field at double width with Simplification Off: every point of the route, position dot at 45 percent"></picture></td>
  </tr>
  <tr>
    <th>Medium</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/overview_medium_night.jpg"><img src="screenshots/overview_medium_day.jpg" alt="Overview field at double width with Simplification Medium: the default trim, small wiggles gone, position dot at 45 percent"></picture></td>
  </tr>
  <tr>
    <th>Max</th>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/overview_max_night.jpg"><img src="screenshots/overview_max_day.jpg" alt="Overview field at double width with Simplification Max: only the broad shape left, position dot at 45 percent"></picture></td>
  </tr>
</table>

## Grade

Grade is the slope of the last 30 m of road, so it reads the same at any speed and stops moving when you do. Like any grade worked out as you ride, it can only use road already behind you, so it trails the road, and the 30 m is where Barberfish settles the trade between catching up and holding steady. Ride from flat onto a climb and Grade shows half the new grade 15 m in, and all of it after 30 m: about 5 s on a climb at 10 km/h, under 2 s at 30 km/h. A shorter stretch would catch up sooner and jump with every cobble; a longer one would smear the foot and the crest of a climb.

The slope is a [least squares](https://en.wikipedia.org/wiki/Ordinary_least_squares) line through every reading in those 30 m, not only the first and the last. Below, 30 m up the steepest part of the Paterberg, as the Karoo recorded it:

<picture><source media="(prefers-color-scheme: dark)" srcset="figures/grade_fit_night.svg"><img src="figures/grade_fit_day.svg" alt="Thirteen elevation samples over 30 m of the Paterberg, rising from 51 to 56 m. A dashed line from the first sample to the last reads 16.9 percent; the least squares line through all thirteen reads 14.6 percent."></picture>

The Karoo records elevation in steps of 0.2 m, and the barometer wanders a few tenths of a metre around the road, so a slope from two readings depends on where those two happen to sit. Here the last one sits 0.6 m above the line, and the two-point slope reads 16.9 per cent where the line through all 13 reads 14.6. Readings come once a second, so a fast descent leaves only a few in the 30 m, which steady the number less.

The line makes the reading steadier, not truer. A grade has no single true value: it depends on how far apart its heights are taken, which is why climb guides disagree on the Paterberg by a point and a half.[^scale]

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

Grade shows "Searching…" until it has 30 m of road, and holds its last reading in grey while you stand still. If the elevation changes during a stop, from barometer drift at a light or a bike carried up a flight of steps, the road before the stop no longer joins the road after it: Grade drops it and stays grey for the next 30 m.

## ETA

ETA divides the distance left by an estimate of your speed. The estimate blends two [exponentially weighted averages](https://en.wikipedia.org/wiki/Exponential_smoothing) of your riding: one that follows the last few minutes, with a 5-minute time constant, and one that follows the last hour, weighted 30 and 70 per cent. Both start at the Prior speed setting, so the arrival time makes sense from the first metre, and your own riding takes over as the ride goes on: one fast descent no longer swings it. The estimate looks back, not ahead. On hilly terrain a descent pulls the arrival time in just before the climb pushes it out again. Barberfish is weighting for Godot: grade optimized duration over terrain, an ETA that looks ahead.

[^scale]: Climb guides list the Paterberg at 11.9 to 13.4 per cent on average and 18.8 to 20.3 at its steepest, each measuring from a different start and at a different spacing. Maps of terrain show the same: Zhang and Montgomery measured how the slopes computed from an elevation map change with the size of its grid, the coarser the grid, the gentler the slopes. W. Zhang and D. R. Montgomery, "[Digital elevation model grid size, landscape representation, and hydrologic simulations](https://doi.org/10.1029/93WR03553)", *Water Resources Research* 30 (1994), 1019–1028.
