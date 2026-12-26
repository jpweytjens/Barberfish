package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.datatype.shared.DEFAULT_HR_ZONES
import com.jpweytjens.barberfish.datatype.shared.DEFAULT_POWER_ZONES
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.ZoneType
import com.jpweytjens.barberfish.datatype.shared.zoneFieldColor
import com.jpweytjens.barberfish.datatype.shared.zoneLimit
import com.jpweytjens.barberfish.extension.ZoneDisplayMode
import com.jpweytjens.barberfish.extension.streamDataFlow
import com.jpweytjens.barberfish.extension.toErrorFieldState
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** How a [ZoneNumberField] shows its zone: the color mode, and whole zones or tenths. */
data class ZoneNumberConfig(val colorMode: ZoneColorMode, val displayMode: ZoneDisplayMode)

/** A field that shows the number of the zone the rider is in, as the Karoo reports it. */
@Suppress("LongParameterList") // One argument per line of the definition.
class ZoneNumberField(
    override val typeId: String,
    private val label: String,
    private val icon: Int,
    private val stream: String,
    private val value: String,
    private val zones: ZoneType,
    private val samples: List<Double>,
) : Field<ZoneNumberConfig> {
    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: ZoneNumberConfig,
        profile: UserProfile,
    ): Flow<FieldState> = karooSystem.streamDataFlow(stream).map { fieldState(it, config, profile) }

    override fun samples(config: ZoneNumberConfig, profile: UserProfile): List<FieldState> =
        samples.map {
            zoneState(it, config, profile)
        }

    /** What the field shows for one [state] of its stream. */
    fun fieldState(state: StreamState, config: ZoneNumberConfig, profile: UserProfile): FieldState {
        state.toErrorFieldState(label, icon, FieldState.noSensor(label, icon))?.let {
            return it
        }
        val raw = (state as StreamState.Streaming).dataPoint.values[value]
        return if (raw == null) FieldState.notAvailable(label, icon)
        else zoneState(raw, config, profile)
    }

    private fun zoneState(raw: Double, config: ZoneNumberConfig, profile: UserProfile): FieldState {
        val isHr = zones == ZoneType.HR
        val limit =
            if (isHr) zoneLimit(profile.heartRateZones, DEFAULT_HR_ZONES)
            else zoneLimit(profile.powerZones, DEFAULT_POWER_ZONES)
        val zone = raw.toInt().coerceIn(1, limit)
        return FieldState(
            when (config.displayMode) {
                ZoneDisplayMode.INTEGER -> zone.toString()
                ZoneDisplayMode.FLOAT -> "%.1f".format(Locale.ROOT, raw)
            },
            label = label,
            color = zoneFieldColor(zone, config.colorMode, profile, isHr),
            iconRes = icon,
            colorMode = config.colorMode,
        )
    }
}
