# How the colors are tuned

Why the palettes look the way they do: how three of them are built for reading at speed, and how Text and Fill mode keep any palette legible on either Karoo theme. [Color palettes](color-palettes.md) shows every palette.

## Perceptually uniform palettes

A grade palette is read at a glance, at speed, and what matters is that neighbouring bands look different: 8 and 11 per cent told apart by color before the number is read. Palettes made for a phone or a website often stack their steepest bands as ever darker reds, and two darks side by side read as one. Perceptual color spaces measure color by how it looks rather than how a screen mixes it, so equal steps in grade can get equally visible steps in color. Three of the [palettes](color-palettes.md) use that idea.

HSLuv, built in the [HSLuv](https://www.hsluv.org/) space and the strictest of the four, steps its brightness evenly from a cool grey through green to reddish pink over seven climb bands spaced like Garmin's categories, with no descent side. Made to read on either theme, it is the one palette that renders the same in Text and Fill, day and night. As a zone palette it spreads its hues evenly over the zones a profile has, so its five HR zones and seven power zones share only their two ends.

Turbo is [Google's rainbow colormap](https://research.google/blog/turbo-an-improved-rainbow-colormap-for-visualization/), tuned so no two steps blur: ten bands from deep blue at -9 per cent through green on the flat to red at 15 and beyond, close to Garmin's climb progression with a descent side added.

Barberfish, the house palette, runs the hazard scale riders already read, green, yellow, orange and red to a dark purple above 20 per cent, in steps that are even in HSLuv. Its flat band is muted, so color builds only as the road tilts, and its descents turn blue at -2, -6 and -10 per cent, deepening to navy after [Peter Kovesi's](https://colorcet.com/) perceptual rainbows. Those descent thresholds mirror the climb side by time rather than by number: in the [GoldenCheetah OpenData](https://osf.io/6hfpz/) rides, -10 per cent takes the same share of downhill time as +8 does of uphill. It is not a true perceptual map. It borrows perceptual spacing where that sharpens a scale that still reads as cycling.

## Text mode: auto contrast-tuning

Some brand colors were never meant to be read as text: the navy Z2 of Wahoo (legacy) is
nearly invisible on the dark ride screen, and colors made for dark
backgrounds (yellows, light greens, pale grays) wash out in light mode.
Barberfish shifts each affected color's lightness just far enough to pass as
large bold text on the current theme and keeps the hue, so the palette still
looks like the brand it came from. This contrast tuning is done per theme,
with contrast measured by [APCA](https://apcacontrast.com/) and lightness
shifted in [HSLuv](https://www.hsluv.org/).

One limitation: two shades that differ only in darkness can land on the
same adjusted color. The steepest two bands of the Wahoo and Garmin grade
palettes read as one in Text mode; Fill mode keeps them apart.

## Fill mode: auto-picked text color

Fill mode keeps every brand color exactly as designed, since the color fills
the cell instead of forming the text. The value drawn on top picks black or
white per cell, whichever reads better against that specific fill: white on
Turbo's deep crimson, black on its lime.
