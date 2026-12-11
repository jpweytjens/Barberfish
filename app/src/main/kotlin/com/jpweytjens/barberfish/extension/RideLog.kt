package com.jpweytjens.barberfish.extension

import com.jpweytjens.barberfish.datatype.shared.MovingState
import com.jpweytjens.barberfish.datatype.shared.MovingTimeAndDistance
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
            val message =
                "first readings recording_time_s=${seconds(readings.recordingTimeMs)} " +
                    "distance_m=${readings.distanceM.roundToLong()}"
            rideLog.i(message)
        }
        emit(readings)
    }
}

// 150 km/h: no ride averages this while moving, so a higher moving average means the moving time
// or distance behind it is wrong.
private const val IMPLAUSIBLE_SPEED_KMH = 150.0
private const val KMH_PER_MS = 3.6

/**
 * These pairs, warning when the average speed they imply crosses above 150 km/h: once per crossing,
 * not once a second while it stays above. The speed is written in km/h whatever the rider's units.
 */
internal fun Flow<MovingTimeAndDistance?>.warningImplausibleSpeed(): Flow<MovingTimeAndDistance?> =
    flow {
        var above = false
        collect { pair ->
            val kmh =
                pair
                    ?.takeIf { it.timeMs > 0 }
                    ?.let { it.distanceM / it.timeMs * 1_000 * KMH_PER_MS }
            if (pair != null && kmh != null && kmh > IMPLAUSIBLE_SPEED_KMH) {
                if (!above) {
                    val message =
                        "implausible avg speed avg_speed_kmh=${kmh.roundToLong()} " +
                            "moving_time_s=${seconds(pair.timeMs)} " +
                            "moving_distance_m=${pair.distanceM.roundToLong()}"
                    rideLog.w(message)
                }
                above = true
            } else {
                above = false
            }
            emit(pair)
        }
    }
