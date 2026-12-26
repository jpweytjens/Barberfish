package com.jpweytjens.barberfish.datatype.shared

import android.content.Context
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.extension.lapNumberFrom
import com.jpweytjens.barberfish.extension.streamDataFlow
import com.jpweytjens.barberfish.extension.toErrorFieldState
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * One data field: what it shows during a ride and in a preview, given its settings [C] and the
 * rider's Karoo profile, which holds their units and zones. The field on a ride page and a HUD slot
 * both read this one definition, each with its own settings, so what a field does belongs here and
 * not in the data type that shows it.
 */
interface Field<C> {
    /** The field's id within the extension. Ride pages refer to it, so it never changes. */
    val typeId: String

    /** The field's states during a ride. */
    fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: C,
        profile: UserProfile,
    ): Flow<FieldState>

    /** The states a preview cycles through. */
    fun samples(config: C, profile: UserProfile): List<FieldState>
}

/** A [Field] together with the settings [config] it is shown with. */
data class ConfiguredField<C>(val field: Field<C>, val config: C) {
    /** The field's states during a ride, with these settings. */
    fun live(
        context: Context,
        karooSystem: KarooSystemService,
        profile: UserProfile,
    ): Flow<FieldState> = field.live(context, karooSystem, config, profile)

    /** The states a preview cycles through, with these settings. */
    fun samples(profile: UserProfile): List<FieldState> = field.samples(config, profile)
}

/** Which of the rider's zones a value falls in. */
enum class ZoneType {
    HR,
    POWER,
}

/**
 * A field that shows one number of one Karoo stream as a whole number, in the color of its zone.
 * [value] names the number within [stream]. With [zeroIsNoValue] a zero reads as no value.
 * [secondaryIcon] is drawn beside [icon]. With [lastLap] it shows that there are no laps yet until
 * a lap is finished. [noValue] is the state shown while the stream runs without a value. Its only
 * setting is the color mode.
 */
@Suppress("LongParameterList") // One argument per line of the definition.
fun Field(
    typeId: String,
    label: String,
    icon: Int,
    stream: String,
    value: String,
    zones: ZoneType,
    samples: List<Int>,
    zeroIsNoValue: Boolean = false,
    secondaryIcon: Int? = null,
    lastLap: Boolean = false,
    noValue: (String, Int) -> FieldState = FieldState::notAvailable,
): Field<ZoneColorMode> =
    StreamField(
        typeId,
        label,
        icon,
        stream,
        value,
        zones,
        samples,
        zeroIsNoValue,
        secondaryIcon,
        lastLap,
        noValue,
    )

@Suppress("LongParameterList")
private class StreamField(
    override val typeId: String,
    private val label: String,
    private val icon: Int,
    private val stream: String,
    private val value: String,
    private val zones: ZoneType,
    private val samples: List<Int>,
    private val zeroIsNoValue: Boolean,
    private val secondaryIcon: Int?,
    private val lastLap: Boolean,
    private val noValue: (String, Int) -> FieldState,
) : Field<ZoneColorMode> {
    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: ZoneColorMode,
        profile: UserProfile,
    ): Flow<FieldState> {
        val states = karooSystem.streamDataFlow(stream).map { fieldState(it, config, profile) }
        if (!lastLap) return states
        return combine(states, karooSystem.streamDataFlow(DataType.Type.LAP_NUMBER)) { state, lap ->
            if (lapNumberFrom(lap) <= 1) FieldState.noLapsYet(label, icon) else state
        }
    }

    override fun samples(config: ZoneColorMode, profile: UserProfile): List<FieldState> =
        samples.map {
            valueState(it.toDouble(), config, profile)
        }

    private fun fieldState(
        state: StreamState,
        colorMode: ZoneColorMode,
        profile: UserProfile,
    ): FieldState {
        state.toErrorFieldState(label, icon, FieldState.noSensor(label, icon))?.let {
            return it
        }
        val raw = (state as StreamState.Streaming).dataPoint.values[value]
        return if (raw == null || (zeroIsNoValue && raw <= 0.0)) noValue(label, icon)
        else valueState(raw, colorMode, profile)
    }

    private fun valueState(
        raw: Double,
        colorMode: ZoneColorMode,
        profile: UserProfile,
    ): FieldState {
        val isHr = zones == ZoneType.HR
        val zone =
            if (isHr) hrZone(raw, profile.heartRateZones) else powerZone(raw, profile.powerZones)
        return FieldState(
            raw.toInt().toString(),
            label = label,
            color = zoneFieldColor(zone, colorMode, profile, isHr),
            iconRes = icon,
            secondaryIconRes = secondaryIcon,
            colorMode = colorMode,
        )
    }
}
