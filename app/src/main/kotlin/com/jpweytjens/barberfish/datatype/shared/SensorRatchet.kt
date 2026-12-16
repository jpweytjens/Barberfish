package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.log.LogComponent
import io.hammerhead.karooext.models.RideState
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Remembers which HUD slot fields showed "No sensor" this ride, so their columns stay dropped.
 *
 * The Karoo restarts a sensor search after some pauses, and at times without one, and reports
 * `NotAvailable` again only 120 s later. Without this memory a dropped column would come back as
 * "Searching…" for those 2 minutes each time. A remembered field's "Searching…" is marked
 * [FieldState.noSensor], so the HUD keeps dropping it; any other state clears the memory. The
 * memory is shared by every HUD view. It is cleared each time a live HUD view sees the ride state
 * `Idle` ([resetOnRideEnd]): when the ride ends, and also whenever a HUD view opens before a ride
 * starts. Nothing clears it while no HUD view is open, so a ride that ends off the HUD page carries
 * its memory into the next ride until a HUD view opens while `Idle`. A reset that comes too often
 * costs one 2-minute "Searching…", so the reset errs on the side of firing.
 */
class SensorRatchet {
    private val missing = ConcurrentHashMap.newKeySet<HUDSlotField>()

    fun apply(field: HUDSlotField, state: FieldState): FieldState =
        when (state.kind()) {
            FieldStateKind.NO_SENSOR -> state.also { missing.add(field) }
            FieldStateKind.SEARCHING ->
                if (field in missing) {
                    Timber.tag(LogComponent.FIELD.key).i("ratchet field=$field held")
                    state.copy(noSensor = true)
                } else {
                    state
                }
            else -> state.also { missing.remove(field) }
        }

    fun reset() = missing.clear()

    companion object {
        /** The app-wide memory the live HUD uses. */
        val live = SensorRatchet()
    }
}

/** This slot's states, with "Searching…" kept dropped while [field]'s sensor is missing. */
fun Flow<FieldState>.ratchet(field: HUDSlotField, ratchet: SensorRatchet): Flow<FieldState> = map {
    ratchet.apply(field, it)
}

/**
 * This flow, clearing [ratchet] each time [rideStates] reports [RideState.Idle]: the ride ended, or
 * none has started yet.
 */
fun <T> Flow<T>.resetOnRideEnd(rideStates: Flow<RideState>, ratchet: SensorRatchet): Flow<T> =
    channelFlow {
        launch { rideStates.collect { if (it is RideState.Idle) ratchet.reset() } }
        collect { send(it) }
    }
