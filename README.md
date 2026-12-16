<div align="center">

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/logo_night.png"><img src="app/src/stable/res/drawable/ic_extension.png" width="100" alt="Barberfish"></picture>

### Barberfish

*[Barberfishes](https://en.wikipedia.org/wiki/Johnrandallia) keep Hammerheads sharp, in [the ocean](https://www.instagram.com/reels/DEGADWAPPEy/) and on your bike.*

<p><img src="docs/divider.png" width="100%" height="1" alt=""></p>

<div align="justify">

Native-feeling data fields for the Hammerhead Karoo. They sit alongside the native ones, match their look, and quietly add a bit more: zone colors, the climbs ahead, and your route colored by grade. See them in the [gallery](https://barber.fish/gallery/), and [how to install them](https://barber.fish/install/), on barber.fish.

</div>

<p>
  <a href="https://barber.fish"><img src="docs/buttons/site.png" height="34" alt="Visit barber.fish"></a>
  <a href="https://github.com/jpweytjens/barberfish/releases/latest/download/barberfish.apk"><img src="docs/buttons/download.png" height="34" alt="Download APK"></a>
</p>

<table>
  <tr>
    <td align="center"><a href="https://barber.fish/gallery/"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/hud_sparkline_night.jpg"><img src="docs/screenshots/hud_sparkline_day.jpg" width="260" alt="Map page with a 3-column HUD, the elevation profile, and the route drawn as a grade-colored band with chevrons up the Molenberg"></picture></a></td>
    <td align="center"><a href="https://barber.fish/gallery/"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/barberfish_fields_night.jpg"><img src="docs/screenshots/barberfish_fields_day.jpg" width="260" alt="Data page with a 3-column HUD, the elevation profile on a rolling descent, grade, elapsed time, both average speeds, route overview, and ride remaining"></picture></a></td>
  </tr>
</table>

</div>

## Contributing

Bug reports, feature requests and pull requests are welcome. New features reach [Betafish](https://github.com/jpweytjens/Betafish), the beta channel, first. Extension developers can reuse [`BarberfishView`](app/src/main/kotlin/com/jpweytjens/barberfish/datatype/BarberfishView.kt), which draws fields in the Karoo's own style; the [architecture notes](docs/architecture.md) explain how it fits together.

## License

[Apache License 2.0](LICENSE). The app also packages valhalla-mobile with Valhalla and the libraries compiled into it, NanoHTTPD, QR Code generator, and icons from Material Symbols, each under its own license; their notices are in [THIRD_PARTY_NOTICES.txt](app/src/main/assets/THIRD_PARTY_NOTICES.txt).

Hammerhead and Karoo are trademarks of SRAM, LLC. Barberfish is an independent project, not made, endorsed or supported by Hammerhead or SRAM. Other product names, such as those behind the color palettes, are trademarks of their owners, who have no part in Barberfish either.
