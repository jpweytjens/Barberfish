package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.EffortField
import com.jpweytjens.barberfish.datatype.ValueField
import com.jpweytjens.barberfish.datatype.ValueKind
import io.hammerhead.karooext.models.DataPoint
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EffortFieldOrderTest {

    // Metric profile so distance renders in km and elevation in m (copied from SpeedThresholdTest).
    private val metricProfile =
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
            heartRateZones = emptyList(),
            ftp = 250,
            powerZones = emptyList(),
        )

    @Test
    fun `distance first by default, arrow on the climb row`() {
        val s = EffortField.previewStates(metricProfile, climbFirst = false).first()
        assertFalse("distance should not carry the arrow", s.primary.startsWith("↗"))
        assertTrue("climb row carries the arrow", s.secondary!!.startsWith("↗"))
    }

    @Test
    fun `the distance reads the same as in Distance Remaining`() {
        val meters = 42_130.0
        val values = mapOf(DataType.Field.DISTANCE_TO_DESTINATION to meters)
        val distance =
            StreamState.Streaming(DataPoint(DataType.Type.DISTANCE_TO_DESTINATION, values))
        val ascent =
            StreamState.Streaming(
                DataPoint(
                    DataType.Type.ELEVATION_REMAINING,
                    mapOf(DataType.Field.ASCENT_REMAINING to 540.0),
                )
            )
        val stacked = EffortField.toFieldState(distance, ascent, metricProfile, climbFirst = false)
        val single = ValueField.toFieldState(distance, ValueKind.DISTANCE_REMAINING, metricProfile)
        assertEquals("42.13", stacked.primary)
        assertEquals(single.primary, stacked.primary)
    }

    @Test
    fun `climb first swaps the rows and keeps the arrow on the climb`() {
        val s = EffortField.previewStates(metricProfile, climbFirst = true).first()
        assertTrue("climb now on top, still carries the arrow", s.primary.startsWith("↗"))
        assertFalse("distance now on the bottom row", s.secondary!!.startsWith("↗"))
    }
}
