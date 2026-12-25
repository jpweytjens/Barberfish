package com.jpweytjens.barberfish.datatype.shared

import io.hammerhead.karooext.models.UserProfile
import java.util.Locale

/**
 * Format a display value with a fixed number of decimals, clamped at zero. Remaining quantities
 * never go negative; clamping avoids "-0.0" at the destination.
 */
fun formatFixed(value: Double, decimals: Int): String =
    "%.${decimals}f".format(Locale.ROOT, value.coerceAtLeast(0.0))

/** The most characters [formatDistance] writes, the decimal point included. */
internal const val DISTANCE_MAX_CHARS = 5

/** A text as wide as the widest [formatDistance] writes: all digits but for the decimal point. */
internal val WIDEST_DISTANCE = "0".repeat(DISTANCE_MAX_CHARS - 1) + "."

/**
 * A distance in the rider's unit as the Karoo's own fields write it: two decimals, cut (not
 * rounded) to [DISTANCE_MAX_CHARS] characters, so the decimals make room from 100 up.
 */
fun formatDistance(meters: Double, profile: UserProfile): String =
    formatFixed(UnitConversion.DISTANCE.apply(meters, profile), 2)
        .take(DISTANCE_MAX_CHARS)
        .trimEnd('.')

/** An elevation, ascent or descent in the rider's unit, in whole metres or feet. */
fun formatElevation(meters: Double, profile: UserProfile): String =
    formatFixed(UnitConversion.ELEVATION.apply(meters, profile), 0)
