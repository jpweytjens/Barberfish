package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.color.FieldColor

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
