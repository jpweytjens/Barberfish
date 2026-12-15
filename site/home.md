<!-- The site's home page below the hero. prepare.py adds the hero and adapts the Markdown. -->

## What Barberfish adds

- The [HUD](hud.md) puts three or four fields side by side, each with its own zone coloring, smoothing, and format. Each Karoo profile can have [a HUD of its own](hud.md#a-hud-per-profile), and HUD (compact) leaves more room for the map.
- The [elevation profile](elevation-profile.md) shows climbs and descents ahead, colored by grade. [Climbs mode](gallery.md#climbs-mode) frames each climb from foot to summit.
- [Overview](elevation-profile.md#the-overview-field) marks your position on the whole route's elevation profile. [Ride Remaining](data-fields.md#ride-remaining) shows the distance and climbing left in one field.
- The [grade map](grade-map.md) colors your route by grade, showing where the steep sections are on the map.
- Zones and grade show as colored text or a filled cell, using Barberfish's [tuned palettes](color-palettes.md) or palettes matching other bike computers and training apps.
- Speed, average speed, and cadence use [threshold colors](data-fields.md#thresholds) to show how you compare with a target. Average speed and cadence also support a target range; speed can compare with your average so far.

[What's new in 5.0](whats-new-5.md) shows the latest changes in pictures. The [gallery](gallery.md) shows more of Barberfish on the Karoo, and [Feedback and beta](feedback.md) is where to send ideas and try new features early.

## Data fields

39 fields, from power and heart rate to navigation, ETA, and daylight. The [data fields](data-fields.md) page shows what Barberfish adds to them.

<picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/all_fields_night.png"><img src="screenshots/all_fields_day.png" alt="Every Barberfish field, rendered as it appears in the Karoo field picker"></picture>

## Color palettes

The Barberfish grade palette colors descents as well as climbs, where most palettes stop at flat, in [even perceptual steps](color-tuning.md#three-palettes-built-from-scratch). The [palettes page](color-palettes.md) has the full set, including palettes matching other bike computers and training apps, each kept legible in both themes.

![Barberfish grade palette in both themes and fill mode](palettes/palette-grade-barberfish.svg)

## Configuration

Every field is set up in the Barberfish app on your Karoo, with live previews. Changes apply mid-ride. [Install](install/index.md) shows the preview at work.

## Compatibility

Tested back to firmware [1.618.2377.20](https://shop.sram.com/blogs/change-logs/karoo-software-build-version-1-618-2377) (March 2026) on Karoo 3 and [1.613.2351.12](https://shop.sram.com/blogs/change-logs/karoo-software-build-version-1-613-2351) (February 2026) on Karoo 2.

## Privacy

Barberfish asks for one permission, and only when you turn on [Offline maps](offline-maps.md): access to photos and media, to read the maps the Karoo navigates with. It stores nothing there and changes nothing.

What Barberfish does keep is a [debug log](debug-log.md), on the Karoo, to help fix bugs. It never holds your location or routes, and it leaves the Karoo only when you export it; whether you share it is up to you.
