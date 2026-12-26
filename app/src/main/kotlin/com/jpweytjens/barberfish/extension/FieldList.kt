package com.jpweytjens.barberfish.extension

import android.content.Context
import com.jpweytjens.barberfish.datatype.AvgSpeedField
import com.jpweytjens.barberfish.datatype.BarberfishBase
import com.jpweytjens.barberfish.datatype.BarberfishDataType
import com.jpweytjens.barberfish.datatype.CadenceField
import com.jpweytjens.barberfish.datatype.ETAField
import com.jpweytjens.barberfish.datatype.ETAFieldConfig
import com.jpweytjens.barberfish.datatype.ETAKind
import com.jpweytjens.barberfish.datatype.EffortField
import com.jpweytjens.barberfish.datatype.GradeField
import com.jpweytjens.barberfish.datatype.HRMaxPercentField
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.OverviewField
import com.jpweytjens.barberfish.datatype.PowerField
import com.jpweytjens.barberfish.datatype.ProfileField
import com.jpweytjens.barberfish.datatype.SpeedField
import com.jpweytjens.barberfish.datatype.TimeField
import com.jpweytjens.barberfish.datatype.TimeKind
import com.jpweytjens.barberfish.datatype.ValueField
import com.jpweytjens.barberfish.datatype.ValueKind
import com.jpweytjens.barberfish.datatype.WindField
import com.jpweytjens.barberfish.datatype.ZoneNumberConfig
import com.jpweytjens.barberfish.datatype.avgHRField
import com.jpweytjens.barberfish.datatype.avgPowerField
import com.jpweytjens.barberfish.datatype.hrField
import com.jpweytjens.barberfish.datatype.hrZoneField
import com.jpweytjens.barberfish.datatype.lapAvgHRField
import com.jpweytjens.barberfish.datatype.lapPowerField
import com.jpweytjens.barberfish.datatype.lastLapAvgHRField
import com.jpweytjens.barberfish.datatype.lastLapPowerField
import com.jpweytjens.barberfish.datatype.maxHRField
import com.jpweytjens.barberfish.datatype.maxPowerField
import com.jpweytjens.barberfish.datatype.npField
import com.jpweytjens.barberfish.datatype.powerZoneField
import io.hammerhead.karooext.KarooSystemService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

// Order matches extension_info.xml — keep in sync when adding fields.
// Top-level so the instrumented preview-render harness can iterate every field.
fun barberfishDataTypes(karooSystem: KarooSystemService): List<BarberfishBase<*>> =
    listOf(
        HUDField(karooSystem, HUDField.TYPE_ID),
        HUDField(karooSystem, HUDField.COMPACT_TYPE_ID),
    ) +
        powerFields(karooSystem) +
        heartRateFields(karooSystem) +
        speedFields(karooSystem) +
        otherFields(karooSystem) +
        distanceFields(karooSystem) +
        timeFields(karooSystem)

private fun powerFields(karooSystem: KarooSystemService): List<BarberfishBase<*>> =
    listOf(
        BarberfishDataType(karooSystem, PowerField) { it.streamPowerFieldConfig() },
        BarberfishDataType(karooSystem, avgPowerField) { context ->
            context.streamAvgPowerFieldConfig().map { it.colorMode }
        },
        BarberfishDataType(karooSystem, npField) { context ->
            context.streamNPFieldConfig().map { it.colorMode }
        },
        BarberfishDataType(karooSystem, lapPowerField) { context ->
            context.streamLapPowerFieldConfig(isLastLap = false).map { it.colorMode }
        },
        BarberfishDataType(karooSystem, lastLapPowerField) { context ->
            context.streamLapPowerFieldConfig(isLastLap = true).map { it.colorMode }
        },
        BarberfishDataType(karooSystem, powerZoneField) { context ->
            context.streamPowerZoneFieldConfig().map {
                ZoneNumberConfig(it.colorMode, it.zoneDisplayMode)
            }
        },
        BarberfishDataType(karooSystem, maxPowerField) { context ->
            context.streamMaxPowerFieldConfig().map { it.colorMode }
        },
    )

private fun heartRateFields(karooSystem: KarooSystemService): List<BarberfishBase<*>> =
    listOf(
        BarberfishDataType(karooSystem, hrField) { context ->
            context.streamHRFieldConfig().map { it.colorMode }
        },
        BarberfishDataType(karooSystem, avgHRField) { context ->
            context.streamHRFieldConfig(HRFieldKind.AVG).map { it.colorMode }
        },
        BarberfishDataType(karooSystem, lapAvgHRField) { context ->
            context.streamHRFieldConfig(HRFieldKind.LAP_AVG).map { it.colorMode }
        },
        BarberfishDataType(karooSystem, lastLapAvgHRField) { context ->
            context.streamHRFieldConfig(HRFieldKind.LAST_LAP_AVG).map { it.colorMode }
        },
        BarberfishDataType(karooSystem, HRMaxPercentField) { it.streamHRMaxPercentFieldConfig() },
        BarberfishDataType(karooSystem, maxHRField) { context ->
            context.streamMaxHRFieldConfig().map { it.colorMode }
        },
        BarberfishDataType(karooSystem, hrZoneField) { context ->
            context.streamHRZoneFieldConfig().map {
                ZoneNumberConfig(it.colorMode, it.zoneDisplayMode)
            }
        },
    )

private fun speedFields(karooSystem: KarooSystemService): List<BarberfishBase<*>> =
    listOf(
        BarberfishDataType(karooSystem, SpeedField) { it.streamSpeedFieldConfig() },
        BarberfishDataType(karooSystem, AvgSpeedField(includePaused = true)) {
            it.streamAvgSpeedConfig(includePaused = true)
        },
        BarberfishDataType(karooSystem, AvgSpeedField(includePaused = false)) {
            it.streamAvgSpeedConfig(includePaused = false)
        },
    )

private fun otherFields(karooSystem: KarooSystemService): List<BarberfishBase<*>> =
    listOf(
        BarberfishDataType(karooSystem, CadenceField) { it.streamCadenceFieldConfig() },
        BarberfishDataType(karooSystem, WindField) { it.streamWindFieldConfig() },
        BarberfishDataType(karooSystem, GradeField) { it.streamGradeFieldConfig() },
        ProfileField(karooSystem),
    )

private fun distanceFields(karooSystem: KarooSystemService): List<BarberfishBase<*>> =
    listOf(
        BarberfishDataType(karooSystem, ValueField(ValueKind.DISTANCE)) { flowOf(Unit) },
        BarberfishDataType(karooSystem, ValueField(ValueKind.DISTANCE_REMAINING)) { flowOf(Unit) },
        BarberfishDataType(karooSystem, ValueField(ValueKind.ELEVATION_REMAINING)) { flowOf(Unit) },
        BarberfishDataType(karooSystem, ValueField(ValueKind.DESCENT_REMAINING)) { flowOf(Unit) },
        BarberfishDataType(karooSystem, EffortField) { it.streamEffortFieldConfig() },
        OverviewField(karooSystem),
    )

private fun timeFields(karooSystem: KarooSystemService): List<BarberfishBase<*>> =
    listOf(
        BarberfishDataType(karooSystem, TimeField(TimeKind.TOTAL)) { it.streamTimeConfig() },
        BarberfishDataType(karooSystem, TimeField(TimeKind.RIDING)) { it.streamTimeConfig() },
        BarberfishDataType(karooSystem, TimeField(TimeKind.PAUSED)) { it.streamTimeConfig() },
        BarberfishDataType(karooSystem, TimeField(TimeKind.LAP)) { it.streamTimeConfig() },
        BarberfishDataType(karooSystem, TimeField(TimeKind.LAST_LAP)) { it.streamTimeConfig() },
        BarberfishDataType(karooSystem, ETAField(ETAKind.REMAINING_RIDE_TIME)) {
            it.streamETAFieldConfig()
        },
        BarberfishDataType(karooSystem, ETAField(ETAKind.TIME_TO_DESTINATION)) {
            it.streamETAFieldConfig()
        },
        BarberfishDataType(karooSystem, ETAField(ETAKind.TIME_OF_ARRIVAL)) {
            it.streamETAFieldConfig()
        },
        BarberfishDataType(karooSystem, TimeField(TimeKind.TIME_TO_SUNRISE)) {
            it.streamTimeConfig()
        },
        BarberfishDataType(karooSystem, TimeField(TimeKind.TIME_TO_SUNSET)) {
            it.streamTimeConfig()
        },
        BarberfishDataType(karooSystem, TimeField(TimeKind.TIME_TO_CIVIL_DAWN)) {
            it.streamTimeConfig()
        },
        BarberfishDataType(karooSystem, TimeField(TimeKind.TIME_TO_CIVIL_DUSK)) {
            it.streamTimeConfig()
        },
    )

private fun Context.streamETAFieldConfig(): Flow<ETAFieldConfig> =
    combine(streamETAConfig(), streamTimeConfig()) { eta, time -> ETAFieldConfig(eta, time.format) }
