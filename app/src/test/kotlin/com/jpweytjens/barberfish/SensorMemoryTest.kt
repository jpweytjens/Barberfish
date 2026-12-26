package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.datatype.keepMissingDropped
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.LastTotal
import com.jpweytjens.barberfish.datatype.shared.SensorMemory
import com.jpweytjens.barberfish.datatype.slotState
import com.jpweytjens.barberfish.datatype.typeId
import com.jpweytjens.barberfish.extension.HUDSlotField
import io.hammerhead.karooext.models.RideState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
        memory.followRides(flowOf(RideState.Idle))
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
        memory.followRides(rideStates)
        assertTrue(memory.slotState(HUDSlotField.HR.typeId, searching).noSensor)
    }

    @Test
    fun aRideThatStartsClearsTheTotalsAndKeepsTheMissing() = runTest {
        val memory = SensorMemory()
        memory.followRides(
            flow {
                emit(RideState.Idle)
                memory.remember("max-hr", LastTotal(172.0, lap = null))
                memory.setMissing("hr", true)
                emit(RideState.Recording)
            }
        )
        assertEquals(emptyMap<String, LastTotal>(), memory.totals.value)
        assertTrue(memory.isMissing("hr"))
    }

    @Test
    fun aRideThatGoesOnKeepsTheTotals() = runTest {
        val memory = SensorMemory()
        val total = LastTotal(172.0, lap = null)
        memory.remember("max-hr", total)
        memory.followRides(
            flowOf(RideState.Recording, RideState.Paused(auto = false), RideState.Recording)
        )
        assertEquals(mapOf("max-hr" to total), memory.totals.value)
    }
}
