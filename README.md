# Barberfish

[![Release](https://img.shields.io/github/v/release/jpweytjens/barberfish)](https://github.com/jpweytjens/barberfish/releases/latest)
[![Download](https://img.shields.io/badge/download-barberfish.apk-2ea44f?logo=android&logoColor=white)](https://github.com/jpweytjens/barberfish/releases/latest/download/barberfish.apk)
[![Downloads](https://img.shields.io/github/downloads/jpweytjens/barberfish/barberfish.apk)](https://github.com/jpweytjens/barberfish/releases)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue)](LICENSE)

<img src="app/src/stable/res/drawable/ic_extension.png" align="left" width="120" alt="Barberfish">

[Barberfishes](https://en.wikipedia.org/wiki/Johnrandallia) keep Hammerheads sharp, in [the ocean](https://www.instagram.com/reels/DEGADWAPPEy/) and on your bike.
Native-feeling data field enhancements for the [Hammerhead Karoo](https://www.hammerhead.io/).
Barberfish fields sit alongside the native ones, match their look, and quietly add a bit more.

<table>
  <tr>
    <td align="center">Grade map and elevation profile below a 3-column HUD, on the <a href="https://en.wikipedia.org/wiki/Molenberg_(Zwalm)">Molenberg</a></td>
    <td align="center">A full page of Barberfish fields, from the HUD to the route overview</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/hud_sparkline.jpg" alt="Map page with a 3-column HUD, the elevation profile, and the route drawn as a grade-colored band with chevrons up the Molenberg"></td>
    <td align="center"><img src="docs/screenshots/barberfish_fields.jpg" alt="Data page with 3-column HUD, elevation profile, zone-colored grade, elapsed time, both average speeds, route overview, and ride remaining"></td>
  </tr>
</table>

## Highlights

- A 3- or 4-column HUD [groups any fields side by side](docs/hud.md), with zone coloring, smoothing, and formatting set per slot.
- With a route loaded, the [elevation profile](docs/elevation-profile.md) shows the terrain ahead or, in Climbs mode, [frames each climb foot to summit](docs/gallery.md#climbs-mode).
- [Overview](docs/elevation-profile.md#the-overview-field) draws the whole route with a dot for where you are, and Ride Remaining stacks the distance and climbing left.
- The grade map [colors the route on the map page by grade](docs/grade-map.md), with direction chevrons on top. It is in beta.
- Grade is [fitted to the road rather than the clock](docs/algorithms.md#grade): steady at any speed, and unmoved by a stop, a pause at a light, or barometer drift while you wait.
- Zone and grade coloring as colored text or a filled cell, with [palettes from other bike computers and training apps](docs/color-palettes.md).
- [Threshold coloring](docs/data-fields.md#thresholds) for speed, average speed, and cadence, against a fixed target, a min/max range, or your own running average.

The [gallery](docs/gallery.md) shows more of Barberfish on the Karoo. The [documentation index](docs/README.md) lists every guide.

## Data fields

39 fields, from power and heart rate to navigation, ETA, and daylight. The [data fields](docs/data-fields.md) page lists each field's palette, threshold, format, and smoothing options.

![Every Barberfish field, rendered as it appears in the Karoo field picker](docs/screenshots/all_fields.png)

## Color palettes

The Barberfish grade palette colors descents as well as climbs, where most palettes stop at flat, in [even perceptual steps](docs/color-palettes.md#perceptually-uniform-palettes). The [palettes page](docs/color-palettes.md) has the full set, including palettes matching other bike computers and training apps, each kept legible in both themes.

![Barberfish grade palette in both themes and fill mode](docs/palettes/palette-grade-barberfish.svg)

## Configuration

Every field is set up in the Barberfish app on your Karoo, with live previews. Changes apply mid-ride.

<img src="docs/screenshots/hud_config.jpg" alt="HUD config with a 4-column live preview and the Power column selected, its data field, smoothing, and zone color options below" width="480">

## Compatibility

Tested back to firmware 1.618.2377.20 on Karoo 3 and 1.613.2351.12 on Karoo 2. Newer firmware is expected to keep working unless Hammerhead introduces breaking changes to the extension SDK.

Theme, units, and zones follow your Karoo automatically; Karoo's Data Field Design settings do not. [Match Barberfish to your Karoo](docs/matching-karoo.md) shows how to mirror them.

Barberfish asks for one permission, and only if you turn on Offline maps in the Karoo files section: access to photos and media, which is where the Karoo stores its offline maps. Barberfish reads the maps there to [follow the road](docs/grade-map.md#following-the-road) through bends and, off the route, to grade the [way back](docs/grade-map.md#the-way-back-to-the-route) on the grade map and show its terrain on the [Profile](docs/elevation-profile.md#rerouting).

Barberfish keeps a [debug log](docs/debug-log.md) on your Karoo to help fix bugs. It is on by default and never leaves the Karoo unless you export it; turning it off deletes it.

## Installation

1. On your phone, download the latest [barberfish.apk](https://github.com/jpweytjens/barberfish/releases/latest/download/barberfish.apk).
2. Sideload it:
   * Karoo 3: share the downloaded APK to the Hammerhead companion app, following [Hammerhead's sideloading instructions](https://support.hammerhead.io/hc/en-us/articles/31576497036827-Karoo-Extension-Sideloading).
   * Karoo 2: install from a computer following [DC Rainmaker's instructions](https://www.dcrainmaker.com/2021/02/how-to-sideload-android-apps-on-your-hammerhead-karoo-1-karoo-2.html).
3. Add Barberfish fields to a data page like any native field, [from your profile](https://support.hammerhead.io/hc/en-us/articles/25601814671259-Karoo-OS-Customising-Profiles): they are listed under Extensions.

### Beta builds

New features reach [Betafish](https://github.com/jpweytjens/Betafish), the beta channel, before they ship here. Betas are less tested, so expect rough edges. A beta replaces your stable install and carries your settings over, and later betas arrive as regular updates in the Karoo's extension manager.

## Credits

- [karoo-ext](https://github.com/hammerheadnav/karoo-ext): the official Hammerhead SDK for building Karoo extensions
- [karoo-ext-template](https://github.com/hammerheadnav/karoo-ext-template): the Hammerhead template Barberfish started from
- [awesome-karoo](https://github.com/timklge/awesome-karoo): a curated list of Karoo extensions and resources
- [Hammerhead Visual Data Field System](https://www.figma.com/design/Adr23SlulPNE2RBu1VI28C/%3CH%3E-Visual-Data-Field-System?node-id=1-64&p=f): the Figma design guide used to match the native Karoo look and feel
- [Edward Tufte](https://www.edwardtufte.com/): the sparkline behind the elevation profile
- [Valhalla](https://github.com/valhalla/valhalla) and [valhalla-mobile](https://github.com/Rallista/valhalla-mobile): the routing engine that finds the road under a route, for the grade map
- The Karoo community on [Reddit](https://www.reddit.com/r/Karoo/) and the [Hammerhead forums](https://support.hammerhead.io/hc/en-us/community/topics): feedback and suggestions

## Contributing

Bug reports, feature requests and pull requests are welcome on [GitHub](https://github.com/jpweytjens/barberfish), especially on the grade map while it is in beta.

### For extension developers

[`BarberfishView`](app/src/main/kotlin/com/jpweytjens/barberfish/datatype/BarberfishView.kt) and [`BarberfishDataType`](app/src/main/kotlin/com/jpweytjens/barberfish/datatype/BarberfishDataType.kt) reimplement the native Karoo data field look and feel, with variable font sizes and control over the fill color behind the label and icon. The [developer docs](docs/README.md#for-developers) cover the architecture, the SDK findings, and the Karoo 2 quirks.

## License

Released under the [Apache License 2.0](LICENSE). The app also packages valhalla-mobile with Valhalla and the libraries compiled into it, NanoHTTPD, QR Code generator, and icons from Material Symbols, each under its own licence; their notices are in [THIRD_PARTY_NOTICES.txt](app/src/main/assets/THIRD_PARTY_NOTICES.txt).
