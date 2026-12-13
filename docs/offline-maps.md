# Offline maps

The Karoo navigates with offline maps it downloads per region. With the
Offline maps switch on in the Karoo files section, Barberfish reads the
same maps for two things: the [grade map](grade-map.md) follows the road
through bends, and the line back to a route you left gets its terrain, on
the grade map and on the [Profile](elevation-profile.md#rerouting). The
switch is off by default.

## Following the road

The route line the Karoo hands to an extension has a point every 40 m or so, joined by straight lines. In a hairpin those straight lines cut the corner, so the band leaves the road the map shows and, at the Narrow width, leaves the Karoo's own line with it. With Offline maps on, the band is drawn along the road itself, and its chevrons sit on it.

The road comes from the offline maps on the Karoo, the same ones it navigates with, and is looked up on the device. The band starts on the straight lines and moves onto the road a few seconds later, first around you and then along the rest of the route. Where no offline map is downloaded, or the route leaves the roads the map knows, the band keeps its straight lines for that stretch. Colors, grades and distances are the same either way.

## The way back to the route

Off the route, the Karoo draws a line back to it but gives no heights
for it. The offline maps hold them, so with the switch on that line is
colored by grade on the [grade map](grade-map.md#the-way-back-to-the-route)
and shows its climbs on the [Profile](elevation-profile.md#rerouting),
until you rejoin. The heights come in steps of 2 m, so a short line can
change color coarsely.

## Access to photos and media

Turning the switch on makes Android ask for access to photos and media. That is the name Android gives to the shared storage where the Karoo keeps its offline maps; Barberfish reads the maps there and nothing else. If you decline, the switch goes back to off. If you decline for good, it stays on and the section says where to allow access in the Karoo's app settings.

Barberfish only reads the maps: it stores nothing there and changes
nothing, and nothing it reads leaves the Karoo.
