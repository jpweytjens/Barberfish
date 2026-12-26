package com.jpweytjens.barberfish.datatype.shared

import io.hammerhead.karooext.models.RideState
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch

/**
 * What is known about the sensors behind the fields this ride, by the field's type id. It holds
 * facts only: what a field or a HUD slot shows for them is its own decision. The memory is shared
 * by every view.
 *
 * It is cleared each time a live HUD view sees the ride state `Idle` ([resetOnRideEnd]): when the
 * ride ends, and also whenever a HUD view opens before a ride starts. Nothing clears it while no
 * HUD view is open, so a ride that ends off the HUD page carries its memory into the next ride
 * until a HUD view opens while `Idle`.
 */
class SensorMemory {
    private val missing = ConcurrentHashMap.newKeySet<String>()

    /** Whether the field [typeId] last said "No sensor", with nothing but searches since. */
    fun isMissing(typeId: String): Boolean = typeId in missing

    /** Records whether the sensor of the field [typeId] is missing. */
    fun setMissing(typeId: String, isMissing: Boolean) {
        if (isMissing) missing.add(typeId) else missing.remove(typeId)
    }

    /** Forgets everything. */
    fun clear() = missing.clear()

    companion object {
        /** The app-wide memory the live fields use. */
        val live = SensorMemory()
    }
}

/**
 * This flow, clearing [memory] each time [rideStates] reports [RideState.Idle]: the ride ended, or
 * none has started yet.
 */
fun <T> Flow<T>.resetOnRideEnd(rideStates: Flow<RideState>, memory: SensorMemory): Flow<T> =
    channelFlow {
        launch { rideStates.collect { if (it is RideState.Idle) memory.clear() } }
        collect { send(it) }
    }
