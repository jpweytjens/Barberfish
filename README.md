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
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/hud_sparkline_night.jpg"><img src="docs/screenshots/hud_sparkline_day.jpg" alt="Map page with a 3-column HUD, the elevation profile, and the route drawn as a grade-colored band with chevrons up the Molenberg"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/barberfish_fields_night.jpg"><img src="docs/screenshots/barberfish_fields_day.jpg" alt="Data page with 3-column HUD, elevation profile, zone-colored grade, elapsed time, both average speeds, route overview, and ride remaining"></picture></td>
  </tr>
</table>

Setup, every field and the gallery are on [barber.fish](https://barber.fish).

## Installation

On your phone, download the latest [barberfish.apk](https://github.com/jpweytjens/barberfish/releases/latest/download/barberfish.apk) and sideload it: on a Karoo 3 through the Hammerhead companion app, on a Karoo 2 from a computer. [Install](https://barber.fish/install/) walks through it, up to a first Barberfish field on a ride page.

## Compatibility

Tested back to firmware 1.618.2377.20 on Karoo 3 and 1.613.2351.12 on Karoo 2. Barberfish asks for one permission, access to photos and media, and only when you turn on [Offline maps](https://barber.fish/offline-maps/). Its [debug log](https://barber.fish/debug-log/) stays on the Karoo unless you export it.

## Beta builds

New features reach [Betafish](https://github.com/jpweytjens/Betafish), the beta channel, before they ship here. The [changelog](https://barber.fish/changelog/) points to what is coming while a beta is ahead.

## Credits

- [karoo-ext](https://github.com/hammerheadnav/karoo-ext): the official Hammerhead SDK for building Karoo extensions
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

Released under the [Apache License 2.0](LICENSE). The app also packages Valhalla and valhalla-mobile, under the MIT License; their notices are in [THIRD_PARTY_NOTICES.txt](app/src/main/assets/THIRD_PARTY_NOTICES.txt).

Hammerhead and Karoo are trademarks of SRAM, LLC. Barberfish is an independent project, not made, endorsed or supported by Hammerhead or SRAM.
