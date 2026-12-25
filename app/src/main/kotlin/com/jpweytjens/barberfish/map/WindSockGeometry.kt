package com.jpweytjens.barberfish.map

import com.jpweytjens.barberfish.wind.WIND_SOCK_MAX_BANDS

/**
 * The windsock glyph's fixed geometry, in dp. The drawables in res/drawable/ic_wind_sock_N.xml are
 * generated from the same numbers by scripts/gen_wind_sock_drawables.py; WindSockDrawablesTest pins
 * the two together. Every sock is a complete sock with the same mouth and tip; only the length and
 * the band count change.
 */
object WindSockGeometry {
    const val MAX_BANDS = WIND_SOCK_MAX_BANDS
    const val BAND_LENGTH_DP = 9f
    const val MOUTH_HALF_WIDTH_DP = 7.4f
    const val TIP_HALF_WIDTH_DP = 1.8f
    const val STROKE_DP = 2f

    /** The drawable is a square this wide with the mouth at its centre, sock extending upward. */
    const val ICON_SIZE_DP = 96f

    fun lengthDp(bands: Int): Float = bands.coerceIn(0, MAX_BANDS) * BAND_LENGTH_DP
}
