package com.jpweytjens.barberfish

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.GradePalette
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.color.ZonePalette
import com.jpweytjens.barberfish.datatype.AvgSpeedField
import com.jpweytjens.barberfish.datatype.BarberfishBase
import com.jpweytjens.barberfish.datatype.BarberfishDataType
import com.jpweytjens.barberfish.datatype.EffortField
import com.jpweytjens.barberfish.datatype.GradeField
import com.jpweytjens.barberfish.datatype.GradeReading
import com.jpweytjens.barberfish.datatype.SpeedField
import com.jpweytjens.barberfish.datatype.ZoneNumberConfig
import com.jpweytjens.barberfish.datatype.avgSpeedFieldState
import com.jpweytjens.barberfish.datatype.powerZoneField
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.Rider
import com.jpweytjens.barberfish.extension.AvgSpeedFieldConfig
import com.jpweytjens.barberfish.extension.AvgSpeedThresholdConfig
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.GradeFieldConfig
import com.jpweytjens.barberfish.extension.LabelSize
import com.jpweytjens.barberfish.extension.SpeedSmoothingStream
import com.jpweytjens.barberfish.extension.ThresholdMode
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.ZoneDisplayMode
import com.jpweytjens.barberfish.extension.barberfishDataTypes
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataPoint
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import java.io.File
import java.util.Locale
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Doc renders of single fields in states the preview cycle never shows: a field against its
 * threshold, the zone and grade precision settings, the Ride Remaining stack order, the data field
 * design settings and the developer page's example. States are built straight from the fields'
 * companions, so nothing here reads the rider's DataStore. Written to `previews/states`, one PNG
 * per Karoo theme.
 *
 * Drive via `scripts/render_previews.sh` (manual `am instrument` flow, never
 * `connectedDebugAndroidTest`).
 */
@RunWith(AndroidJUnit4::class)
class FieldStatesRenderTest {

    private val houseZones =
        ZoneConfig(
            hrPalette = ZonePalette.BARBERFISH,
            powerPalette = ZonePalette.BARBERFISH,
            gradePalette = GradePalette.BARBERFISH,
        )

    private fun streaming(values: Map<String, Double>) =
        StreamState.Streaming(DataPoint("doc", values))

    @Test
    fun rendersFieldStatePngs() {
        val baseContext = InstrumentationRegistry.getInstrumentation().targetContext
        val types =
            barberfishDataTypes(KarooSystemService(baseContext))
                .filterIsInstance<BarberfishDataType<*>>()
                .associateBy { it.typeId }
        val speed = types.getValue(SpeedField.typeId)
        val avgMoving = types.getValue(AvgSpeedField.typeId(includePaused = false))
        val powerZone = types.getValue(powerZoneField.typeId)
        val grade = types.getValue(GradeField.typeId)
        val effort = types.getValue(EffortField.typeId)

        // Speed against a fixed 30 km/h target with the default ±10 % band: under, slightly under,
        // at,
        // slightly over, over.
        val target =
            listOf(
                "threshold_target_under" to 25.0,
                "threshold_target_slightly_under" to 28.8,
                "threshold_target_at" to 30.4,
                "threshold_target_slightly_over" to 31.2,
                "threshold_target_over" to 35.6,
            )
        val speedStates = target.map { (name, kph) ->
            name to
                SpeedField.toFieldState(
                    streaming(mapOf(SpeedSmoothingStream.S0.fieldId to kph / 3.6)),
                    metricRider,
                    SpeedSmoothingStream.S0,
                    threshDisplay = 30.0,
                )
        }

        // Avg Speed in Range mode, 25 to 32 km/h: below, slightly below, inside, slightly above,
        // above.
        val rangeCfg =
            AvgSpeedFieldConfig(
                threshold =
                    AvgSpeedThresholdConfig(
                        mode = ThresholdMode.MIN_MAX,
                        minKph = 25.0,
                        maxKph = 32.0,
                    )
            )
        val rangeStates =
            listOf(
                    "threshold_range_below" to 22.0,
                    "threshold_range_slightly_below" to 24.5,
                    "threshold_range_inside" to 28.5,
                    "threshold_range_slightly_above" to 32.5,
                    "threshold_range_above" to 34.0,
                )
                .map { (name, kph) ->
                    name to
                        avgSpeedFieldState(kph / 3.6, rangeCfg, metricRider, includePaused = false)
                }

        // Power Zone at 3.4, as an integer and as a decimal.
        val zone = streaming(mapOf(DataType.Field.POWER_ZONE to 3.4))
        val zoneStates =
            listOf(
                    "power_zone_integer" to ZoneDisplayMode.INTEGER,
                    "power_zone_decimal" to ZoneDisplayMode.FLOAT,
                )
                .map { (name, display) ->
                    name to
                        powerZoneField.fieldState(
                            zone,
                            ZoneNumberConfig(ZoneColorMode.TEXT, display),
                            Rider(metricRider, houseZones),
                        )
                }

        // Grade at 13 %: integer with the percent sign, decimal without it.
        val gradeStates =
            listOf(
                    "grade_integer_percent" to
                        GradeFieldConfig(
                            precision = ZoneDisplayMode.INTEGER,
                            showPercentSign = true,
                        ),
                    "grade_decimal_bare" to
                        GradeFieldConfig(
                            precision = ZoneDisplayMode.FLOAT,
                            showPercentSign = false,
                        ),
                )
                .map { (name, cfg) ->
                    name to
                        GradeField.toGradeFieldState(
                            GradeReading.Fresh(13.0f),
                            cfg,
                            houseZones.gradePalette,
                        )
                }

        // Ride Remaining with the same distance and climb, in both stack orders.
        val distance = streaming(mapOf(DataType.Field.DISTANCE_TO_DESTINATION to 23_400.0))
        val ascent = streaming(mapOf(DataType.Field.ASCENT_REMAINING to 540.0))
        val effortStates =
            listOf("effort_distance_first" to false, "effort_climb_first" to true).map {
                (name, climbFirst) ->
                name to EffortField.toFieldState(distance, ascent, metricRider, climbFirst)
            }

        // The example on the developer page (site/pages/developers.md), in its three preview values
        // of 20 kJ. Any type draws a FieldState the same way, so it borrows the speed field's.
        val wbalStates =
            listOf("wbal_fresh" to 18.0, "wbal_half" to 11.0, "wbal_low" to 4.0).map { (name, kj) ->
                name to
                    FieldState(
                        primary = String.format(Locale.ROOT, "%.1f", kj),
                        label = "W'bal",
                        color = FieldColor.Threshold((2 * kj / 20.0 - 1).toFloat()),
                    )
            }

        // The two Data Field Design settings Barberfish mirrors, on a field with a two-line label.
        // Label Size only bites in 5x2 cells, where the Karoo also sends a smaller value size: 47
        // sp at Small, 41 sp at Large.
        val fiveRowCell = cellConfig.copy(gridSize = 30 to 12, viewSize = 240 to 128, textSize = 47)
        val designState =
            avgSpeedFieldState(
                28.5 / 3.6,
                AvgSpeedFieldConfig(),
                metricRider,
                includePaused = false,
            )
        val designs =
            listOf(
                Triple("design_default", DataFieldDesignConfig(), fiveRowCell),
                Triple("design_icons_off", DataFieldDesignConfig(showIcons = false), fiveRowCell),
                Triple(
                    "design_label_large",
                    DataFieldDesignConfig(labelSize = LabelSize.LARGE),
                    fiveRowCell.copy(textSize = 41),
                ),
            )

        val outDir =
            File(baseContext.getExternalFilesDir(null), "previews/states").apply { mkdirs() }
        val plain = DataFieldDesignConfig()
        fun write(type: BarberfishBase<FieldState>, states: List<Pair<String, FieldState>>) {
            for (mode in RenderMode.entries) for ((name, state) in states) {
                writeRender(Sample(type, state), name, mode, cellConfig, plain, baseContext, outDir)
            }
        }
        write(speed, speedStates)
        write(avgMoving, rangeStates)
        write(powerZone, zoneStates)
        write(grade, gradeStates)
        write(effort, effortStates)
        write(speed, wbalStates)
        for (mode in RenderMode.entries) for ((name, design, config) in designs) {
            writeRender(
                Sample(avgMoving, designState),
                name,
                mode,
                config,
                design,
                baseContext,
                outDir,
            )
        }
    }
}
