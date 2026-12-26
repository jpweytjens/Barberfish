# Building on Barberfish

Barberfish draws its fields to match the Karoo's own, and your extension can use the same code. You
give it a value, a label and a color. It handles the fonts, the sizes, the alignment with the
fields around it, and day and night mode.

## An example field

W′bal is the work a rider has left above threshold. This field shows it in kilojoules, green when
the rider is fresh and red when there is little left:

```kotlin
private const val FULL_KJ = 20.0

object WBalanceField : Field<Unit> {
    override val typeId = "w-balance"

    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: Unit,
        profile: UserProfile,
    ): Flow<FieldState> =
        karooSystem
            .streamDataFlow(DataType.dataTypeId("my-extension", "wbal-kj"))
            .map(::toFieldState)

    override fun samples(config: Unit, profile: UserProfile): List<FieldState> =
        listOf(18.0, 11.0, 4.0).map(::wBalance)

    private fun toFieldState(state: StreamState): FieldState {
        state.toErrorFieldState(LABEL)?.let { return it }
        val kj = (state as? StreamState.Streaming)?.dataPoint?.singleValue
        return kj?.let(::wBalance) ?: FieldState.notAvailable(LABEL)
    }

    private fun wBalance(kj: Double) =
        FieldState(
            primary = String.format(Locale.ROOT, "%.1f", kj),
            label = LABEL,
            color = FieldColor.Threshold((2 * kj / FULL_KJ - 1).toFloat()),
        )

    private const val LABEL = "W'bal"
}
```

These are the three preview values, as the Karoo shows them:

<table>
  <tr>
    <td align="center">Fresh</td>
    <td align="center">About half</td>
    <td align="center">Nearly empty</td>
  </tr>
  <tr>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/wbal_fresh_night.jpg"><img src="screenshots/wbal_fresh_day.jpg" alt="W'bal field reading 18.0 in green"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/wbal_half_night.jpg"><img src="screenshots/wbal_half_day.jpg" alt="W'bal field reading 11.0, close to neutral"></picture></td>
    <td align="center"><picture><source media="(prefers-color-scheme: dark)" srcset="screenshots/wbal_low_night.jpg"><img src="screenshots/wbal_low_day.jpg" alt="W'bal field reading 4.0 in red"></picture></td>
  </tr>
</table>

A [`Field`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/Field.kt) needs two functions. `live` runs during a ride, and
`samples` supplies the values the rider sees while editing a page. Both use `wBalance` here, so a
value looks the same in the preview as on the road.

A field with settings names their type in place of `Unit` and gets the current ones as `config`.
`profile` is the rider's Karoo profile, with their units and zones.

The Karoo sends meters, meters per second and milliseconds, whatever units the rider has chosen.
For a speed, a distance or a time, convert the value before you format it;
[`UnitConversion`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/UnitConversion.kt) has the conversions.

[`BarberfishDataType`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/BarberfishDataType.kt) turns the field into a data type for the
Karoo. List it in your own extension as you would any other, with a flow of its settings:

```kotlin
override val types by lazy {
    listOf(BarberfishDataType(karooSystem, WBalanceField) { flowOf(Unit) })
}
```

## FieldState

A [`FieldState`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/shared/FieldState.kt) describes what the field shows right now.

| Property | What to put in it |
| --- | --- |
| `primary` | The value as text, without its unit |
| `label` | The name shown in the header |
| `color` | One of the colors below |
| `iconRes` | The icon beside the label, optional |
| `colorMode` | Whether to color the text, fill the cell, or use no color |

### Colors

Pick the kind of color that fits the value. The shades follow from the palette and from whether the
Karoo is in day or night mode.

| `FieldColor` | Use it for |
| --- | --- |
| `Default` | A value that needs no color |
| `Threshold` | A value against a target, with a factor from -1 (red) through 0 (no color) to 1 (green) |
| `DangerZone` | A value that should stay above a minimum, below a maximum, or between the two |
| `Zone` | A heart rate or power zone |
| `Grade` | The gradient of the road |
| `Muted` | The last known value, or one based on old data, in grey |

[`ThresholdColoring.kt`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/color/ThresholdColoring.kt) has functions that work out
`Threshold` and `DangerZone` from a value and its limits.

### No value to show

When the sensor is missing or the rider has no route, show a message in place of the value.
`FieldState` has one for each common case: `searching()`, `noSensor()`, `notAvailable()`, `idle()`,
`noRoute()`, `offRoute()` and `noGps()`. In the example, `toErrorFieldState` picks the message from
the state of the stream.

## Copying the code

Barberfish is not published as a library, so you copy the files into your project. Take them from a
release, where they are known to work together.

| From | Copy |
| --- | --- |
| `datatype/` | `BarberfishDataType`, `BarberfishView` |
| `color/` | `FieldColor`, `NamedColors`, `GradeBands`, `GradePalette`, `ZonePalette`, `ZoneColorMode`, `ZoneColors`, `Contrast`, `ThresholdColoring`, `NightMode` |
| `datatype/shared/` | `Field`, `FieldState`, `FieldStateKind`, `FieldStyle`, `SensorMemory`, `Zones`, `CellSizing`, `FontSizeForCell`, `ValueBitmap`, `HeaderBitmap`, `UnitConversion`, `Delay` |
| `route/` | `GpsPolyline`, `ElevationPolyline` |
| `wind/` | `WindArrowBitmap`, `WindArrowGeometry`, `SpeedWindBitmap` |
| `extension/` | `KarooStreams`, and from `Settings` only `ZoneConfig`, `LabelSize` and `DataFieldDesignConfig` |
| `log/` | `LogComponent`, `ViewLog`, `ValueSizeLog`, `FieldStateLog` |
| `res/layout/` | The six `barberfish_field` layouts |
| `res/drawable/` | `ic_arrow_outward`, `ic_route` |
| `res/values/strings.xml` | `header_probe` |

Five things to change after copying:

- Update the package names and the `R` imports to your own.
- `BarberfishDataType` registers a field under the extension `barberfish`. Put the ID of your own
  extension there.
- `streamFieldStyle()` in `FieldStyle` reads the label size, the icon setting and the palettes from
  Barberfish's storage. Build a `FieldStyle` from your own settings there, or return
  `flowOf(FieldStyle())` for the defaults.
- `SensorMemory` keeps the last value of a field with `hold`. Collect
  `SensorMemory.live.followRides(karooSystem.streamRideState())` for as long as your extension runs,
  or one ride's values show up in the next.
- `KarooStreams` reads the wind from the Headwind extension. Add its client library,
  `de.timklge.headwind:client`, or delete `streamHeadwindSnapshots()` if you don't need the wind.

If you only want the drawing, call `barberfishFieldRemoteViews` in `BarberfishView` yourself. Keep
it to one update a second, because the Karoo drops updates that come faster.

Barberfish is under the [Apache License 2.0](https://github.com/jpweytjens/barberfish/blob/master/LICENSE). Keep the license and its copyright lines
with the code, and note which files you changed.

## Contributing to Barberfish

Fixes and new fields are welcome. Each field has its own file in `datatype/`, and
[`MaxHRField`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/MaxHRField.kt) shows how little a plain number
needs. For a field that works out its own value, start from
[`CadenceField`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/datatype/CadenceField.kt). Code shared between
fields goes in `datatype/shared/`, and everything that reads or saves settings goes in
`Settings.kt`. Colors and palettes are in `color/`, the map drawing in `map/`, and the elevation
profile in `profile/`. The route the rider follows is in `route/`, matching it to the road in `road/`,
and the wind in `wind/`. If you want to change the drawing itself, read [How a field is drawn](rendering.md) first.

A new field is registered in three places:

- [`extension_info.xml`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/res/xml/extension_info.xml), which puts it in the Karoo's
  list of fields
- the list in [`FieldList`](https://github.com/jpweytjens/barberfish/blob/master/app/src/main/kotlin/com/jpweytjens/barberfish/extension/FieldList.kt), in the same
  order
- `strings.xml`, for its name and description

Before you open a pull request, run the checks that CI runs:

```bash
./gradlew test detektDebug lintDebug minifyReleaseWithR8
```

Then try the field on a Karoo, on a ride or a replay. The preview only shows sample values, so it
can look fine while the live field stays empty.
