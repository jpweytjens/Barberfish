package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.FieldColor
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.SensorRatchet
import com.jpweytjens.barberfish.datatype.shared.ratchet
import com.jpweytjens.barberfish.datatype.shared.resetOnRideEnd
import com.jpweytjens.barberfish.extension.HUDSlotField
import io.hammerhead.karooext.models.RideState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SensorRatchetTest {

    private val noSensor = FieldState.noSensor("HR")
    private val searching = FieldState.searching("HR")
    private val value = FieldState("142", "HR", FieldColor.Default)

    @Test
    fun searchingWithoutMemoryStaysVisible() {
        val ratchet = SensorRatchet()
        assertFalse(ratchet.apply(HUDSlotField.HR, searching).noSensor)
    }

    @Test
    fun noSensorThenSearchingStaysDropped() {
        val ratchet = SensorRatchet()
        ratchet.apply(HUDSlotField.HR, noSensor)
        val shown = ratchet.apply(HUDSlotField.HR, searching)
        assertTrue(shown.noSensor)
        assertEquals("Searching…", shown.primary)
    }

    @Test
    fun valueClearsMemory() {
        val ratchet = SensorRatchet()
        ratchet.apply(HUDSlotField.HR, noSensor)
        assertFalse(ratchet.apply(HUDSlotField.HR, value).noSensor)
        assertFalse(ratchet.apply(HUDSlotField.HR, searching).noSensor)
    }

    @Test
    fun memoryIsSharedAcrossViews() = runTest {
        val ratchet = SensorRatchet()
        flowOf(noSensor).ratchet(HUDSlotField.HR, ratchet).toList()
        assertTrue(flowOf(searching).ratchet(HUDSlotField.HR, ratchet).first().noSensor)
    }

    @Test
    fun fieldsAreIndependent() {
        val ratchet = SensorRatchet()
        ratchet.apply(HUDSlotField.Power, FieldState.noSensor("Power"))
        assertFalse(ratchet.apply(HUDSlotField.HR, searching).noSensor)
    }

    @Test
    fun nonSensorFieldIsNeverMasked() {
        val ratchet = SensorRatchet()
        repeat(3) {
            assertFalse(ratchet.apply(HUDSlotField.Grade, FieldState.searching("Grade")).noSensor)
        }
    }

    @Test
    fun resetClearsMemory() {
        val ratchet = SensorRatchet()
        ratchet.apply(HUDSlotField.HR, noSensor)
        ratchet.reset()
        assertFalse(ratchet.apply(HUDSlotField.HR, searching).noSensor)
    }

    @Test
    fun rideEndResets() = runTest {
        val ratchet = SensorRatchet()
        ratchet.apply(HUDSlotField.HR, noSensor)
        backgroundScope.launch {
            liveView().resetOnRideEnd(flowOf(RideState.Idle), ratchet).collect()
        }
        runCurrent()
        assertFalse(ratchet.apply(HUDSlotField.HR, searching).noSensor)
    }

    @Test
    fun pauseAndRecordingDoNotReset() = runTest {
        val ratchet = SensorRatchet()
        ratchet.apply(HUDSlotField.HR, noSensor)
        val rideStates =
            flowOf(
                RideState.Recording,
                RideState.Paused(auto = true),
                RideState.Paused(auto = false),
            )
        backgroundScope.launch { liveView().resetOnRideEnd(rideStates, ratchet).collect() }
        runCurrent()
        assertTrue(ratchet.apply(HUDSlotField.HR, searching).noSensor)
    }

    /** A view's state flow that stays open, as a live HUD's does. */
    private fun liveView(): Flow<Unit> = flow {
        emit(Unit)
        awaitCancellation()
    }
}
