package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.powerZone
import com.jpweytjens.barberfish.datatype.shared.zoneFieldColor
import com.jpweytjens.barberfish.datatype.shared.zoneFieldLiveFlow
import com.jpweytjens.barberfish.datatype.shared.zoneFieldPreviewFlow
import com.jpweytjens.barberfish.extension.NPFieldConfig
import com.jpweytjens.barberfish.extension.ZoneColorMode
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.streamNPFieldConfig
import com.jpweytjens.barberfish.extension.streamUserProfile
import com.jpweytjens.barberfish.extension.streamZoneConfig
import com.jpweytjens.barberfish.extension.toErrorFieldState
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import kotlinx.coroutines.flow.Flow

class NPField(private val karooSystem: KarooSystemService) :
    BarberfishDataType("barberfish", TYPE_ID) {

    override fun liveFlow(context: Context): Flow<FieldState> =
        zoneFieldLiveFlow(
            configFlow = context.streamNPFieldConfig(),
            profile = karooSystem.streamUserProfile(),
            zones = context.streamZoneConfig(),
            sdkType = DataType.Type.NORMALIZED_POWER,
            karooSystem = karooSystem,
        ) { state, profile, zones, cfg ->
            toFieldState(state, profile, zones, cfg.colorMode)
        }

    override fun previewFlow(context: Context): Flow<FieldState> =
        zoneFieldPreviewFlow(
            configFlow = context.streamNPFieldConfig(),
            profile = karooSystem.streamUserProfile(),
            zones = context.streamZoneConfig(),
            toPreviews = ::previewStates,
        )

    companion object {
        const val TYPE_ID = "np"

        fun toFieldState(
            state: StreamState,
            profile: UserProfile,
            zones: ZoneConfig,
            colorMode: ZoneColorMode,
        ): FieldState {
            state
                .toErrorFieldState(
                    "NP",
                    R.drawable.ic_col_power,
                    FieldState.noSensor("NP", R.drawable.ic_col_power),
                )
                ?.let {
                    return it
                }
            val raw =
                (state as StreamState.Streaming).dataPoint.values[DataType.Field.NORMALIZED_POWER]
                    // Power is streaming but NP is undefined until its 30s window fills.
                    ?: return FieldState.needs30sPower("NP", R.drawable.ic_col_power)
            val zone = powerZone(raw, profile.powerZones)
            val color = zoneFieldColor(zone, colorMode, profile, zones, isHr = false)
            return FieldState(
                raw.toInt().toString(),
                label = "NP",
                color = color,
                iconRes = R.drawable.ic_col_power,
                colorMode = colorMode,
            )
        }

        fun previewStates(
            cfg: NPFieldConfig,
            profile: UserProfile,
            zones: ZoneConfig,
        ): List<FieldState> =
            PreviewRide.npW.map { watts ->
                val zone = powerZone(watts.toDouble(), profile.powerZones)
                val color = zoneFieldColor(zone, cfg.colorMode, profile, zones, isHr = false)
                FieldState(
                    watts.toString(),
                    label = "NP",
                    color = color,
                    iconRes = R.drawable.ic_col_power,
                    colorMode = cfg.colorMode,
                )
            }
    }
}
