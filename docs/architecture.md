# Barberfish architecture

How a Barberfish data field is drawn, and why it is drawn that way. The reader is an extension author who wants a field that looks native inside the rideapp's RemoteViews constraints.

## The native Karoo field anatomy

Every native Hammerhead data field follows the same visual structure:

```
┌─────────────────────────────┐
│ 🔥 ← Icon   POWER  ← Header │
│                             │
│          239       ← Value  │
└─────────────────────────────┘
```

The Header sits at the top of the cell and contains:
- an optional Icon (tinted teal, or black when the cell has a colored background)
- a Label: short, all-caps, usually one word (POWER, HR, SPEED) but two lines for compound names (AVG SPEED  MOVING)

The Value is the large number below the header. Its font shrinks to fit longer strings, so `00:18` renders smaller than `239`.

Barberfish reimplements this anatomy as `RemoteViews`, in three alignment-specific layouts (`barberfish_field.xml` for right, `barberfish_field_left.xml` for left, `barberfish_field_center.xml` for center), and adds zone coloring, per-string font sizing, and a three- or four-column HUD.

---

## Rendering entry point

All field rendering goes through one function, [`barberfishFieldRemoteViews`](../app/src/main/kotlin/com/jpweytjens/barberfish/datatype/BarberfishView.kt):

```
barberfishFieldRemoteViews(field, alignment, colorMode, sizeConfig, preview, context)
  → RemoteViews (barberfish_field*.xml, selected by alignment + valueTranslationDp)
      ├── stream_state_tv   TextView      (GONE by default; shown for non-Streaming SDK states)
      ├── header_ref        TextView      (invisible 1-line probe; anchors baseline_box)
      ├── field_header      LinearLayout  (icon + label, alignParentTop, may wrap to 2 lines)
      │   ├── field_icon            ImageView
      │   ├── field_icon_secondary  ImageView  (GONE by default)
      │   └── field_label           TextView
      └── baseline_box      LinearLayout  (layout_below=header_ref, alignParentBottom)
          ├── TextView (weight=1)         (top spacer)
          ├── field_value   ImageView     (Bitmap, baseline pinned to bottom edge)
          └── TextView (weight=1)         (bottom spacer)
```

Alignment selects the layout file: `barberfish_field.xml` (right), `barberfish_field_left.xml` (left), `barberfish_field_center.xml` (center). Vertical translation is baked into `*_neg3.xml` variants through `android:translationY` on `field_value`, selected when `valueTranslationDp == -3`. Nothing calls `setGravity()` or `setTranslationY()` at runtime, because both crash on Karoo 2.

The function receives a `FieldState` and a `ViewSizeConfig` and nothing else: no streams, no DataStore, no configuration. Every sizing decision is made by the caller before the call.

Config-screen previews go through the same function. [`remoteViewsToBitmap`](../app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/RemoteViewsBitmap.kt) applies, measures, lays out and draws the `RemoteViews` into a `Bitmap`, which Compose shows with `Image(bitmap.asImageBitmap())`. A preview caller passes the exact cell width in pixels through `ViewSizeConfig.cellWidthPxOverride`, in place of the `dm.widthPixels * colSpan / 60` formula on-device rendering uses.

### Decimal separator

Native Karoo fields render a dot as the decimal separator in every locale, and a comma would clip against the digit-tuned value bitmap (issue #6). So fields format their values with `Locale.ROOT`, which always gives a dot. `makeFieldRemoteViews` still replaces any comma with a dot in a local `valueText` before sizing and drawing, as a guard for a formatter that leaves out the locale.

The guard is safe only because value strings carry no grouping separator (Karoo and Barberfish render `1234 W`, never `1,234`), so the only comma a locale can introduce is the decimal one.

---

## HUD layout

The HUD field uses `barberfish_hud.xml` (3-col) or `barberfish_hud_four.xml` (4-col), a horizontal `LinearLayout` of equal-weight `FrameLayout` slots. `HUDDataType` fills each slot with a call to `barberfishFieldRemoteViews()`, passing a `colSpanOverride` and `textSizeOverride` for the column count (see *Value font sizing* below) in place of the SDK's full-cell `textSize`.

```
barberfish_hud.xml (LinearLayout horizontal)
├── hud_slot_left   FrameLayout  (weight=1)
│   └── barberfishFieldRemoteViews(...)
├── hud_slot_middle FrameLayout  (weight=1)
│   └── barberfishFieldRemoteViews(...)
└── hud_slot_right  FrameLayout  (weight=1)
    └── barberfishFieldRemoteViews(...)
```

The 4-col variant `barberfish_hud_four.xml` has the same shape plus a fourth `hud_slot_fourth` `FrameLayout`.

---

## Data flow

```
DataTypeImpl subclass
  │  emits FieldState every update tick
  ▼
BarberfishDataType.startView()
  │  calls config.toViewSizeConfig() → ViewSizeConfig
  │  calls
  ▼
barberfishFieldRemoteViews(field, alignment, colorMode, sizeConfig, preview, context)
  │  derives ColorConfig from field.color + colorMode
  └─► RemoteViews update emitted to Karoo rideapp
```

For the HUD, `HUDDataType.startView()` computes one `ViewSizeConfig` (with `colSpanOverride=20`) and calls `barberfishFieldRemoteViews()` once per slot.

`FieldState` is the runtime snapshot of one field: primary value string, header label, icon resource, zone color, and color rendering mode. `DataTypeImpl` subclasses emit `FieldState` values; views are pure functions of `FieldState` and configuration.

---

## Following the route

A route reaches Barberfish in one of two navigation states: a loaded route, which also covers a reroute back onto it, or navigation to a dropped pin or POI. The two carry different fields, so every route-dependent surface (the HUD profile, Overview and the grade map) reads the state through one conversion, [`followedRoute()`](../app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/FollowedRoute.kt), which returns a `FollowedRoute`, or null when nothing is navigated. A pin route has no length, direction or rejoin path of its own, so `FollowedRoute` takes its length from the end of the elevation profile and marks it with a non-null `destination`. New route-dependent code reads `FollowedRoute` instead of matching navigation states itself, so a new kind of route reaches every surface at once.

---

## Naming conventions

| Term           | Meaning                                                                    |
| -------------- | -------------------------------------------------------------------------- |
| Field          | The full cell (header + value together)                                    |
| Header         | The top strip inside a field: icon and label                               |
| Icon           | The small glyph at the start of the header                                 |
| Label          | The short all-caps text in the header (1–2 lines)                          |
| Value          | The large primary number displayed below the header                        |
| FieldState     | Runtime data snapshot emitted by a `DataTypeImpl` each tick                |
| ColorConfig    | Derived per-render colors (value text, header text, icon tint, background) |
| ViewSizeConfig | Per-layout sizing constants (see below)                                    |

### ViewSizeConfig

All spacing and sizing constants for one rendering context live in a single [`ViewSizeConfig`](../app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/ViewSizeConfig.kt). `ViewConfig.toViewSizeConfig()` produces it, taking an optional `colSpanOverride` and `textSizeOverride` for callers such as HUD slots that need to replace the SDK-provided grid values.

```
Cell level   paddingH
Header       headerIconSize, headerIconLabelGap, headerFontSize, labelMaxLines, headerMinHeightDp
Value        valueFontSizeBase, wrapThresholdSp, valueBitmapHeightDp, valueTranslationDp
```

Presets:

| Preset                    | Use                                                           |
| ------------------------- | ------------------------------------------------------------- |
| `ViewSizeConfig.STANDARD` | Default values; overridden by `toViewSizeConfig()` at runtime |
| `ViewSizeConfig.HUD_THREE`| HUD 3-column slots (colSpan=20), live and config preview      |
| `ViewSizeConfig.HUD_FOUR` | HUD 4-column slots (colSpan=15), live and config preview      |

---

## Value font sizing

The Karoo SDK provides `ViewConfig.textSize`, the recommended value font size in sp, already adjusted for the cell's column and row span. Barberfish passes it straight to `ViewSizeConfig.valueFontSizeBase`, clamped to a minimum of 20 sp:

```kotlin
valueFontSizeBase = textSizeEff.coerceAtLeast(20)
```

The rideapp calibrates this value for the number of characters that fill the cell at full size. In practice:

- 2-column cells (`colSpan = 30`): `textSize` fits roughly 4 wide characters; `"239"` or `"1234"` sit comfortably, a fifth character would start to clip.
- 1-column cells (`colSpan = 60`): `textSize` is proportionally larger and fits roughly 6–7 characters; time values like `"1:23:45"` or `"23m 45s"` fit at or near full size.

For HUD slots the SDK `textSize` does not apply, since each slot fills only a third or a quarter of the cell. `HUDDataType` selects the preset directly:

| HUD columns | Preset                     | `valueFontSizeBase` |
| ----------- | -------------------------- | ------------------- |
| 3-col       | `ViewSizeConfig.HUD_THREE` | 49 sp               |
| 4-col       | `ViewSizeConfig.HUD_FOUR`  | 36 sp               |

### Dynamic shrinking: `fontSizeForCell`

`valueFontSizeBase` is the ceiling, the size a short value gets. For longer strings, [`fontSizeForCell`](../app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/DynamicFontSp.kt) shrinks the font from exact glyph measurements:

```
fontSizeForCell(text, fontSizeBaseSp, cellWidthPx, density, wrapThresholdSp)
```

1. Measure the text at `fontSizeBaseSp` with the paint it is drawn in: `valuePaint` for values, `headerPaint` in capitals for HUD slot labels.
2. If it fits in `cellWidthPx` → return `fontSizeBaseSp` unchanged.
3. Otherwise → scale proportionally: `floor(fontSizeBaseSp × cellWidthPx / measuredWidth)`.
4. If the scaled result drops below `wrapThresholdSp` → attempt 2-line split at the word boundary
   nearest the midpoint; size so the wider half fits.

### `wrapThresholdSp` per layout

| `colSpan` | Layout context | `wrapThresholdSp` |
| --------- | -------------- | ----------------- |
| 60        | 1-column field | 22                |
| 30        | 2-column field | 18                |
| 20        | HUD 3-col slot | 14                |
| 15        | HUD 4-col slot | 12                |

HUD slots take theirs from the `HUD_THREE` and `HUD_FOUR` presets. Both sit at or above the slot's header size, so a slot label that does not fit wraps before it shrinks.

### End-to-end flow

```
ViewConfig.textSize  (SDK, sp, layout-aware)
  │  HUD 3/4-col slots: the HUD_THREE / HUD_FOUR presets instead (49 / 36 sp)
  ▼
ViewSizeConfig.valueFontSizeBase          ← toViewSizeConfig(), or the HUD preset
ViewSizeConfig.wrapThresholdSp            ← derived from colSpan, or the HUD preset

  ▼ at render time, in makeFieldRemoteViews (BarberfishView.kt)
fontSizeForCell(value, valueFontSizeBase, cellWidthPx, density, wrapThresholdSp)
  └─► sp passed to renderValueBitmap, which draws field_value as a bitmap
```

`makeFieldRemoteViews` is the only caller of `fontSizeForCell` for values. Every sizing
parameter arrives through `ViewSizeConfig`; the view layer makes no sizing decisions of its own.

---

## Value baseline alignment

The visible value baseline has to stay put under three things that move around it: `fontSizeForCell` shrinking the text for a long string, the rideapp resizing cells mid-ride without calling `startView` again (rerouting toast, key-icon toggle), and the visible header wrapping to one or two lines.

### Why Barberfish can't copy native directly

Native renders inside a `ConstraintLayout`, which lets a `wrap_content` value view overflow its constraint region symmetrically. The rideapp's RemoteViews allowlist excludes `ConstraintLayout` and `Space`, so Barberfish works inside `RelativeLayout` → `LinearLayout` → `TextView`/`ImageView`, where `wrap_content` cannot overflow the parent.

### Bitmap-rendered value

`field_value` is an `ImageView` showing a `Bitmap` that [`renderValueBitmap`](../app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/BitmapValue.kt) draws at ride time.

- Constant bitmap height per layout: `bitmap_h_px = 0.74 × valueFontBaseSp × density`. Just enough to hold the visible glyph cap (~0.7 × textSize for the `relative` monospace) plus a small buffer.
- Baseline pinned to the bitmap's bottom edge. Digits have no descenders, so bitmap bottom = visible cap bottom = baseline. When `fontSizeForCell` shrinks the text, the smaller glyphs draw inside the same-size bitmap with the baseline in the same place, so a content shrink never moves the baseline.
- `Bitmap.density = DENSITY_NONE`, so the rideapp draws it at native pixel size with no scaling.

### `header_ref` + `baseline_box` centering

The visible `field_header` may wrap to two lines and is allowed to overflow downward via `clipChildren=false`. So that the centering region keeps the same top either way, an invisible `header_ref` `TextView` (`lines=1`, `minHeight` set programmatically) anchors the top of `baseline_box` through `layout_below="@id/header_ref"`.

`header_ref` is shorter than the drawn header in two-line cells (61 px against 73 px in a 2-col 4-row cell), and that is what puts the value in the right place. Native centres a text box with more empty space above its digits than below them, so its digits sit below the box's centre. The value bitmap is tight to the digits, so centring it in a region that starts at the drawn header would land it about 6 px low. The `headerMinHeightDp` formula is tuned so the bitmap lands on native's pixels instead, which it does in every two-column layout. Treat it as a placement constant, not a header height.

Inside `baseline_box`, two `weight=1` `TextView` spacers frame the `field_value` `ImageView` (`Space` would have been the natural choice but is blocked by the allowlist). The 1:1 weights centre the value between header bottom and cell bottom, as native does, and follow the cell when the rideapp shrinks it, with no `cellHeightPx` plumbing.

### Per-layout vertical translation

Native narrow-cell layouts sit the value a little above centre. Barberfish bakes the same shift into per-variant XML (`barberfish_field_neg3.xml`, `barberfish_field_left_neg3.xml`, `barberfish_field_center_neg3.xml`) through `android:translationY="-3dp"` on the `field_value` `ImageView`. `BarberfishView.layoutRes(alignment, translationDp)` selects the `*_neg3` variant when `valueTranslationDp == -3` and the base XML otherwise. Only two values are in use today (`0 dp` and `-3 dp`), so one extra XML variant per alignment is enough.

The runtime `rv.setFloat(R.id.field_value, "setTranslationY", ...)` path is not used: on Karoo 2 `setTranslationY` is not `@RemotableViewMethod` and throws `ActionException` over RemoteViews IPC. An XML attribute is applied by `LayoutInflater` at inflation through direct method dispatch, which never reaches the allowlist.

### Verification

`scripts/walk_layouts.sh` captures every layout (1×1 through 5×2), screenshotting and dumping view bounds via `dumpsys`. `scripts/measure_alignment.py` parses both and reports per-pair `Δvalue_baseline` (target ±2 px on same-font 2-col paired rows).

```bash
adb shell "dumpsys activity top" | grep -E "field_root|baseline_box|field_value|dataTextView|headerLayout"
```

`uiautomator dump` does not work on Karoo during rides or in the page builder; `dumpsys activity top` does.

---

## Color system

Zone coloring and threshold coloring produce a `FieldColor` sealed variant. `FieldColor.toColorConfig(colorMode, isNightMode)` resolves it into a `ColorConfig` the view layer consumes directly:

- `colorMode = TEXT`: colored text, transparent background
- `colorMode = BACKGROUND`: colored background fill, black text and icon tint
- `colorMode = NONE`: white text, no color

`ColorConfig` carries:
- `valueText: Color`: color for the value (passed to `RemoteViews.setTextColor()` via `.toArgb()`)
- `headerText: Color`: color for the label `TextView`
- `iconTint: Color`: tint applied to the icon `ImageView`
- `background: Color?`: `null` means transparent; non-null fills the cell

### Day/night palette dispatch

`BarberfishView` reads the current system theme from `Configuration.UI_MODE_NIGHT_MASK` and threads an `isNightMode: Boolean` through `toColorConfig`. The flag forwards into `powerZoneColor`, `hrZoneColor`, and `gradeColor`, which pick between the `*ColorsReadableDark` and `*ColorsReadableLight` palette variants so Text-mode fields stay readable on either background.

`colorMode = BACKGROUND` is theme-agnostic: the cell fills with the original brand palette and the overlay text is chosen per cell by [`bestTextOnBackground`](../app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/ZoneColoring.kt), whichever of black or white gives the higher APCA `|Lc|` against that specific fill. The contrast methodology is in [Color palettes](color-palettes.md).

## Wind sock

Barberfish reads wind from the Headwind extension (`karoo-headwind`) through its
weather service, with the client library that extension publishes
(`de.timklge.headwind:client`). `streamHeadwindSnapshots` binds to the service
and emits each snapshot: the cached forecast for the points along the route, in
SI units, and the times of the last successful and failed downloads.

The map gets a windsock seen from above. Its geometry lives in
`WindSockGeometry`; the five drawables are generated from the same numbers by
`scripts/gen_wind_sock_drawables.py`, and `WindSockDrawablesTest` pins the two.

On the map, `WindSockController` keeps one symbol on a mast 66 dp ahead of the
puck along the course, oriented to the absolute direction the wind blows toward.
The map rotates symbols with itself, so the same bearing reads relative to the
rider on a heading-up map and true on a north-up map; the rideapp does not
expose which mode is active, and absolute is the choice that is right on a map
in both. Calm hides the symbol.

The `Wind` field gets a plain line arrow, not the sock: the number beside it
already carries strength, so the glyph carries direction only. `WindArrowGeometry`
holds its proportions and `renderWindArrowValueBitmap` composes it into the value
bitmap, rotated by the rider-relative angle about the centre of a square box, in
the cell's header text colour so colour stays on the number. The box takes what
the cell leaves once "-29" fits beside it at full size, between half and all of
the value height: a two-digit reading keeps its full size, and the arrow keeps
one size per cell however the wind changes. Its centre sits on the centre of the
digits, or on the gap between the rows when Show speed stacks the ride speed
above the wind. The number takes the remaining width through the usual
`fontSizeForCell` shrink.
Strength on the map follows the airfield rule, one band per 3 knots, five at
most; calm draws no arrow in the field. Speed arrives in m/s, so the bands need
no unit, and the field converts the headwind to the profile's km/h or mph like
any other speed.

The snapshot holds forecast points, not the wind at the rider, so `windAt` works
that out. Each point's wind is blended linearly between the hourly entries
around now, then the two points nearest the rider are blended by inverse
distance. Headwind's own fields blend the same way but treat speed and direction
as two numbers; `windAt` blends the wind as a vector, so two opposing winds
cancel instead of reading as a crosswind that blows at neither point. The two
only part noticeably during a sharp veer. A clock moves the blend on once a
minute, as often as Headwind recomputes its own.

The field and the sock use the same blend and the same course: the one from
`streamRiderFix`, held at its last non-null value so it survives a stop. The
field projects the wind onto that course with `relativeWindDeg` and
`headwindComponent`, which follow the Headwind extension's own convention;
`WindProjectionTest` pins them against a port of its formula, so the field
agrees with that extension's fields on the same course.

No snapshot, or a snapshot without a forecast, reads "No wind data", with
`noSensor` so a HUD column collapses, even before the first course. That covers
Headwind missing, not set up, and offline before its first download. With wind
but no course yet, the field reads "Searching…". When Headwind's last successful
download is more than two hours old (it downloads hourly), the field keeps its
reading but greys it, arrow included, and the map sock swaps to a grey copy from
the same generator (`ic_wind_sock_muted_N`).

App detection lives in the config screen only: `MainActivity` asks the package
manager for the Headwind package on every resume (the client library's
`<queries>` entry, merged into ours, makes it visible) and greys the Wind card with an install hint when it is
absent. The field and the map sock work from the service alone, and read a
service they cannot bind as no forecast.
