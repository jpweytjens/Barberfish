package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.datatype.keepMissingDropped
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.SensorMemory
import com.jpweytjens.barberfish.datatype.shared.resetOnRideEnd
import com.jpweytjens.barberfish.datatype.slotState
import com.jpweytjens.barberfish.datatype.typeId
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
class SensorMemoryTest {

    private val noSensor = FieldState.noSensor("HR")
    private val searching = FieldState.searching("HR")
    private val value = FieldState("142", "HR", FieldColor.Default)

    @Test
    fun searchingWithoutMemoryStaysVisible() {
        val memory = SensorMemory()
        assertFalse(memory.slotState(HUDSlotField.HR.typeId, searching).noSensor)
    }

    @Test
    fun noSensorThenSearchingStaysDropped() {
        val memory = SensorMemory()
        memory.slotState(HUDSlotField.HR.typeId, noSensor)
        val shown = memory.slotState(HUDSlotField.HR.typeId, searching)
        assertTrue(shown.noSensor)
        assertEquals("Searching…", shown.primary)
    }

    @Test
    fun valueClearsMemory() {
        val memory = SensorMemory()
        memory.slotState(HUDSlotField.HR.typeId, noSensor)
        assertFalse(memory.slotState(HUDSlotField.HR.typeId, value).noSensor)
        assertFalse(memory.slotState(HUDSlotField.HR.typeId, searching).noSensor)
    }

    @Test
    fun memoryIsSharedAcrossViews() = runTest {
        val memory = SensorMemory()
        flowOf(noSensor).keepMissingDropped(HUDSlotField.HR.typeId, memory).toList()
        assertTrue(
            flowOf(searching).keepMissingDropped(HUDSlotField.HR.typeId, memory).first().noSensor
        )
    }

    @Test
    fun fieldsAreIndependent() {
        val memory = SensorMemory()
        memory.slotState(HUDSlotField.Power.typeId, FieldState.noSensor("Power"))
        assertFalse(memory.slotState(HUDSlotField.HR.typeId, searching).noSensor)
    }

    @Test
    fun nonSensorFieldIsNeverMasked() {
        val memory = SensorMemory()
        repeat(3) {
            assertFalse(
                memory.slotState(HUDSlotField.Grade.typeId, FieldState.searching("Grade")).noSensor
            )
        }
    }

    @Test
    fun resetClearsMemory() {
        val memory = SensorMemory()
        memory.slotState(HUDSlotField.HR.typeId, noSensor)
        memory.clear()
        assertFalse(memory.slotState(HUDSlotField.HR.typeId, searching).noSensor)
    }

    @Test
    fun rideEndResets() = runTest {
        val memory = SensorMemory()
        memory.slotState(HUDSlotField.HR.typeId, noSensor)
        backgroundScope.launch {
            liveView().resetOnRideEnd(flowOf(RideState.Idle), memory).collect()
        }
        runCurrent()
        assertFalse(memory.slotState(HUDSlotField.HR.typeId, searching).noSensor)
    }

    @Test
    fun pauseAndRecordingDoNotReset() = runTest {
        val memory = SensorMemory()
        memory.slotState(HUDSlotField.HR.typeId, noSensor)
        val rideStates =
            flowOf(
                RideState.Recording,
                RideState.Paused(auto = true),
                RideState.Paused(auto = false),
            )
        backgroundScope.launch { liveView().resetOnRideEnd(rideStates, memory).collect() }
        runCurrent()
        assertTrue(memory.slotState(HUDSlotField.HR.typeId, searching).noSensor)
    }

    /** A view's state flow that stays open, as a live HUD's does. */
    private fun liveView(): Flow<Unit> = flow {
        emit(Unit)
        awaitCancellation()
    }
}
