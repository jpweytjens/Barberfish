package com.jpweytjens.barberfish.wind

import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.ZoneColorMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Where the wind blows relative to [courseDeg], clockwise in [0, 360): 0 straight from behind, 180
 * straight ahead. The same convention as the headwind extension's own headwind stream, so the field
 * agrees with that extension's fields on the same course.
 */
fun relativeWindDeg(windFromDeg: Double, courseDeg: Double): Double =
    ((windFromDeg + 180.0 - courseDeg) % 360.0 + 360.0) % 360.0

/** The along-course part of [windSpeed] at [relativeWindDeg]: positive into the wind. */
fun headwindComponent(windSpeed: Double, relativeWindDeg: Double): Double =
    -cos(relativeWindDeg * PI / 180.0) * windSpeed

/** Grade-field convention: bare into the wind, minus with it, no decimals. */
fun formatHeadwind(speed: Double): String = speed.roundToInt().toString()

/** Headwind at which the colour saturates: 20 km/h, in m/s. */
private const val WIND_COLOR_FULL_SCALE_MS = 20.0 / 3.6

/** Threshold scale with the target at zero: red rising into a headwind, green with a tailwind. */
fun windFieldColor(headwindMs: Double, colorMode: ZoneColorMode): FieldColor {
    if (colorMode == ZoneColorMode.NONE) return FieldColor.Default
    val factor = (-headwindMs / WIND_COLOR_FULL_SCALE_MS).coerceIn(-1.0, 1.0).toFloat()
    return FieldColor.Threshold(factor)
}
