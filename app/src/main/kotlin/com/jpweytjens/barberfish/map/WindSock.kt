package com.jpweytjens.barberfish.map

import com.jpweytjens.barberfish.route.LatLng
import io.hammerhead.karooext.models.Symbol
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The one map symbol id. A ShowSymbols for an existing id updates it in place. */
const val WIND_SOCK_ID = "barberfish-wind-sock"

/** How far the puck's tip sits ahead of its centre, and the gap a sock keeps from it. */
private const val PUCK_TIP_DP = 18f
private const val SOCK_CLEARANCE_DP = 3f

/**
 * Mast distance ahead of the puck centre: past the puck's tip by the longest sock and a gap, so a
 * sock blowing straight back never touches the puck.
 */
const val WIND_SOCK_MAST_DP =
    PUCK_TIP_DP + WindSockGeometry.MAX_BANDS * WindSockGeometry.BAND_LENGTH_DP + SOCK_CLEARANCE_DP

private const val METRES_PER_DEGREE_LAT = 111_320.0

/**
 * Point [distanceM] from [from] along [bearingDeg]; flat-earth, exact enough for a few hundred
 * metres.
 */
internal fun destinationLatLng(from: LatLng, bearingDeg: Double, distanceM: Double): LatLng {
    val rad = bearingDeg * PI / 180.0
    val dLat = distanceM * cos(rad) / METRES_PER_DEGREE_LAT
    val dLng = distanceM * sin(rad) / (METRES_PER_DEGREE_LAT * cos(from.lat * PI / 180.0))
    return LatLng(from.lat + dLat, from.lng + dLng)
}

/**
 * The map sock for one fix: on the mast [WIND_SOCK_MAST_DP] ahead of [fix] along [courseDeg],
 * oriented to where the wind blows (the meteorological "from" direction plus 180), grey when
 * [muted] (a stale forecast). Null when calm, so the caller hides the symbol. The map rotates
 * symbols with itself, so the absolute bearing reads relative on a heading-up map and true on a
 * north-up one.
 */
@Suppress("LongParameterList")
internal fun windSockSymbol(
    fix: LatLng,
    courseDeg: Double,
    zoom: Double,
    density: Float,
    windFromDeg: Double,
    bands: Int,
    muted: Boolean = false,
): Symbol.Icon? {
    if (bands <= 0) return null
    val mastM = WIND_SOCK_MAST_DP * density * metresPerPixel(zoom)
    val mast = destinationLatLng(fix, courseDeg, mastM)
    val blowsTo = ((windFromDeg + 180.0) % 360.0 + 360.0) % 360.0
    return Symbol.Icon(
        id = WIND_SOCK_ID,
        lat = mast.lat,
        lng = mast.lng,
        iconRes = windSockDrawable(bands, muted),
        orientation = blowsTo.toFloat(),
    )
}
