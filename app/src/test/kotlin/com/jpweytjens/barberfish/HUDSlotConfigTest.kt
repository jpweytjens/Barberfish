package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.extension.AvgSpeedFieldConfig
import com.jpweytjens.barberfish.extension.AvgSpeedThresholdConfig
import com.jpweytjens.barberfish.extension.CadenceFieldConfig
import com.jpweytjens.barberfish.extension.CadenceSmoothingStream
import com.jpweytjens.barberfish.extension.CadenceThresholdConfig
import com.jpweytjens.barberfish.extension.GradeFieldConfig
import com.jpweytjens.barberfish.extension.HRZoneFieldConfig
import com.jpweytjens.barberfish.extension.HUDFieldConfigs
import com.jpweytjens.barberfish.extension.HUDOverride
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.PowerFieldConfig
import com.jpweytjens.barberfish.extension.PowerSmoothingStream
import com.jpweytjens.barberfish.extension.PowerZoneFieldConfig
import com.jpweytjens.barberfish.extension.SpeedFieldConfig
import com.jpweytjens.barberfish.extension.SpeedSmoothingStream
import com.jpweytjens.barberfish.extension.SpeedThresholdConfig
import com.jpweytjens.barberfish.extension.SpeedThresholdSource
import com.jpweytjens.barberfish.extension.ThresholdMode
import com.jpweytjens.barberfish.extension.ZoneDisplayMode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class HUDSlotConfigTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    // Written by the version before the field settings were grouped, with no option at its default.
    private val oldSlot =
        """
            {
              "field": {
                "type": "com.jpweytjens.barberfish.extension.HUDSlotField.Power"
              },
              "powerSmoothing": "S10",
              "speedSmoothing": "S3",
              "speedThreshold": {
                "source": "AVG_MOVING",
                "thresholdKph": 30.0,
                "rangePercentBelow": 5.0,
                "rangePercentAbove": 15.0
              },
              "cadenceSmoothing": "S3",
              "avgSpeedThreshold": {
                "mode": "MIN_MAX",
                "thresholdKph": 25.0,
                "rangePercentAbove": 4.0,
                "rangePercentBelow": 6.0,
                "minKph": 20.0,
                "maxKph": 35.0
              },
              "cadenceThreshold": {
                "mode": "MIN_MAX",
                "thresholdRpm": 90.0,
                "rangePercentAbove": 3.0,
                "rangePercentBelow": 7.0,
                "minRpm": 80.0,
                "maxRpm": 100.0
              },
              "colorMode": "BACKGROUND",
              "zoneDisplayMode": "INTEGER",
              "gradePrecision": "INTEGER",
              "gradeShowPercentSign": false,
              "windShowSpeed": true
            }
        """

    private val converted =
        HUDSlotConfig(
            field = HUDSlotField.Power,
            colorMode = ZoneColorMode.BACKGROUND,
            configs =
                HUDFieldConfigs(
                    power = PowerFieldConfig(PowerSmoothingStream.S10),
                    speed =
                        SpeedFieldConfig(
                            SpeedSmoothingStream.S3,
                            SpeedThresholdConfig(SpeedThresholdSource.AVG_MOVING, 30.0, 5.0, 15.0),
                        ),
                    avgSpeed =
                        AvgSpeedFieldConfig(
                            AvgSpeedThresholdConfig(
                                ThresholdMode.MIN_MAX,
                                thresholdKph = 25.0,
                                rangePercentAbove = 4.0,
                                rangePercentBelow = 6.0,
                                minKph = 20.0,
                                maxKph = 35.0,
                            )
                        ),
                    cadence =
                        CadenceFieldConfig(
                            CadenceSmoothingStream.S3,
                            CadenceThresholdConfig(
                                ThresholdMode.MIN_MAX,
                                thresholdRpm = 90.0,
                                rangePercentAbove = 3.0,
                                rangePercentBelow = 7.0,
                                minRpm = 80.0,
                                maxRpm = 100.0,
                            ),
                        ),
                    grade =
                        GradeFieldConfig(
                            precision = ZoneDisplayMode.INTEGER,
                            showPercentSign = false,
                        ),
                    powerZone = PowerZoneFieldConfig(zoneDisplayMode = ZoneDisplayMode.INTEGER),
                    hrZone = HRZoneFieldConfig(zoneDisplayMode = ZoneDisplayMode.INTEGER),
                ),
            windShowSpeed = true,
        )

    @Test
    fun a_slot_saved_before_the_change_keeps_every_option() {
        assertEquals(converted, json.decodeFromString<HUDSlotConfig>(oldSlot))
    }

    @Test
    fun a_profiles_own_saved_hud_is_converted_too() {
        val old = """{"gravel":{"custom":true,"config":{"slots":{"leftSlot":$oldSlot}}}}"""
        val overrides = json.decodeFromString<Map<String, HUDOverride>>(old)
        assertEquals(HUDSlots(leftSlot = converted), overrides.getValue("gravel").config.slots)
    }

    @Test
    fun an_old_slot_without_an_option_takes_its_default() {
        val old = """{"field":{"type":"com.jpweytjens.barberfish.extension.HUDSlotField.HR"}}"""
        assertEquals(HUDSlotConfig(HUDSlotField.HR), json.decodeFromString<HUDSlotConfig>(old))
    }

    @Test
    fun a_converted_slot_round_trips() {
        assertEquals(
            converted,
            json.decodeFromString<HUDSlotConfig>(json.encodeToString(converted)),
        )
    }
}
