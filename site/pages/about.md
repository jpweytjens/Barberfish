# About

Off the Galápagos, scalloped hammerheads cruise past the reef and slow down at [cleaning stations](https://www.instagram.com/reels/DEGADWAPPEy/). [Barberfish](https://en.wikipedia.org/wiki/Johnrandallia) come out to meet them and pick them clean. The shark gets a tidy-up, the fish gets lunch, and nobody gets eaten.

Barberfish the extension aims for the same deal with your Karoo. The Karoo does the swimming. Barberfish adds a few data fields and stays out of the way.

## Credits

Barberfish started from Hammerhead's [karoo-ext-template](https://github.com/hammerheadnav/karoo-ext-template). Reading the road data the Karoo already keeps offline was [timklge](https://github.com/timklge)'s idea, in a [forum thread](https://support.hammerhead.io/hc/en-us/community/posts/55384276843163-May-an-extension-read-the-offline-map-store-and-is-there-a-supported-way-to-get-the-road-network-ahead) Andy Basacchi started.

Barberfish matches the Karoo's look with Hammerhead's [Visual Data Field System](https://www.figma.com/design/Adr23SlulPNE2RBu1VI28C/%3CH%3E-Visual-Data-Field-System?node-id=1-64&p=f) design guide. Its elevation profile is an [Edward Tufte](https://www.edwardtufte.com/) sparkline, and its fields follow Jean-luc Doumont's rule for graphs: the data and nothing but the data, with everything else in grey. [awesome-karoo](https://github.com/timklge/awesome-karoo) lists the other Karoo extensions worth a look. Thanks to the riders on [Reddit](https://www.reddit.com/r/Karoo/) and the [Hammerhead forums](https://support.hammerhead.io/hc/en-us/community/topics) for their feedback and ideas.

## Privacy

barber.fish counts visits with [GoatCounter](https://www.goatcounter.com/help/privacy). It sets no cookies and keeps no IP addresses, only totals: which pages were read, which sites sent visitors, and their browser, system, screen width, language and country.

## License

Barberfish is an independent open-source project, released under the [Apache License 2.0](https://github.com/jpweytjens/barberfish/blob/master/LICENSE).

The app packages the software below, each under its own licence. Their notices, and those of the libraries compiled into Valhalla, are in [THIRD_PARTY_NOTICES.txt](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/assets/THIRD_PARTY_NOTICES.txt).

| Software | In Barberfish | Licence |
|---|---|---|
| [karoo-ext](https://github.com/hammerheadnav/karoo-ext) | Hammerhead's SDK for Karoo extensions | Apache 2.0 |
| [Valhalla](https://github.com/valhalla/valhalla), [valhalla-mobile](https://github.com/Rallista/valhalla-mobile) | Follow the road for the grade map | MIT |
| [NanoHTTPD](https://github.com/NanoHttpd/nanohttpd) | Hands the debug log to your phone | BSD 3-Clause |
| [QR Code generator](https://www.nayuki.io/page/qr-code-generator-library) | Draws the QR code for that handover | MIT |
| [Material Symbols](https://github.com/google/material-design-icons) | Some of the icons | Apache 2.0 |

Map data in the screenshots and the road data the grade map follows © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright).

[Hammerhead](https://www.hammerhead.io) and Karoo are trademarks of [SRAM, LLC](https://www.sram.com). Barberfish is not made, endorsed or supported by Hammerhead or SRAM. Other product names, such as those behind the color palettes, are trademarks of their owners, who have no part in Barberfish either. The device around the screenshots is an illustration of a Karoo drawn for this site, not Hammerhead artwork.

