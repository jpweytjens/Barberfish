# Install

From the download to a first Barberfish field on a ride page, in about ten minutes.

## 1. Put Barberfish on your Karoo

=== "Karoo 3"

    Needs the Companion app paired with the Karoo, the Karoo on Wi-Fi, and [Karoo software 1.538.2049](https://shop.sram.com/blogs/change-logs/karoo-software-build-version-1-538-2049) (January 2025) or later. Barberfish is tested back to [1.618.2377.20](https://shop.sram.com/blogs/change-logs/karoo-software-build-version-1-618-2377) (March 2026).

    1. On your phone, long-press [barberfish.apk](https://github.com/jpweytjens/barberfish/releases/latest/download/barberfish.apk) and share it to the Companion app.
    2. On the Karoo, tap Install.

    Hammerhead's [sideloading guide](https://support.hammerhead.io/hc/en-us/articles/31576497036827-Companion-App-Sideloading) covers the Companion side.

    When a new version is out, the Karoo shows a Barberfish notice. Tap Update to open its page in the extension store, and install from there.

    ![A Barberfish notice in the Karoo's notifications: Version 5.0 is available, update in the extension store](../screenshots/update_banner.jpg)

=== "Karoo 2"

    The Karoo 2 installs from a computer over USB, with adb. [DC Rainmaker's guide](https://www.dcrainmaker.com/2021/02/how-to-sideload-android-apps-on-your-hammerhead-karoo-1-karoo-2.html) turns on USB debugging and sets up adb. Barberfish is tested back to Karoo software [1.613.2351.12](https://shop.sram.com/blogs/change-logs/karoo-software-build-version-1-613-2351) (February 2026).

    1. Download [barberfish.apk](https://github.com/jpweytjens/barberfish/releases/latest/download/barberfish.apk) to the computer and connect the Karoo.
    2. Run `adb install -r ~/Downloads/barberfish.apk`, with the path to your download. The terminal answers Success.

    New versions then show up as updates in the Karoo's extension manager.

{beta}
## 2. Add a field to a data page

Barberfish fields go on a data page like any native field, [from your profile](https://support.hammerhead.io/hc/en-us/articles/25601814671259-Karoo-OS-Customising-Profiles). They are listed under Barberfish, at the bottom of the list.

![The Karoo's field picker with the Barberfish category open](../screenshots/add_field_picker.jpg)

## 3. Set it up

Every field is set up in the Barberfish app on your Karoo, with live previews. Changes apply mid-ride.

<div class="shots shots-2">
<figure><picture><source media="(prefers-color-scheme: dark)" srcset="../screenshots/app_config_night.jpg"><img src="../screenshots/app_config_day.jpg" alt="Main Barberfish config screen under its yellow header, with its sections folded"></picture><figcaption>Open Barberfish from the Karoo's apps: one section per kind of setting</figcaption></figure>
<figure><picture><source media="(prefers-color-scheme: dark)" srcset="../screenshots/hud_config_night.jpg"><img src="../screenshots/hud_config_day.jpg" alt="HUD config: the preview follows the column count and the elevation profile switch"></picture><figcaption>The preview follows every tap: four columns, the profile off and on, back to three</figcaption></figure>
</div>

## 4. Match your Karoo

Theme, units and zones follow your Karoo. Two Data Field Design settings do not: [Match Barberfish to your Karoo](../matching-karoo.md) sets them.
