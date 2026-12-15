<div align="center">

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/logo_night.png"><img src="app/src/stable/res/drawable/ic_extension.png" width="120" alt=""></picture>

# Barberfish

[Barberfishes](https://en.wikipedia.org/wiki/Johnrandallia) keep Hammerheads sharp, in [the ocean](https://www.instagram.com/reels/DEGADWAPPEy/) and on your bike.

Native-feeling data fields for the [Hammerhead Karoo](https://www.hammerhead.io/). They sit alongside the native ones, match their look, and quietly add a bit more.

<p>
  <a href="https://barber.fish/install/"><img src="docs/buttons/install.png" height="44" alt="Install guide"></a>
  <a href="https://github.com/jpweytjens/barberfish/releases/latest/download/barberfish.apk">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/buttons/download_night.png">
      <img src="docs/buttons/download_day.png" height="44" alt="Download APK">
    </picture>
  </a>
  <a href="https://barber.fish">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/buttons/site_night.png">
      <img src="docs/buttons/site_day.png" height="44" alt="barber.fish">
    </picture>
  </a>
</p>

[Features](https://barber.fish/features/) · [Data fields](https://barber.fish/data-fields/) · [Gallery](https://barber.fish/gallery/) · [What's new](https://barber.fish/whats-new-5/) · [Betafish beta channel](https://github.com/jpweytjens/Betafish)

<table>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/hud_sparkline_night.jpg"><img src="docs/screenshots/hud_sparkline_day.jpg" alt="Map page with a 3-column HUD, the elevation profile, and the route drawn as a grade-colored band with chevrons up the Molenberg"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/screenshots/barberfish_fields_night.jpg"><img src="docs/screenshots/barberfish_fields_day.jpg" alt="Data page with a 3-column HUD, the elevation profile on a rolling descent, grade, elapsed time, both average speeds, route overview, and ride remaining"></picture></td>
  </tr>
</table>

</div>

## Contributing

Bug reports, feature requests and pull requests are welcome. Extension developers can reuse [`BarberfishView`](app/src/main/kotlin/com/jpweytjens/barberfish/datatype/BarberfishView.kt), which draws fields in the Karoo's own style; the [architecture notes](docs/architecture.md) explain how it fits together.

## License

[Apache License 2.0](LICENSE). The app also packages valhalla-mobile with Valhalla and the libraries compiled into it, NanoHTTPD, QR Code generator, and icons from Material Symbols, each under its own licence; their notices are in [THIRD_PARTY_NOTICES.txt](app/src/main/assets/THIRD_PARTY_NOTICES.txt).

Hammerhead and Karoo are trademarks of SRAM, LLC. Barberfish is an independent project, not made, endorsed or supported by Hammerhead or SRAM. Other product names, such as those behind the color palettes, are trademarks of their owners, who have no part in Barberfish either.
