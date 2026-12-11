package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.DEFAULT_HR_ZONES
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.zoneFieldColor
import com.jpweytjens.barberfish.datatype.shared.zoneFieldLiveFlow
import com.jpweytjens.barberfish.datatype.shared.zoneFieldPreviewFlow
import com.jpweytjens.barberfish.datatype.shared.zoneLimit
import com.jpweytjens.barberfish.extension.HRZoneFieldConfig
import com.jpweytjens.barberfish.extension.ZoneColorMode
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.ZoneDisplayMode
import com.jpweytjens.barberfish.extension.streamHRZoneFieldConfig
import com.jpweytjens.barberfish.extension.streamUserProfile
import com.jpweytjens.barberfish.extension.streamZoneConfig
import com.jpweytjens.barberfish.extension.toErrorFieldState
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import java.util.Locale
import kotlinx.coroutines.flow.Flow

class HRZoneField(private val karooSystem: KarooSystemService) :
    BarberfishDataType("barberfish", TYPE_ID) {

    companion object {
        const val TYPE_ID = "hr-zone"

        private const val LABEL = "HR Zone"

        fun toFieldState(
            state: StreamState,
            profile: UserProfile,
            zones: ZoneConfig,
            colorMode: ZoneColorMode,
            displayMode: ZoneDisplayMode,
        ): FieldState {
            val iconRes = R.drawable.ic_col_hr
            state.toErrorFieldState(LABEL, iconRes, FieldState.noSensor(LABEL, iconRes))?.let {
                return it
            }
            val raw =
                (state as StreamState.Streaming).dataPoint.values[DataType.Field.HR_ZONE]
                    ?: return FieldState.notAvailable(LABEL, iconRes)
            val zoneInt =
                raw.toInt().coerceIn(1, zoneLimit(profile.heartRateZones, DEFAULT_HR_ZONES))
            val value =
                when (displayMode) {
                    ZoneDisplayMode.INTEGER -> zoneInt.toString()
                    ZoneDisplayMode.FLOAT -> "%.1f".format(Locale.ROOT, raw)
                }
            val color = zoneFieldColor(zoneInt, colorMode, profile, zones, isHr = true)
            return FieldState(
                value,
                label = LABEL,
                color = color,
                iconRes = iconRes,
                colorMode = colorMode,
            )
        }

        fun previewStates(
            cfg: HRZoneFieldConfig,
            profile: UserProfile,
            zones: ZoneConfig,
        ): List<FieldState> =
            PreviewRide.hrZone.map { raw ->
                val zoneInt =
                    raw.toInt().coerceIn(1, zoneLimit(profile.heartRateZones, DEFAULT_HR_ZONES))
                val value =
                    when (cfg.zoneDisplayMode) {
                        ZoneDisplayMode.INTEGER -> zoneInt.toString()
                        ZoneDisplayMode.FLOAT -> "%.1f".format(Locale.ROOT, raw)
                    }
                val color = zoneFieldColor(zoneInt, cfg.colorMode, profile, zones, isHr = true)
                FieldState(
                    value,
                    label = LABEL,
                    color = color,
                    iconRes = R.drawable.ic_col_hr,
                    colorMode = cfg.colorMode,
                )
            }
    }

    override fun liveFlow(context: Context): Flow<FieldState> =
        zoneFieldLiveFlow(
            configFlow = context.streamHRZoneFieldConfig(),
            profile = karooSystem.streamUserProfile(),
            zones = context.streamZoneConfig(),
            sdkType = DataType.Type.HR_ZONE,
            karooSystem = karooSystem,
        ) { state, profile, zones, cfg ->
            toFieldState(state, profile, zones, cfg.colorMode, cfg.zoneDisplayMode)
        }

    override fun previewFlow(context: Context): Flow<FieldState> =
        zoneFieldPreviewFlow(
            configFlow = context.streamHRZoneFieldConfig(),
            profile = karooSystem.streamUserProfile(),
            zones = context.streamZoneConfig(),
            toPreviews = ::previewStates,
        )
}
