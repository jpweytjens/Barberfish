package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.cyclePreview
import com.jpweytjens.barberfish.datatype.shared.powerZone
import com.jpweytjens.barberfish.datatype.shared.zoneFieldColor
import com.jpweytjens.barberfish.extension.LapPowerFieldConfig
import com.jpweytjens.barberfish.extension.ZoneColorMode
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.lapNumberFrom
import com.jpweytjens.barberfish.extension.streamDataFlow
import com.jpweytjens.barberfish.extension.streamLapPowerFieldConfig
import com.jpweytjens.barberfish.extension.streamUserProfile
import com.jpweytjens.barberfish.extension.streamZoneConfig
import com.jpweytjens.barberfish.extension.toErrorFieldState
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class LapPowerField(
    private val karooSystem: KarooSystemService,
    private val isLastLap: Boolean,
) : BarberfishDataType("barberfish", typeId(isLastLap)) {

    private val sdkType =
        if (isLastLap) DataType.Type.AVERAGE_POWER_LAST_LAP else DataType.Type.POWER_LAP

    override fun liveFlow(context: Context): Flow<FieldState> =
        combine(
                context.streamLapPowerFieldConfig(isLastLap),
                karooSystem.streamUserProfile(),
                context.streamZoneConfig(),
            ) { cfg, profile, zones ->
                Triple(cfg, profile, zones)
            }
            .flatMapLatest { (cfg, profile, zones) ->
                combine(
                        karooSystem.streamDataFlow(sdkType),
                        karooSystem.streamDataFlow(DataType.Type.LAP_NUMBER),
                    ) { state, lapState ->
                        state to lapNumberFrom(lapState)
                    }
                    .map { (state, lapNumber) ->
                        toFieldState(state, profile, zones, cfg.colorMode, isLastLap, lapNumber)
                    }
            }

    override fun previewFlow(context: Context): Flow<FieldState> =
        combine(
                context.streamLapPowerFieldConfig(isLastLap),
                karooSystem.streamUserProfile(),
                context.streamZoneConfig(),
            ) { cfg, profile, zones ->
                Triple(cfg, profile, zones)
            }
            .flatMapLatest { (cfg, profile, zones) ->
                cyclePreview(previewStates(cfg, profile, zones, isLastLap))
            }

    companion object {
        fun typeId(isLastLap: Boolean): String = if (isLastLap) "last-lap-power" else "lap-power"

        fun toFieldState(
            state: StreamState,
            profile: UserProfile,
            zones: ZoneConfig,
            colorMode: ZoneColorMode,
            isLastLap: Boolean,
            lapNumber: Int = 0,
        ): FieldState {
            val label = if (isLastLap) "LL Avg Power" else "Lap Avg Power"
            val iconRes = if (isLastLap) R.drawable.ic_last_lap else R.drawable.ic_lap
            if (isLastLap && lapNumber <= 1) return FieldState.noLapsYet(label, iconRes)
            state.toErrorFieldState(label, iconRes, FieldState.noSensor(label, iconRes))?.let {
                return it
            }
            val raw =
                (state as StreamState.Streaming).dataPoint.values[DataType.Field.AVERAGE_POWER]
                    ?: return FieldState.notAvailable(label, iconRes)
            val zone = powerZone(raw, profile.powerZones)
            val color = zoneFieldColor(zone, colorMode, profile, zones, isHr = false)
            return FieldState(
                raw.toInt().toString(),
                label = label,
                color = color,
                iconRes = iconRes,
                secondaryIconRes = R.drawable.ic_avg_power,
                colorMode = colorMode,
            )
        }

        fun previewStates(
            cfg: LapPowerFieldConfig,
            profile: UserProfile,
            zones: ZoneConfig,
            isLastLap: Boolean,
        ): List<FieldState> {
            val label = if (isLastLap) "LL Avg Power" else "Lap Avg Power"
            val iconRes = if (isLastLap) R.drawable.ic_last_lap else R.drawable.ic_lap
            val wattsList = if (isLastLap) PreviewRide.lastLapPowerW else PreviewRide.lapPowerW
            return wattsList.map { watts ->
                val zone = powerZone(watts.toDouble(), profile.powerZones)
                val color = zoneFieldColor(zone, cfg.colorMode, profile, zones, isHr = false)
                FieldState(
                    watts.toString(),
                    label = label,
                    color = color,
                    iconRes = iconRes,
                    secondaryIconRes = R.drawable.ic_avg_power,
                    colorMode = cfg.colorMode,
                )
            }
        }
    }
}
