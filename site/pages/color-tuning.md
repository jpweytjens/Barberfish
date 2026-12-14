# Color tuning

Every palette is tuned for one job: telling neighboring grades and zones apart at a glance, at speed, on either Karoo theme. Three palettes are built from scratch, and Text and Fill mode keep the borrowed ones legible without changing their look. [Color palettes](color-palettes.md) shows every palette.

## Three palettes built from scratch

What matters at speed is that neighboring bands look different: 8 and 11 per cent told apart by color before the number is read. Hue alone does that poorly. On a small patch, in a short glance, in sunlight or for a color-blind rider, two colors of the same lightness blur together, while a step in lightness survives all four. The surest palette changes lightness as well as hue at every edge, by about the same amount each time:

<picture><source media="(prefers-color-scheme: dark)" srcset="figures/band_lightness_night.svg"><img src="figures/band_lightness_day.svg" alt="The lightness of every grade band, band by band with 0 the flat band, for four palettes on a scale from 0 to 100. Barberfish rises in even steps from navy at 33 to yellow at 89, then falls in even steps to purple at 31. Karoo steps unevenly, its red and purple nearly level. Garmin peaks at yellow and falls in shrinking steps. HSLuv is a flat line at 62."></picture>

Barberfish does, rising from navy on the steepest descents to yellow at 5 per cent and falling to purple above 20. Karoo's steps are uneven, and its two steepest bands sit at nearly the same lightness. HSLuv holds one lightness throughout, for a reason of its own below.

Barberfish starts from the Karoo's own grade colors: green, yellow, orange and red, then purple above 20 per cent. That is a hazard scale, the family of the [air quality index](https://www.airnow.gov/aqi/aqi-basics/) and weather radar, where purple means past the top. Barberfish keeps those colors in that order, evens out their lightness, and mutes the flat band, so color builds only as the road tilts.

The Karoo's scale stops at flat, so Barberfish adds blues for descents, from the cool end of [Peter Kovesi's](https://colorcet.com/) rainbow color maps, which are built so every step looks as large as the last. They deepen to navy on the steepest descents. Blue against the warm climbs also stays apart for riders with the most common color blindness, where green and red merge.

The band edges come from how people ride, not from round numbers. The [GoldenCheetah OpenData](https://osf.io/6hfpz/) rides, outdoor rides from over 6,500 riders, show how much time is spent at each grade. Cutting bands at equal shares of that time would crowd them all between 2 and 6 per cent, where most climbing happens, and leave nothing for the steep road the colors are for. Instead each edge is about four times rarer than the one before: 5, 8 and 11 per cent going up, -6 and -10 going down. The 14 and 20 per cent edges lie past where the rides say much, and mark the walls.

Turbo is [Google's rainbow colormap](https://research.google/blog/turbo-an-improved-rainbow-colormap-for-visualization/), cut into ten bands: deep blue on the steepest descents, lime on the flat, red from 15 per cent. Like Barberfish it rises in lightness to its brightest band and falls away on both sides. It has the most distinct hues of the three, and it is the other palette with a descent side.

HSLuv, built in the [HSLuv](https://www.hsluv.org/) color space, holds every band at one lightness and changes only the hue, from a cool grey through teal and green to reddish pink. That middle lightness reads on black and on white alike, which makes it the one palette that looks the same in Text and Fill, day and night. It has seven climb bands, spaced like Garmin's climb categories, and no descent side.

## Text mode

In Text mode a borrowed palette can look lighter or darker than on the device it came from. Some brand colors were never meant to be read as text: the navy Z2 of Wahoo (legacy) nearly disappears on the dark ride screen, and colors made for dark backgrounds, yellows, light greens and pale greys, wash out on the light one. Text mode shifts each of those just far enough to read as large bold text on the current theme, and keeps its hue, so the palette still looks like the brand it came from:

<table>
  <tr>
    <th></th>
    <td align="center">Dark</td>
    <td align="center">Light</td>
  </tr>
  <tr>
    <th>Designed</th>
    <td align="center"><img src="palettes/text-tuning-wahoo-legacy-dark-designed.svg" alt="Wahoo (legacy) power zones as text on black, as designed: the navy Z2 barely visible"></td>
    <td align="center"><img src="palettes/text-tuning-wahoo-legacy-light-designed.svg" alt="Wahoo (legacy) power zones as text on white, as designed: the pale Z1 and the yellow Z5 washed out"></td>
  </tr>
  <tr>
    <th>Tuned</th>
    <td align="center"><img src="palettes/text-tuning-wahoo-legacy-dark-tuned.svg" alt="The same zones tuned for black: Z2 a lighter blue and Z7 a lighter red"></td>
    <td align="center"><img src="palettes/text-tuning-wahoo-legacy-light-tuned.svg" alt="The same zones tuned for white: Z1 grey, Z4 a deeper green and Z5 olive"></td>
  </tr>
</table>

Contrast is measured with [APCA](https://apcacontrast.com/), and lightness is shifted in [HSLuv](https://www.hsluv.org/), so the hue holds. Two shades that differ only in darkness can land on the same color: the steepest two bands of the Wahoo and Garmin grade palettes read as one in Text mode. Fill mode keeps them apart.

## Fill mode

Fill mode keeps every brand color exactly as designed, since the color fills the cell instead of forming the text. The value on top is black or white, whichever reads better on that fill: white on Turbo's deep crimson, black on its lime.
