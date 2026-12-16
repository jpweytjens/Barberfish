# How a field is drawn

A value has to sit on the same line as the native value beside it, and stay there when the number
gets longer or the Karoo shrinks the cell. Much of the drawing code is there for that. This page is
for anyone changing it. To use it in your own extension, start with
[Building on Barberfish](developers.md).

## From state to view

Every numeric field goes through one function, `barberfishFieldRemoteViews` in
[`BarberfishView`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/BarberfishView.kt). It takes a [`FieldState`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/FieldState.kt), the
alignment, the color mode and a set of sizes, and returns the `RemoteViews` that the Karoo shows.
It reads no streams and no settings.

The settings screens call the same function and turn the result into an image with
[`remoteViewsToBitmap`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/RemoteViewsBitmap.kt), so previews and
fields share one drawing path. The elevation fields draw their own image and share only the header.

```
field_root
├── stream_state_tv    messages such as "Searching…"
├── header_ref         invisible, marks where the space for the value starts
├── field_header       icons and label
└── baseline_box       from header_ref to the bottom of the cell
    ├── spacer
    ├── field_value    the value, as an image
    └── spacer
```

There is one layout for each alignment, because the alignment cannot be set from code on a Karoo 2.

## Keeping the value in place

The value is an image, not text. A `TextView` changes height with its font, so a longer number in a
smaller font would move up or down. [`renderValueBitmap`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/BitmapValue.kt) draws every
value in a cell into an image of the same height, with the digits standing on the bottom edge.
The font can shrink and the digits stay on the same line.

Two equal spacers center that image in `baseline_box`. The Karoo can shrink a cell during a ride,
to make room for a reroute message for instance, without telling the extension. The spacers shrink
with it, and the value stays centered.

The box starts at `header_ref` and not at the visible header. A label can take one line or two, and
the value should not move when it does. The height of `header_ref` is tuned so that the value lines
up with the native fields, which makes it shorter than some headers. Changing it moves every value.

## Choosing a font size

The Karoo suggests a value size for each cell, and that is the largest size Barberfish uses.
[`fontSizeForCell`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/DynamicFontSp.kt) measures the text at that size and shrinks it until
it fits the width. So `239` is drawn at full size, and `1:23:45` may be smaller in the same cell.

The other sizes, such as the header, the icons and the padding, depend on how many columns and rows
the page has. They are all in [`ViewSizeConfig`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/ViewSizeConfig.kt).

Decimals always use a dot, as in the native fields, whatever the language of the Karoo.

## Colors

A `FieldState` says what kind of color a value has, and
[`FieldColors.kt`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/FieldColors.kt) turns that into actual colors when the field is drawn.
Three things decide the result: the rider's palette, the color mode, and day or night mode.

| Color mode | Value | Background |
| --- | --- | --- |
| `TEXT` | The color, in a shade that reads on the page | The page |
| `BACKGROUND` | Black or white, whichever reads better on the color | The color |
| `NONE` | Black by day, white at night | The page |

[`bestTextOnBackground`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/ZoneColoring.kt) makes the choice between black and white. The
[color tuning](color-tuning.md) page explains how contrast is measured.

## Sending updates

[`BarberfishDataType`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/BarberfishDataType.kt) sends the first view as soon as the field opens: an
empty one in the color of the page. The Karoo writes its own text underneath an extension's field,
and this covers it until the first value is ready. For the same reason, a field's background is
never transparent on a ride.

After that it sends at most one view a second, and only when something has changed. The Karoo drops
an update that follows the last one too soon, so `throttleLatest` in
[`Delay.kt`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/Delay.kt) holds the newest value until it can be sent.

## The HUD

A HUD is a row of three or four fields, each drawn by the same function with smaller sizes, and an
optional elevation profile along the bottom. [`HUDDataType`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/HUDDataType.kt) builds it. When a
sensor is not paired its slot is hidden, and the remaining slots become wider and use the sizes for
that number of columns.

The slots end above the profile, so a value is centered in the space it has left.

## Changing a layout

The Karoo draws these layouts in its own process, which allows only some views and methods. Two
mistakes compile without a warning and fail on the device:

- Only the standard `RemoteViews` classes work. `Space`, a plain `View`, `ConstraintLayout` and
  custom views do not, which is why the spacers are empty `TextView`s.
- On a Karoo 2, calling `setGravity`, `setTextAlignment` or `setTranslationY` leaves the cell blank.
  Set these in the XML. The `_neg3` layouts exist for this reason: they are copies with the value
  moved up by 3 dp.

After a change, put the field next to a native one and compare them, on a Karoo 2 as well if you
can. On a Karoo 3, [`walk_layouts.sh`](https://github.com/jpweytjens/barberfish/blob/master/scripts/walk_layouts.sh) takes a screenshot of every page
layout and [`measure_alignment.py`](https://github.com/jpweytjens/barberfish/blob/master/scripts/measure_alignment.py) measures how far apart the
values are. The comment at the top of the first script lists the profile it needs.
