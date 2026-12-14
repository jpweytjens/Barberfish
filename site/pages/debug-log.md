# Debug log

Barberfish keeps a debug log on your Karoo, so a bug you saw on a ride can
be traced from that ride, without waiting for it to happen again. The log
stays on the Karoo. Nothing is sent anywhere unless you export it
yourself.

## What the log holds

Contains:

- Barberfish, Android and Karoo versions
- Your Barberfish settings
- Karoo language, theme, units and zone counts
- What Barberfish is doing
- Crashes

Never contains:

- Your location or routes
- Names of places, routes or ride profiles
- Weight, FTP or heart rate

The log holds up to 4 MB and drops its oldest lines to make room, so
export it soon after you notice a problem.

## Turning it off

The log is on by default. Turn off DEBUG LOG in the Report a bug section
of the Barberfish app to stop it, which also deletes the log kept so far.

## Exporting the log

1. Connect the Karoo to Wi-Fi.
2. Open the Barberfish app and expand Report a bug.
3. On a phone on the same Wi-Fi network, scan the code the Karoo shows.

The page that opens shows the versions the log was written with, a
summary of the log, and buttons to view or download it. Its Report a bug
link opens a bug report on GitHub with your Karoo and Barberfish version
filled in; drag the downloaded log into the report.

<p align="center"><img src="screenshots/debug_export_page.jpg" width="320" alt="The export page on a phone: the versions the log was written with, its time span, size and problems, Download log and View log buttons, a Report a bug button, the latest problems and a count per component"></p>

[GitHub issues](https://github.com/jpweytjens/barberfish/issues) are public, so anyone can read a log you attach to one.
Open View log first if you want to check what it holds.
