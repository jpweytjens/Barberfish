package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.color.targetThresholdColor
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.Rider
import com.jpweytjens.barberfish.datatype.shared.UnitConversion
import com.jpweytjens.barberfish.extension.SpeedFieldConfig
import com.jpweytjens.barberfish.extension.SpeedSmoothingStream
import com.jpweytjens.barberfish.extension.SpeedThresholdSource
import com.jpweytjens.barberfish.extension.streamDataFlow
import com.jpweytjens.barberfish.extension.toErrorFieldState
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private const val WARMUP_MS = 30_000.0

// The running average as a speed threshold in display units, or 0.0 (coloring off) during warmup.
// Warmup gate: ELAPSED_TIME (moving time) >= 30 s. ELAPSED_TIME excludes paused
// time, so 30 s cumulative motion means the rider has actually moved — handles both
// "first move" and "warmup elapsed" with one stateless check. Used regardless of
// whether the source is total or moving avg.
internal fun averageThreshold(
    averageRawMs: Double,
    warmupTimeMs: Double,
    profile: UserProfile,
): Double =
    if (warmupTimeMs >= WARMUP_MS) UnitConversion.SPEED.apply(averageRawMs, profile) else 0.0

/** The live speed, colored against its threshold. */
object SpeedField : Field<SpeedFieldConfig> {
    override val typeId = "speed"

    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: SpeedFieldConfig,
        rider: Rider,
    ): Flow<FieldState> {
        val profile = rider.profile
        val liveFlow = karooSystem.streamDataFlow(config.smoothing.typeId)
        val threshold = config.threshold
        fun fieldState(state: StreamState, threshDisplay: Double) =
            toFieldState(
                state,
                profile,
                config.smoothing,
                threshDisplay,
                threshold.rangePercentBelow,
                threshold.rangePercentAbove,
                config.colorMode,
            )
        return when (threshold.source) {
            SpeedThresholdSource.FIXED -> {
                val threshDisplay = UnitConversion.SPEED.toDisplay(threshold.thresholdKph, profile)
                liveFlow.map { state -> fieldState(state, threshDisplay) }
            }
            SpeedThresholdSource.AVG_TOTAL,
            SpeedThresholdSource.AVG_MOVING -> {
                val includePaused = threshold.source == SpeedThresholdSource.AVG_TOTAL
                val avgFlow = AvgSpeedField.avgSpeedRawMsFlow(karooSystem, includePaused)
                val elapsedFlow =
                    karooSystem.streamDataFlow(DataType.Type.ELAPSED_TIME).map { state ->
                        (state as? StreamState.Streaming)
                            ?.dataPoint
                            ?.values
                            ?.get(DataType.Field.ELAPSED_TIME) ?: 0.0
                    }
                combine(liveFlow, avgFlow, elapsedFlow) { state, avgRawMs, warmupTimeMs ->
                    fieldState(state, averageThreshold(avgRawMs, warmupTimeMs, profile))
                }
            }
        }
    }

    /**
     * One state from the speed stream; a [threshDisplay] of 0, in display units, colors nothing.
     */
    fun toFieldState(
        state: StreamState,
        profile: UserProfile,
        smoothing: SpeedSmoothingStream,
        threshDisplay: Double = 0.0,
        rangePercentBelow: Double = 10.0,
        rangePercentAbove: Double = 10.0,
        colorMode: ZoneColorMode = ZoneColorMode.TEXT,
    ): FieldState {
        val label =
            if (smoothing == SpeedSmoothingStream.S0) "Speed" else "${smoothing.label} Speed"
        state.toErrorFieldState(label, R.drawable.ic_col_speed)?.let {
            return it
        }
        val raw =
            (state as StreamState.Streaming).dataPoint.values[smoothing.fieldId]
                ?: return FieldState.notAvailable(label, R.drawable.ic_col_speed)
        val converted = UnitConversion.SPEED.apply(raw, profile)
        val color =
            targetThresholdColor(
                converted = converted,
                threshDisplay = threshDisplay,
                rangePercentBelow = rangePercentBelow,
                rangePercentAbove = rangePercentAbove,
            )
        return FieldState(
            "%.1f".format(Locale.ROOT, converted),
            label = label,
            color = color,
            iconRes = R.drawable.ic_col_speed,
            colorMode = colorMode,
        )
    }

    override fun samples(config: SpeedFieldConfig, rider: Rider): List<FieldState> {
        val label =
            if (config.smoothing == SpeedSmoothingStream.S0) "Speed"
            else "${config.smoothing.label} Speed"
        // Center the preview around the configured threshold (or a synthetic 25 km/h
        // when source != FIXED) so red→green transitions are visible in the config
        // preview. The warmup gate is intentionally NOT applied here — it would
        // suppress all coloring and defeat the point of the preview.
        val centerKph =
            when (config.threshold.source) {
                SpeedThresholdSource.FIXED ->
                    if (config.threshold.thresholdKph > 0.0) config.threshold.thresholdKph else 25.0
                SpeedThresholdSource.AVG_TOTAL,
                SpeedThresholdSource.AVG_MOVING -> 25.0
            }
        val threshDisplay = UnitConversion.SPEED.toDisplay(centerKph, rider.profile)
        val offsets = listOf(-0.15, -0.08, -0.03, 0.03, 0.08, 0.15)
        return offsets.map { pct ->
            val rawMs = centerKph * (1.0 + pct) / 3.6
            val converted = UnitConversion.SPEED.apply(rawMs, rider.profile)
            val color =
                if (
                    config.threshold.source == SpeedThresholdSource.FIXED &&
                        config.threshold.thresholdKph <= 0.0
                ) {
                    FieldColor.Default
                } else {
                    targetThresholdColor(
                        converted = converted,
                        threshDisplay = threshDisplay,
                        rangePercentBelow = config.threshold.rangePercentBelow,
                        rangePercentAbove = config.threshold.rangePercentAbove,
                    )
                }
            FieldState(
                "%.1f".format(Locale.ROOT, converted),
                label = label,
                color = color,
                iconRes = R.drawable.ic_col_speed,
                colorMode = config.colorMode,
            )
        }
    }
}
