# Debug log

The debug log lets a bug from Saturday's ride be traced on Sunday, without waiting for it to happen again. Barberfish writes it as you ride and keeps it on the Karoo. It goes nowhere unless you export it.

## What the log holds

The log follows what Barberfish did and when: the settings it ran with, which fields had data, what the grade map drew, and any crash. It also notes the Barberfish, Android and Karoo versions, and the Karoo's language, theme, units and number of zones, because some bugs only show up in one combination.

Barberfish logs only a route's length, how many climbs and POIs it has, which stretches it repeats, and how far along it you were. Your location, weight, FTP and heart rate stay out, and so do the names of places, routes and ride profiles.

## Exporting the log

The log holds up to 4 MB, and new lines push out the oldest, so export it soon after you notice a problem.

### 1. Scan the code

Connect the Karoo to the same Wi-Fi network as your phone. In the Barberfish app, expand Report a bug and scan the code with your phone. The log's page opens in the browser.

<p align="center"><img src="screenshots/debug_export_code_day.jpg" width="320" alt="The export section on the Karoo: a QR code with the Barberfish logo in the middle, and the address it opens below it"></p>

This one opens the page you are reading. The code on your Karoo opens your log.

### 2. Report the bug

Tap Download log, then Report a bug. A bug report opens on GitHub with your Barberfish version filled in. Add the downloaded log to it.

<p align="center"><img src="screenshots/debug_export_page.jpg" width="320" alt="The export page on a phone: the versions the log was written with, its time span, size and problems, Download log and View log buttons, a Report a bug button, the latest problems and a count per component"></p>

[GitHub issues](https://github.com/jpweytjens/barberfish/issues) are public, and so is a log you attach to one. View log shows you what is in it first.

## Turning it off

The log is on by default. The Debug log switch under Report a bug turns it off, and deletes what was logged so far.
