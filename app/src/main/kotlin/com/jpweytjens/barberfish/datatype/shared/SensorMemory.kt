package com.jpweytjens.barberfish.datatype.shared

import io.hammerhead.karooext.models.RideState
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** A total as its sensor last reported it, in the lap [lap], or null when the lap is not kept. */
data class LastTotal(val value: Double, val lap: Int?)

/**
 * What is known about the sensors behind the fields this ride, by the field's type id. It holds
 * facts only: what a field or a HUD slot shows for them is its own decision. The memory is shared
 * by every view.
 *
 * The extension clears it between rides ([followRides]), with any view open or none.
 */
class SensorMemory {
    private val missing = ConcurrentHashMap.newKeySet<String>()
    private val lastTotals = MutableStateFlow<Map<String, LastTotal>>(emptyMap())

    /** The last totals by field type id. A flow, so a field on screen notices they are cleared. */
    val totals: StateFlow<Map<String, LastTotal>> = lastTotals.asStateFlow()

    /** Records [total] as the last one of the field [typeId]. */
    fun remember(typeId: String, total: LastTotal) = lastTotals.update { it + (typeId to total) }

    /** Whether the field [typeId] last said "No sensor", with nothing but searches since. */
    fun isMissing(typeId: String): Boolean = typeId in missing

    /** Records whether the sensor of the field [typeId] is missing. */
    fun setMissing(typeId: String, isMissing: Boolean) {
        if (isMissing) missing.add(typeId) else missing.remove(typeId)
    }

    /** Forgets everything. */
    fun clear() {
        missing.clear()
        lastTotals.value = emptyMap()
    }

    /**
     * Clears this memory each time [rideStates] reports [RideState.Idle]: the ride ended, or none
     * has started yet. A total can still arrive after that, so the totals are cleared once more
     * when a ride starts. The missing sensors are not: their dropped columns would come back as
     * "Searching…". Returns when [rideStates] ends.
     */
    suspend fun followRides(rideStates: Flow<RideState>) {
        var idle = false
        rideStates.collect { state ->
            val wasIdle = idle
            idle = state is RideState.Idle
            if (idle) clear() else if (wasIdle) lastTotals.value = emptyMap()
        }
    }

    companion object {
        /** The app-wide memory the live fields use. */
        val live = SensorMemory()
    }
}
