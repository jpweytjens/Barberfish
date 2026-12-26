package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.color.minMaxThresholdColor
import com.jpweytjens.barberfish.color.targetThresholdColor
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.extension.CadenceFieldConfig
import com.jpweytjens.barberfish.extension.CadenceSmoothingStream
import com.jpweytjens.barberfish.extension.CadenceThresholdConfig
import com.jpweytjens.barberfish.extension.ThresholdMode
import com.jpweytjens.barberfish.extension.streamDataFlow
import com.jpweytjens.barberfish.extension.toErrorFieldState
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal fun cadenceFieldColor(rpm: Double, cfg: CadenceThresholdConfig): FieldColor =
    when (cfg.mode) {
        ThresholdMode.TARGET ->
            targetThresholdColor(
                converted = rpm,
                threshDisplay = cfg.thresholdRpm,
                rangePercentBelow = cfg.rangePercentBelow,
                rangePercentAbove = cfg.rangePercentAbove,
            )
        ThresholdMode.MIN_MAX ->
            minMaxThresholdColor(
                value = rpm,
                min = cfg.minRpm,
                max = cfg.maxRpm,
                rangePercentBelow = cfg.rangePercentBelow,
                rangePercentAbove = cfg.rangePercentAbove,
            )
    }

/** The live cadence, colored by its target or range. */
object CadenceField : Field<CadenceFieldConfig> {
    override val typeId = "cadence"

    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: CadenceFieldConfig,
        profile: UserProfile,
    ): Flow<FieldState> =
        karooSystem.streamDataFlow(config.smoothing.typeId).map { state ->
            toFieldState(state, config.smoothing, config.threshold, config.colorMode)
        }

    private fun cadenceLabel(smoothing: CadenceSmoothingStream) =
        if (smoothing == CadenceSmoothingStream.S0) "Cadence" else "${smoothing.label} Cad"

    private fun toFieldState(
        state: StreamState,
        smoothing: CadenceSmoothingStream,
        threshold: CadenceThresholdConfig,
        colorMode: ZoneColorMode,
    ): FieldState {
        val label = cadenceLabel(smoothing)
        state
            .toErrorFieldState(
                label,
                R.drawable.ic_cadence,
                FieldState.noSensor(label, R.drawable.ic_cadence),
            )
            ?.let {
                return it
            }
        val raw =
            (state as StreamState.Streaming).dataPoint.values[smoothing.fieldId]
                ?: return FieldState.notAvailable(label, R.drawable.ic_cadence)
        return FieldState(
            raw.toInt().toString(),
            label = label,
            color = cadenceFieldColor(raw, threshold),
            iconRes = R.drawable.ic_cadence,
            colorMode = colorMode,
        )
    }

    private fun isThresholdActive(cfg: CadenceThresholdConfig): Boolean =
        when (cfg.mode) {
            ThresholdMode.TARGET -> cfg.thresholdRpm > 0.0
            ThresholdMode.MIN_MAX -> cfg.minRpm != null || cfg.maxRpm != null
        }

    override fun samples(config: CadenceFieldConfig, profile: UserProfile): List<FieldState> {
        val label = cadenceLabel(config.smoothing)
        if (!isThresholdActive(config.threshold)) {
            return PreviewRide.cadenceRpm.map { rpm ->
                FieldState(
                    rpm.toString(),
                    label = label,
                    color = FieldColor.Default,
                    iconRes = R.drawable.ic_cadence,
                    colorMode = config.colorMode,
                )
            }
        }
        val centerRpm =
            when (config.threshold.mode) {
                ThresholdMode.TARGET -> config.threshold.thresholdRpm
                ThresholdMode.MIN_MAX -> {
                    val min = config.threshold.minRpm
                    val max = config.threshold.maxRpm
                    when {
                        min != null && max != null -> (min + max) / 2.0
                        min != null -> min
                        max != null -> max
                        else -> 90.0
                    }
                }
            }
        val offsets = listOf(-0.15, -0.08, -0.03, 0.03, 0.08, 0.15)
        return offsets.map { pct ->
            val rpm = centerRpm * (1.0 + pct)
            FieldState(
                rpm.toInt().toString(),
                label = label,
                color = cadenceFieldColor(rpm, config.threshold),
                iconRes = R.drawable.ic_cadence,
                colorMode = config.colorMode,
            )
        }
    }
}
