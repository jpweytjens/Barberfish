package com.jpweytjens.barberfish.datatype.shared

import io.hammerhead.karooext.models.UserProfile
import java.util.Locale

/**
 * Format a display value with a fixed number of decimals, clamped at zero. Remaining quantities
 * never go negative; clamping avoids "-0.0" at the destination.
 */
fun formatFixed(value: Double, decimals: Int): String =
    "%.${decimals}f".format(Locale.ROOT, value.coerceAtLeast(0.0))

/** The most characters a distance takes in a data field, the decimal point included. */
internal const val DISTANCE_MAX_CHARS = 5

/** The same in a HUD slot, too narrow for five characters at full size. */
internal const val HUD_DISTANCE_MAX_CHARS = 4

/** A text as wide as the widest distance in a data field: all digits but for the decimal point. */
internal val WIDEST_DISTANCE = "0".repeat(DISTANCE_MAX_CHARS - 1) + "."

/**
 * A distance in the rider's unit as the Karoo's own fields write it: two decimals, cut (not
 * rounded) to [maxChars] characters, so the decimals make room for the digits before them.
 */
fun formatDistance(
    meters: Double,
    profile: UserProfile,
    maxChars: Int = DISTANCE_MAX_CHARS,
): String =
    formatFixed(UnitConversion.DISTANCE.apply(meters, profile), 2).take(maxChars).trimEnd('.')

/** An elevation, ascent or descent in the rider's unit, in whole metres or feet. */
fun formatElevation(meters: Double, profile: UserProfile): String =
    formatFixed(UnitConversion.ELEVATION.apply(meters, profile), 0)
