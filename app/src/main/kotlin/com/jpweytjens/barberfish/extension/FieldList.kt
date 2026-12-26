package com.jpweytjens.barberfish.extension

import com.jpweytjens.barberfish.datatype.AvgSpeedField
import com.jpweytjens.barberfish.datatype.BarberfishBase
import com.jpweytjens.barberfish.datatype.CadenceField
import com.jpweytjens.barberfish.datatype.ETAField
import com.jpweytjens.barberfish.datatype.ETAKind
import com.jpweytjens.barberfish.datatype.EffortField
import com.jpweytjens.barberfish.datatype.FieldDataType
import com.jpweytjens.barberfish.datatype.GradeField
import com.jpweytjens.barberfish.datatype.HRMaxPercentField
import com.jpweytjens.barberfish.datatype.HRZoneField
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.LapPowerField
import com.jpweytjens.barberfish.datatype.OverviewField
import com.jpweytjens.barberfish.datatype.PowerField
import com.jpweytjens.barberfish.datatype.PowerZoneField
import com.jpweytjens.barberfish.datatype.ProfileField
import com.jpweytjens.barberfish.datatype.SpeedField
import com.jpweytjens.barberfish.datatype.TimeField
import com.jpweytjens.barberfish.datatype.TimeKind
import com.jpweytjens.barberfish.datatype.ValueField
import com.jpweytjens.barberfish.datatype.ValueKind
import com.jpweytjens.barberfish.datatype.WindField
import com.jpweytjens.barberfish.datatype.avgHRField
import com.jpweytjens.barberfish.datatype.avgPowerField
import com.jpweytjens.barberfish.datatype.hrField
import com.jpweytjens.barberfish.datatype.lapAvgHRField
import com.jpweytjens.barberfish.datatype.lastLapAvgHRField
import com.jpweytjens.barberfish.datatype.maxHRField
import com.jpweytjens.barberfish.datatype.maxPowerField
import com.jpweytjens.barberfish.datatype.npField
import io.hammerhead.karooext.KarooSystemService
import kotlinx.coroutines.flow.map

// Order matches extension_info.xml — keep in sync when adding fields.
// Top-level so the instrumented preview-render harness can iterate every field.
fun barberfishDataTypes(karooSystem: KarooSystemService): List<BarberfishBase<*>> =
    listOf(
        HUDField(karooSystem, HUDField.TYPE_ID),
        HUDField(karooSystem, HUDField.COMPACT_TYPE_ID),
        // Power
        PowerField(karooSystem),
        FieldDataType(karooSystem, avgPowerField) { context ->
            context.streamAvgPowerFieldConfig().map { it.colorMode }
        },
        FieldDataType(karooSystem, npField) { context ->
            context.streamNPFieldConfig().map { it.colorMode }
        },
        LapPowerField(karooSystem, isLastLap = false),
        LapPowerField(karooSystem, isLastLap = true),
        PowerZoneField(karooSystem),
        FieldDataType(karooSystem, maxPowerField) { context ->
            context.streamMaxPowerFieldConfig().map { it.colorMode }
        },
        // HR
        FieldDataType(karooSystem, hrField) { context ->
            context.streamHRFieldConfig().map { it.colorMode }
        },
        FieldDataType(karooSystem, avgHRField) { context ->
            context.streamHRFieldConfig(HRFieldKind.AVG).map { it.colorMode }
        },
        FieldDataType(karooSystem, lapAvgHRField) { context ->
            context.streamHRFieldConfig(HRFieldKind.LAP_AVG).map { it.colorMode }
        },
        FieldDataType(karooSystem, lastLapAvgHRField) { context ->
            context.streamHRFieldConfig(HRFieldKind.LAST_LAP_AVG).map { it.colorMode }
        },
        HRMaxPercentField(karooSystem),
        FieldDataType(karooSystem, maxHRField) { context ->
            context.streamMaxHRFieldConfig().map { it.colorMode }
        },
        HRZoneField(karooSystem),
        // Speed
        FieldDataType(karooSystem, SpeedField) { it.streamSpeedFieldConfig() },
        AvgSpeedField(karooSystem, includePaused = true),
        AvgSpeedField(karooSystem, includePaused = false),
        // Other
        CadenceField(karooSystem),
        FieldDataType(karooSystem, WindField) { it.streamWindFieldConfig() },
        GradeField(karooSystem),
        ProfileField(karooSystem),
        // Distance & route-remaining
        ValueField(karooSystem, ValueKind.DISTANCE),
        ValueField(karooSystem, ValueKind.DISTANCE_REMAINING),
        ValueField(karooSystem, ValueKind.ELEVATION_REMAINING),
        ValueField(karooSystem, ValueKind.DESCENT_REMAINING),
        EffortField(karooSystem),
        OverviewField(karooSystem),
        // Time
        TimeField(karooSystem, TimeKind.TOTAL),
        TimeField(karooSystem, TimeKind.RIDING),
        TimeField(karooSystem, TimeKind.PAUSED),
        TimeField(karooSystem, TimeKind.LAP),
        TimeField(karooSystem, TimeKind.LAST_LAP),
        ETAField(karooSystem, ETAKind.REMAINING_RIDE_TIME),
        ETAField(karooSystem, ETAKind.TIME_TO_DESTINATION),
        ETAField(karooSystem, ETAKind.TIME_OF_ARRIVAL),
        TimeField(karooSystem, TimeKind.TIME_TO_SUNRISE),
        TimeField(karooSystem, TimeKind.TIME_TO_SUNSET),
        TimeField(karooSystem, TimeKind.TIME_TO_CIVIL_DAWN),
        TimeField(karooSystem, TimeKind.TIME_TO_CIVIL_DUSK),
    )
