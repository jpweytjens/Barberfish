<!-- The site's home page below the hero. prepare.py adds the hero and adapts the Markdown. -->

## Highlights

- A 3- or 4-column HUD [groups any fields side by side](hud.md), with zone coloring, smoothing, and formatting set per slot.
- With a route loaded, the [elevation profile](elevation-profile.md) shows the terrain ahead or, in Climbs mode, [frames each climb foot to summit](gallery.md#climbs-mode).
- [Overview](elevation-profile.md#the-overview-field) draws the whole route with a dot for where you are, and Ride Remaining stacks the distance and climbing left.
- The grade map [colors the route on the map page by grade](grade-map.md), with direction chevrons on top. It is in beta.
- Grade is [fitted to the road rather than the clock](algorithms.md#grade): steady at any speed, and unmoved by a stop, a pause at a light, or barometer drift while you wait.
- Zone and grade coloring as colored text or a filled cell, with [palettes from other bike computers and training apps](color-palettes.md).
- [Threshold coloring](data-fields.md#thresholds) for speed, average speed, and cadence, against a fixed target, a min/max range, or your own running average.

The [gallery](gallery.md) shows more of Barberfish on the Karoo.

## Data fields

39 fields, from power and heart rate to navigation, ETA, and daylight. The [data fields](data-fields.md) page shows what Barberfish adds to them.

![Every Barberfish field, rendered as it appears in the Karoo field picker](screenshots/all_fields.png)

## Color palettes

The Barberfish grade palette colors descents as well as climbs, where most palettes stop at flat, in [even perceptual steps](color-palettes.md#perceptually-uniform-palettes). The [palettes page](color-palettes.md) has the full set, including palettes matching other bike computers and training apps, each kept legible in both themes.

![Barberfish grade palette in both themes and fill mode](palettes/palette-grade-barberfish.svg)

## Configuration

Every field is set up in the Barberfish app on your Karoo, with live previews. Changes apply mid-ride. [Getting started](getting-started/index.md) shows the preview at work.

## Compatibility

Tested back to firmware 1.618.2377.20 on Karoo 3 and 1.613.2351.12 on Karoo 2. Newer firmware is expected to keep working unless Hammerhead introduces breaking changes to the extension SDK.

Theme, units, and zones follow your Karoo automatically; Karoo's Data Field Design settings do not. [Match Barberfish to your Karoo](matching-karoo.md) shows how to mirror them.

Barberfish asks for one permission, and only if you turn on Offline maps in the Karoo files section: access to photos and media, which is where the Karoo stores its offline maps. Barberfish reads the maps there to [follow the road](grade-map.md#following-the-road) through bends and, off the route, to grade the [way back](grade-map.md#the-way-back-to-the-route) on the grade map and show its terrain on the [Profile](elevation-profile.md#rerouting).

Barberfish keeps a [debug log](debug-log.md) on your Karoo to help fix bugs. It is on by default and never leaves the Karoo unless you export it; turning it off deletes it.
