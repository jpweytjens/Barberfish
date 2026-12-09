package com.jpweytjens.barberfish.extension

import com.jpweytjens.barberfish.datatype.shared.MovingState
import com.jpweytjens.barberfish.datatype.shared.RideReadings
import com.jpweytjens.barberfish.log.LogComponent
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import timber.log.Timber

/** The debug log, tagged for the ride's moving time and distance. */
internal val rideLog: Timber.Tree
    get() = Timber.tag(LogComponent.RIDE.key)

private fun seconds(ms: Double): Long = (ms / 1_000).roundToLong()

/** The moving time and distance the tracking starts from, or none. */
internal fun restoredMessage(state: MovingState?): String =
    if (state == null) "restored none"
    else
        "restored moving_time_s=${seconds(state.movingTimeMs)} " +
            "moving_distance_m=${state.movingDistanceM.roundToLong()}"

/** These readings, logging the first that is not null. */
internal fun Flow<RideReadings?>.loggingFirst(): Flow<RideReadings?> = flow {
    var logged = false
    collect { readings ->
        if (readings != null && !logged) {
            logged = true
            rideLog.i(
                "first readings recording_time_s=${seconds(readings.recordingTimeMs)} " +
                    "distance_m=${readings.distanceM.roundToLong()}"
            )
        }
        emit(readings)
    }
}
