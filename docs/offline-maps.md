# Offline maps

With the Offline maps switch on, Barberfish reads the offline maps the Karoo navigates with, for two things: the [grade map](grade-map.md) follows the road through bends, and the line back to a route you left gets its terrain, on the grade map and on the [Profile](elevation-profile.md#rerouting). The switch is in the Karoo files section of the Barberfish app, and is off by default.

## Access to photos and media

Turning the switch on makes Android ask for access to photos and media. That is Android's name for the shared storage where the Karoo keeps its offline maps, and Barberfish reads the maps there and nothing else. It stores nothing there and changes nothing, and nothing it reads leaves the Karoo.

If you decline, the switch goes back to off, and the next tap asks again. If you decline and tell Android not to ask again, the switch stays on and the line under it says so: allow storage access for Barberfish in the Karoo's app settings, then come back to the section.

## Following the road

With Offline maps on, the grade map's band follows the road through a hairpin instead of cutting across it. The route the Karoo hands to an extension has a point every 40 m or so, joined by straight lines, and in a hairpin those lines leave the road the map shows; at the Narrow width they leave the Karoo's own line too.

The band starts on the straight lines and moves onto the road a few seconds later, first around you and then along the rest of the route. Where no offline map is downloaded, or the route leaves the roads the map knows, that stretch keeps its straight lines. Colors, grades and distances are the same either way.

## The way back to the route

Off the route, the Karoo draws a line back to it but gives no heights for it. The offline maps hold them, so with the switch on that line is colored by grade on the [grade map](grade-map.md#the-way-back-to-the-route) and shows its climbs on the [Profile](elevation-profile.md#rerouting), until you rejoin. The heights come in steps of 2 m, so a short line can change color coarsely.

Without a map for the area, or when the line cannot be matched to the road, the grade map draws the line solid red and the Profile holds your last position on the route.
