package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.Rider
import com.jpweytjens.barberfish.datatype.shared.hrZone
import com.jpweytjens.barberfish.datatype.shared.zoneFieldColor
import com.jpweytjens.barberfish.extension.HRMaxPercentFieldConfig
import com.jpweytjens.barberfish.extension.streamDataFlow
import com.jpweytjens.barberfish.extension.toErrorFieldState
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** The live heart rate as a percentage of the rider's maximum. */
object HRMaxPercentField : Field<HRMaxPercentFieldConfig> {
    override val typeId = "hr-percent-max"

    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: HRMaxPercentFieldConfig,
        rider: Rider,
    ): Flow<FieldState> =
        combine(
            karooSystem.streamDataFlow(DataType.Type.PERCENT_MAX_HR),
            karooSystem.streamDataFlow(DataType.Type.HEART_RATE),
        ) { percentState, hrState ->
            toFieldState(percentState, hrState, config, rider)
        }

    private const val LABEL = "%Max HR"

    private fun toFieldState(
        percentState: StreamState,
        hrState: StreamState,
        config: HRMaxPercentFieldConfig,
        rider: Rider,
    ): FieldState {
        val iconRes = R.drawable.ic_col_hr
        percentState
            .toErrorFieldState(
                LABEL,
                iconRes,
                FieldState.noSensor(LABEL, iconRes),
            )
            ?.let {
                return it
            }
        val percent =
            (percentState as StreamState.Streaming).dataPoint.values[DataType.Field.PERCENT_MAX_HR]
                ?: return FieldState.notAvailable(LABEL, iconRes)
        hrState.toErrorFieldState(LABEL, iconRes, FieldState.noSensor(LABEL, iconRes))?.let {
            return it
        }
        val bpm =
            (hrState as StreamState.Streaming).dataPoint.values[DataType.Field.HEART_RATE]
                ?: return FieldState.notAvailable(LABEL, iconRes)
        val zone = hrZone(bpm, rider.profile.heartRateZones)
        val color =
            zoneFieldColor(zone, config.colorMode, rider.profile, rider.palettes, isHr = true)
        return FieldState(
            "${percent.toInt()}%",
            label = LABEL,
            color = color,
            iconRes = iconRes,
            colorMode = config.colorMode,
        )
    }

    override fun samples(config: HRMaxPercentFieldConfig, rider: Rider): List<FieldState> {
        val maxHr = rider.profile.maxHr.takeIf { it > 0 } ?: 190
        return PreviewRide.hrBpm.map { bpm ->
            val zone = hrZone(bpm.toDouble(), rider.profile.heartRateZones)
            val color =
                zoneFieldColor(zone, config.colorMode, rider.profile, rider.palettes, isHr = true)
            val percent = (bpm * 100.0 / maxHr).toInt()
            FieldState(
                "$percent%",
                label = LABEL,
                color = color,
                iconRes = R.drawable.ic_col_hr,
                colorMode = config.colorMode,
            )
        }
    }
}
