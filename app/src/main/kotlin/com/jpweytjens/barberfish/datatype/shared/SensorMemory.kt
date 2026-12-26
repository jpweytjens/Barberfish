package com.jpweytjens.barberfish.datatype.shared

import io.hammerhead.karooext.models.RideState
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow

/**
 * What is known about the sensors behind the fields this ride, by the field's type id. It holds
 * facts only: what a field or a HUD slot shows for them is its own decision. The memory is shared
 * by every view.
 *
 * The extension clears it when a ride ends ([followRides]), with any view open or none.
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

    /**
     * Clears this memory each time [rideStates] reports [RideState.Idle]: the ride ended, or none
     * has started yet. Returns when [rideStates] ends.
     */
    suspend fun followRides(rideStates: Flow<RideState>) = rideStates.collect {
        if (it is RideState.Idle) clear()
    }

    companion object {
        /** The app-wide memory the live fields use. */
        val live = SensorMemory()
    }
}
