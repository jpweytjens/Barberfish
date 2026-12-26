package com.jpweytjens.barberfish.datatype.shared

import android.content.Context
import com.jpweytjens.barberfish.color.FieldColor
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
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

/** How long a total stays true once its sensor is out of reach. */
enum class Hold {
    /** Until the ride ends. */
    RIDE,

    /** Until the lap ends. */
    LAP,
}

/**
 * A field that shows one number of one Karoo stream as a whole number, in the color of its zone.
 * [value] names the number within [stream]. With [zeroIsNoValue] a zero reads as no value.
 * [secondaryIcon] is drawn beside [icon]. With [lastLap] it shows that there are no laps yet until
 * a lap is finished. With [hold] the last number stays, in grey, while its sensor is out of reach:
 * for a total, never for a live value. [noValue] is the state shown while the stream runs without a
 * value. Its only setting is the color mode.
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
    hold: Hold? = null,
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
        hold,
        noValue,
    )

/** What [lapNumberFrom] gives while the lap is not known. No total is kept for it. */
private const val UNKNOWN_LAP = 0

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
    private val hold: Hold?,
    private val noValue: (String, Int) -> FieldState,
) : Field<ZoneColorMode> {
    override fun live(
        context: Context,
        karooSystem: KarooSystemService,
        config: ZoneColorMode,
        profile: UserProfile,
    ): Flow<FieldState> {
        val states = karooSystem.streamDataFlow(stream)
        return when {
            hold != null -> held(hold, states, karooSystem, config, profile)
            lastLap ->
                combine(states, karooSystem.streamDataFlow(DataType.Type.LAP_NUMBER)) { state, lap
                    ->
                    if (lapNumberFrom(lap) <= 1) FieldState.noLapsYet(label, icon)
                    else fieldState(state, config, profile)
                }
            else -> states.map { fieldState(it, config, profile) }
        }
    }

    /** The states of a total: its last number in grey while its sensor is out of reach. */
    private fun held(
        hold: Hold,
        states: Flow<StreamState>,
        karooSystem: KarooSystemService,
        colorMode: ZoneColorMode,
        profile: UserProfile,
    ): Flow<FieldState> = flow {
        val memory = SensorMemory.live
        val laps =
            when (hold) {
                Hold.RIDE -> flowOf(null)
                Hold.LAP ->
                    karooSystem.streamDataFlow(DataType.Type.LAP_NUMBER).map { lapNumberFrom(it) }
            }
        var newest: StreamState? = null
        // The totals only say when to look again. They are read from the memory itself, which
        // already holds what was remembered a line above.
        val shown =
            combine(states, laps, memory.totals) { state, lap, _ ->
                // Only a new sample is remembered: a new lap or a cleared memory brings the old
                // sample here again, and it belongs to neither.
                if (state !== newest && lap != UNKNOWN_LAP) {
                    newest = state
                    number(state)?.let { memory.remember(typeId, LastTotal(it, lap)) }
                }
                memory.totals.value[typeId]
                    ?.takeIf { state !is StreamState.Streaming && it.lap == lap }
                    ?.let {
                        valueState(it.value, colorMode, profile).copy(color = FieldColor.Muted)
                    } ?: fieldState(state, colorMode, profile)
            }
        emitAll(shown.distinctUntilChanged())
    }

    override fun samples(config: ZoneColorMode, profile: UserProfile): List<FieldState> =
        samples.map {
            valueState(it.toDouble(), config, profile)
        }

    /** The number in [state], or null while there is none. */
    private fun number(state: StreamState): Double? =
        (state as? StreamState.Streaming)?.dataPoint?.values?.get(value)?.takeUnless {
            zeroIsNoValue && it <= 0.0
        }

    private fun fieldState(
        state: StreamState,
        colorMode: ZoneColorMode,
        profile: UserProfile,
    ): FieldState {
        state.toErrorFieldState(label, icon, FieldState.noSensor(label, icon))?.let {
            return it
        }
        return number(state)?.let { valueState(it, colorMode, profile) } ?: noValue(label, icon)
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
