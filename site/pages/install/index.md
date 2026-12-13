# Install

From the download to a first Barberfish field on a ride page, in about ten minutes.

## 1. Put Barberfish on your Karoo

=== "Karoo 3"

    The Karoo installs Barberfish from a link you share from your phone. You need the Hammerhead Companion app on the phone, paired with the Karoo, and the Karoo on Wi-Fi.

    1. On your phone, long-press this link: [barberfish.apk](https://github.com/jpweytjens/barberfish/releases/latest/download/barberfish.apk).
    2. Choose Share, then the Hammerhead Companion app. The app shows Transferring.
    3. On the Karoo, tap Install.

    Because the Karoo got a link rather than a file, it can update Barberfish itself when a new version comes out. Installing needs Karoo software 1.538.2049 or later; Hammerhead's [sideloading guide](https://support.hammerhead.io/hc/en-us/articles/31576497036827-Companion-App-Sideloading) has the full requirements.

=== "Karoo 2"

    The Karoo 2 installs Barberfish from a computer over its USB cable, with adb, Android's command-line tool for talking to a device.

    1. On the Karoo, open Settings, then About, and tap Build number until it says you are a developer. Go back, open Developer options and turn on USB debugging.
    2. On the computer, download Google's [Platform-Tools](https://developer.android.com/tools/releases/platform-tools) and unzip it. The folder holds adb.
    3. Download [barberfish.apk](https://github.com/jpweytjens/barberfish/releases/latest/download/barberfish.apk) to the computer and connect the Karoo with its USB cable.
    4. Open a terminal in the Platform-Tools folder and run `./adb devices` (`adb.exe devices` on Windows). Allow the computer when the Karoo asks.
    5. Run `./adb install -r ~/Downloads/barberfish.apk`, with the path to your download. The terminal answers Success.

    To update, download the new APK and repeat step 5. [DC Rainmaker's guide](https://www.dcrainmaker.com/2021/02/how-to-sideload-android-apps-on-your-hammerhead-karoo-1-karoo-2.html) walks through the same steps with photos.

{beta}
## 2. Add a field to a data page

Add Barberfish fields to a data page like any native field, [from your profile](https://support.hammerhead.io/hc/en-us/articles/25601814671259-Karoo-OS-Customising-Profiles): they are listed under Extensions.

![Every Barberfish field, rendered as it appears in the Karoo field picker](../screenshots/all_fields.png)

## 3. Set it up

Every field is set up in the Barberfish app on your Karoo, with live previews. Changes apply mid-ride.

<div class="shots shots-2">
<figure><img src="../screenshots/config.jpg" alt="Main Barberfish config screen with its sections folded"><figcaption>Open Barberfish from the Karoo's apps: one section per kind of setting</figcaption></figure>
<figure><img src="../screenshots/hud_config.jpg" alt="HUD config: the preview follows the column count and the elevation profile switch"><figcaption>The preview follows every tap: four columns, the profile off and on, back to three</figcaption></figure>
</div>

## 4. Match your Karoo

Theme, units, and zones follow your Karoo automatically; two Data Field Design settings do not. [Match Barberfish to your Karoo](../matching-karoo.md) shows how to mirror them.
