package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.datatype.PowerZoneField
import com.jpweytjens.barberfish.datatype.ZoneNumberConfig
import com.jpweytjens.barberfish.datatype.hrZoneField
import com.jpweytjens.barberfish.datatype.shared.Rider
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.ZoneDisplayMode
import io.hammerhead.karooext.models.DataPoint
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The HR Zone and Power Zone fields show the zone the Karoo reports, up to the number of zones in
 * the rider's profile, which is not always five (HR) or seven (power).
 */
class ZoneFieldStateTest {

    private fun zones(count: Int) =
        (1..count).map { UserProfile.Zone(min = 0, max = 100 + it * 10) }

    private fun profile(hrZones: Int, powerZones: Int) =
        UserProfile(
            weight = 70f,
            preferredUnit =
                UserProfile.PreferredUnit(
                    distance = UserProfile.PreferredUnit.UnitType.METRIC,
                    elevation = UserProfile.PreferredUnit.UnitType.METRIC,
                    temperature = UserProfile.PreferredUnit.UnitType.METRIC,
                    weight = UserProfile.PreferredUnit.UnitType.METRIC,
                ),
            maxHr = 190,
            restingHr = 60,
            heartRateZones = zones(hrZones),
            ftp = 250,
            powerZones = zones(powerZones),
        )

    private fun hrZone(zone: Double) =
        StreamState.Streaming(
            DataPoint(DataType.Type.HR_ZONE, mapOf(DataType.Field.HR_ZONE to zone))
        )

    private fun powerZone(zone: Double) =
        StreamState.Streaming(
            DataPoint(DataType.Type.POWER_ZONE, mapOf(DataType.Field.POWER_ZONE to zone))
        )

    private fun hrState(zone: Double, profile: UserProfile) =
        hrZoneField.fieldState(
            hrZone(zone),
            ZoneNumberConfig(ZoneColorMode.TEXT, ZoneDisplayMode.INTEGER),
            Rider(profile, ZoneConfig()),
        )

    private fun powerState(zone: Double, profile: UserProfile) =
        PowerZoneField.toFieldState(
            powerZone(zone),
            profile,
            ZoneConfig(),
            ZoneColorMode.TEXT,
            ZoneDisplayMode.INTEGER,
        )

    @Test
    fun `HR Zone shows zone 7 of a seven-zone profile`() {
        val state = hrState(7.3, profile(hrZones = 7, powerZones = 7))
        assertEquals("7", state.primary)
        assertEquals(7, (state.color as FieldColor.Zone).zone)
    }

    @Test
    fun `HR Zone stays within a five-zone profile`() {
        assertEquals("5", hrState(6.0, profile(hrZones = 5, powerZones = 7)).primary)
    }

    @Test
    fun `HR Zone shows zones beyond the palette`() {
        assertEquals("10", hrState(10.0, profile(hrZones = 10, powerZones = 7)).primary)
    }

    @Test
    fun `HR Zone without profile zones falls back to five zones`() {
        assertEquals("5", hrState(7.0, profile(hrZones = 0, powerZones = 0)).primary)
    }

    @Test
    fun `Power Zone shows zones beyond seven`() {
        val state = powerState(9.0, profile(hrZones = 5, powerZones = 9))
        assertEquals("9", state.primary)
        assertEquals(9, (state.color as FieldColor.Zone).zone)
    }
}
