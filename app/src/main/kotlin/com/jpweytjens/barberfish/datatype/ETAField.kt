package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.datatype.shared.AvgSpeedPrior
import com.jpweytjens.barberfish.datatype.shared.ETAInput
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.computeRidingETA
import com.jpweytjens.barberfish.datatype.shared.initETAState
import com.jpweytjens.barberfish.datatype.shared.updateETAState
import com.jpweytjens.barberfish.extension.ETAConfig
import com.jpweytjens.barberfish.extension.TimeFormat
import com.jpweytjens.barberfish.extension.streamDataFlow
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold

enum class ETAKind(val typeId: String, val label: String, val iconRes: Int) {
    REMAINING_RIDE_TIME("remaining-ride-time", "Ride\nTime", R.drawable.ic_time_to_dest),
    TIME_TO_DESTINATION("time-to-destination", "To\nDest", R.drawable.ic_time_to_dest),
    TIME_OF_ARRIVAL("time-of-arrival", "ETA", R.drawable.ic_time_to_dest),
}

private data class RawETA(
    val distRiddenM: Double,
    val elapsedMs: Double,
    val distToDestM: Double?,
    val pausedMs: Double,
)

/** What an [ETAField] needs of the settings: the estimate's own, and how a duration is written. */
data class ETAFieldConfig(val eta: ETAConfig, val format: TimeFormat)

/** The riding time left, the time to the destination, or the time of arrival. */
data class ETAField(private val kind: ETAKind) : Field<ETAFieldConfig> {
    override val typeId = kind.typeId

    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: ETAFieldConfig,
        profile: UserProfile,
    ): Flow<FieldState> {
        val prior = AvgSpeedPrior(speedKph = config.eta.priorSpeedKph)

        val rawFlow =
            combine(
                karooSystem.streamDataFlow(DataType.Type.DISTANCE).map {
                    extractRawDouble(it, DataType.Field.DISTANCE)
                },
                karooSystem.streamDataFlow(DataType.Type.ELAPSED_TIME).map {
                    extractRawDouble(it, DataType.Field.ELAPSED_TIME)
                },
                karooSystem.streamDataFlow(DataType.Type.DISTANCE_TO_DESTINATION).map {
                    extractDistToDest(it)
                },
                karooSystem.streamDataFlow(DataType.Type.PAUSED_TIME).map {
                    extractRawDouble(it, DataType.Field.PAUSED_TIME)
                },
            ) { distM, elapsedMs, distToDest, pausedMs ->
                RawETA(distM, elapsedMs, distToDest, pausedMs)
            }

        return rawFlow
            .runningFold(Triple(initETAState(prior), null as ETAInput?, null as RawETA?)) {
                (state, _, _),
                raw ->
                val input =
                    ETAInput(
                        distanceRiddenM = raw.distRiddenM,
                        elapsedTimeMs = raw.elapsedMs,
                        distanceToDestM = raw.distToDestM ?: 0.0,
                        pausedTimeMs = raw.pausedMs,
                        prior = prior,
                    )
                Triple(updateETAState(input, state), input, raw)
            }
            .map { (state, input, raw) ->
                if (raw == null || raw.distToDestM == null || input == null) {
                    return@map FieldState.noRoute(kind.label, kind.iconRes)
                }

                fieldState(computeRidingETA(input, state), raw.pausedMs, config.format)
            }
    }

    private fun fieldState(ridingEtaSec: Long, pausedMs: Double, format: TimeFormat): FieldState {
        val pausedSec = (pausedMs / 1000.0).toLong()
        val displayValue =
            when {
                ridingEtaSec < 0 -> "--"
                kind == ETAKind.REMAINING_RIDE_TIME -> formatTime(ridingEtaSec, format)
                kind == ETAKind.TIME_TO_DESTINATION -> formatTime(ridingEtaSec + pausedSec, format)
                else -> formatClockTime(ridingEtaSec + pausedSec)
            }
        return FieldState(
            primary = displayValue,
            label = kind.label,
            color = FieldColor.Default,
            iconRes = kind.iconRes,
        )
    }

    override fun samples(config: ETAFieldConfig, profile: UserProfile): List<FieldState> {
        val durations = listOf(1665L, 5025L, 37425L)
        return durations.map { sec ->
            val displayValue =
                when (kind) {
                    ETAKind.REMAINING_RIDE_TIME -> formatTime(sec, config.format)
                    ETAKind.TIME_TO_DESTINATION -> formatTime(sec, config.format)
                    ETAKind.TIME_OF_ARRIVAL -> formatTimeOfDay(PreviewRide.clockS + sec)
                }
            FieldState(
                primary = displayValue,
                label = kind.label,
                color = FieldColor.Default,
                iconRes = kind.iconRes,
            )
        }
    }

    companion object {
        private fun extractRawDouble(state: StreamState, fieldKey: String): Double =
            (state as? StreamState.Streaming)?.dataPoint?.values?.get(fieldKey) ?: 0.0

        private fun extractDistToDest(state: StreamState): Double? {
            val streaming = state as? StreamState.Streaming ?: return null
            val onRoute = streaming.dataPoint.values[DataType.Field.ON_ROUTE]
            if (onRoute != null && onRoute == 0.0) return null
            return streaming.dataPoint.values[DataType.Field.DISTANCE_TO_DESTINATION]
        }

        private fun formatClockTime(secondsFromNow: Long): String {
            val cal = Calendar.getInstance().apply { timeInMillis += secondsFromNow * 1000 }
            return formatTimeOfDay(
                cal.get(Calendar.HOUR_OF_DAY) * 3600L + cal.get(Calendar.MINUTE) * 60L
            )
        }

        private fun formatTimeOfDay(secondsSinceMidnight: Long): String {
            val s = secondsSinceMidnight % 86400L
            return "%d:%02d".format(Locale.ROOT, s / 3600L, s % 3600L / 60L)
        }
    }
}
