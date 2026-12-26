package com.jpweytjens.barberfish.datatype

import com.jpweytjens.barberfish.datatype.shared.ConfiguredField
import com.jpweytjens.barberfish.extension.AvgSpeedFieldConfig
import com.jpweytjens.barberfish.extension.CadenceFieldConfig
import com.jpweytjens.barberfish.extension.ETAConfig
import com.jpweytjens.barberfish.extension.GradeFieldConfig
import com.jpweytjens.barberfish.extension.HRMaxPercentFieldConfig
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.PowerFieldConfig
import com.jpweytjens.barberfish.extension.SpeedFieldConfig
import com.jpweytjens.barberfish.extension.TimeConfig
import com.jpweytjens.barberfish.extension.WindFieldConfig

/**
 * The field a HUD slot shows, with the slot's own settings. The time and ETA fields have no
 * settings of their own in a slot, so they take the saved [time] and [eta] settings.
 */
@Suppress("CyclomaticComplexMethod") // One line per field a slot can show.
internal fun HUDSlotConfig.toField(time: TimeConfig, eta: ETAConfig): ConfiguredField<*> =
    when (field) {
        HUDSlotField.Speed ->
            ConfiguredField(SpeedField, SpeedFieldConfig(speedSmoothing, speedThreshold, colorMode))
        HUDSlotField.HR -> ConfiguredField(hrField, colorMode)
        HUDSlotField.Power ->
            ConfiguredField(PowerField, PowerFieldConfig(powerSmoothing, colorMode))
        // The slot draws with its own color mode, so the state keeps the default one.
        HUDSlotField.Cadence ->
            ConfiguredField(CadenceField, CadenceFieldConfig(cadenceSmoothing, cadenceThreshold))
        HUDSlotField.AvgPower -> ConfiguredField(avgPowerField, colorMode)
        HUDSlotField.NP -> ConfiguredField(npField, colorMode)
        HUDSlotField.LapPower -> ConfiguredField(lapPowerField, colorMode)
        HUDSlotField.LastLapPower -> ConfiguredField(lastLapPowerField, colorMode)
        HUDSlotField.PowerZone ->
            ConfiguredField(powerZoneField, ZoneNumberConfig(colorMode, zoneDisplayMode))
        HUDSlotField.MaxPower -> ConfiguredField(maxPowerField, colorMode)
        HUDSlotField.AvgHR -> ConfiguredField(avgHRField, colorMode)
        HUDSlotField.LapAvgHR -> ConfiguredField(lapAvgHRField, colorMode)
        HUDSlotField.LastLapAvgHR -> ConfiguredField(lastLapAvgHRField, colorMode)
        HUDSlotField.HRMaxPercent ->
            ConfiguredField(HRMaxPercentField, HRMaxPercentFieldConfig(colorMode))
        HUDSlotField.MaxHR -> ConfiguredField(maxHRField, colorMode)
        HUDSlotField.HRZone ->
            ConfiguredField(hrZoneField, ZoneNumberConfig(colorMode, zoneDisplayMode))
        HUDSlotField.Grade ->
            ConfiguredField(
                GradeField,
                GradeFieldConfig(colorMode, gradePrecision, gradeShowPercentSign),
            )
        HUDSlotField.Wind -> ConfiguredField(WindField, WindFieldConfig(colorMode))
        HUDSlotField.Distance -> ConfiguredField(ValueField(ValueKind.DISTANCE), Unit)
        HUDSlotField.DistanceRemaining ->
            ConfiguredField(ValueField(ValueKind.DISTANCE_REMAINING), Unit)
        HUDSlotField.ElevationRemaining ->
            ConfiguredField(ValueField(ValueKind.ELEVATION_REMAINING), Unit)
        HUDSlotField.DescentRemaining ->
            ConfiguredField(ValueField(ValueKind.DESCENT_REMAINING), Unit)
        is HUDSlotField.AvgSpeed ->
            ConfiguredField(
                AvgSpeedField(field.includePaused),
                AvgSpeedFieldConfig(avgSpeedThreshold, colorMode),
            )
        is HUDSlotField.Time -> ConfiguredField(TimeField(field.kind), time)
        is HUDSlotField.ETA ->
            ConfiguredField(ETAField(field.kind), ETAFieldConfig(eta, time.format))
    }

/**
 * The type id of the data field of its own that shows what this slot field shows, so a HUD slot's
 * log lines name the field the way a field's own lines do.
 */
internal val HUDSlotField.typeId: String
    get() = HUDSlotConfig(this).toField(TimeConfig(), ETAConfig()).field.typeId
