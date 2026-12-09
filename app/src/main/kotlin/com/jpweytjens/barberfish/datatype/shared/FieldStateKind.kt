package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.log.LogComponent
import timber.log.Timber

/**
 * What a field shows, without the value itself: a value, nothing ([BLANK]), the error colour, or
 * one of the [FieldState] placeholders, each its own kind.
 */
enum class FieldStateKind {
    VALUE,
    BLANK,
    ERROR,
    SEARCHING,
    NOT_AVAILABLE,
    NO_DATA,
    NO_LAPS_YET,
    NO_SENSOR,
    NO_ROUTE,
    OFF_ROUTE,
    NO_GPS,
    NEEDS_30S_POWER,
}

// Read from the constructors, which own the placeholder texts.
private val placeholderKinds =
    mapOf(
        FieldState.searching().primary to FieldStateKind.SEARCHING,
        FieldState.notAvailable().primary to FieldStateKind.NOT_AVAILABLE,
        FieldState.idle().primary to FieldStateKind.NO_DATA,
        FieldState.noLapsYet().primary to FieldStateKind.NO_LAPS_YET,
        FieldState.noRoute().primary to FieldStateKind.NO_ROUTE,
        FieldState.offRoute().primary to FieldStateKind.OFF_ROUTE,
        FieldState.noGps().primary to FieldStateKind.NO_GPS,
        FieldState.needs30sPower().primary to FieldStateKind.NEEDS_30S_POWER,
    )

/** This state's kind. An empty value, or dashes only, is [FieldStateKind.BLANK]. */
fun FieldState.kind(): FieldStateKind =
    when {
        color is FieldColor.StreamState ->
            if (noSensor) FieldStateKind.NO_SENSOR
            else placeholderKinds[primary] ?: FieldStateKind.NOT_AVAILABLE
        color is FieldColor.Error -> FieldStateKind.ERROR
        primary.isBlank() || primary.all { it == '-' } -> FieldStateKind.BLANK
        else -> FieldStateKind.VALUE
    }

/**
 * The kind a field of [typeId] shows, written to the log each time it changes: a field flickering
 * between a value and Searching writes a line per flip, not per value. [slot] is the HUD slot,
 * counted from 1, or null for a field of its own.
 */
class FieldStateLog(private val typeId: String, private val slot: Int? = null) {
    private var last: FieldStateKind? = null

    @Synchronized
    fun record(state: FieldState) {
        val kind = state.kind()
        if (kind == last) return
        last = kind
        Timber.tag(LogComponent.FIELD.key).i("state type=$typeId slot=${slot ?: "-"} kind=$kind")
    }
}
