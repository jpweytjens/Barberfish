# Drawing on the map

The grade map draws in a layer above the Karoo's own map. Its lines go over the Karoo's line and over that line's chevrons, and nothing lets an extension draw beneath them. The choices behind the grade map's [Width](grade-map.md#settings) follow from that.

The Karoo's chevrons are wider than its line. Drawn exactly as wide as that line, the grade map's line hides its color and the middle of each chevron, while the chevron's ends stick out on both sides: they look drawn on top, but they sit underneath. Narrow accepts this and leaves direction to those ends. Medium covers most of each chevron and Wide all of it, and both draw their own on top.

<p align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="figures/map_layers_night.svg"><img src="figures/map_layers_day.svg" alt="Two stacks of layers, Narrow and Wide, each the map, the Karoo's yellow line with a chevron, the grade map's line, and on top the grade map's own chevrons, none at Narrow. Seen from above, the Narrow line leaves the chevron's wings showing on both sides; the Wide line covers the chevron and draws its own in the same place."></picture></p>

Narrow only sits on the Karoo's line where the grade map's line follows the road. On the straight lines between route points it cuts every hairpin and leaves the Karoo's line, so Narrow pairs with [Offline maps](offline-maps.md#following-the-road).

The grade map's line reaches the map as many short pieces, added a few at a time, so when a route starts, and after a zoom on a long one, the Karoo's line shows through until the last of them lands.
