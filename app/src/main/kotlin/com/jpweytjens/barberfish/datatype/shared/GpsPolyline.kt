package com.jpweytjens.barberfish.datatype.shared

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

internal data class LatLng(val lat: Double, val lng: Double)

/**
 * Earth radius in metres: the WGS84 equatorial radius. Distances measured on it agree with the
 * Karoo's own route distance (48,711.16 m against 48,710.99 m on a 48.7 km route), so polyline
 * positions and the rider's distance to destination share one axis. Every other Earth-size constant
 * derives from this one.
 */
internal const val EARTH_RADIUS_M = 6_378_137.0

// --- Map viewport geometry ------------------------------------------------------
//
// The Karoo map renders 512 px tiles, so ground resolution in metres per pixel is
// cos(lat) * circumference / (512 * 2^zoom).

private const val VTM_TILE_SIZE = 512
private const val EARTH_CIRCUMFERENCE_M = 2 * PI * EARTH_RADIUS_M

/** Metres per pixel at [lat] degrees latitude and the given VTM [zoomLevel]. */
internal fun groundResolution(lat: Double, zoomLevel: Double): Double {
    val scale = 2.0.pow(zoomLevel)
    return cos(lat * PI / 180.0) * EARTH_CIRCUMFERENCE_M / (VTM_TILE_SIZE * scale)
}

/**
 * Decodes a Google encoded polyline at the given precision (default 5 for GPS). Returns an empty
 * list on blank input.
 */
internal fun decodeGpsPolyline(encoded: String, precision: Int = 5): List<LatLng> {
    if (encoded.isBlank()) return emptyList()
    val factor = 10.0.pow(precision)
    val result = mutableListOf<LatLng>()
    var index = 0
    var lat = 0
    var lng = 0
    while (index < encoded.length) {
        var shift = 0
        var b: Int
        var r = 0
        do {
            b = encoded[index++].code - 63
            r = r or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20)
        lat += if (r and 1 != 0) (r shr 1).inv() else r shr 1
        shift = 0
        r = 0
        do {
            b = encoded[index++].code - 63
            r = r or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20)
        lng += if (r and 1 != 0) (r shr 1).inv() else r shr 1
        result.add(LatLng(lat / factor, lng / factor))
    }
    return result
}

/**
 * Encodes a list of points into a Google encoded polyline at the given precision. Returns an empty
 * string if [points] is empty.
 */
internal fun encodeGpsPolyline(points: List<LatLng>, precision: Int = 5): String {
    if (points.isEmpty()) return ""
    val factor = 10.0.pow(precision)
    val sb = StringBuilder()
    var prevLat = 0L
    var prevLng = 0L
    for (p in points) {
        val lat = Math.round(p.lat * factor)
        val lng = Math.round(p.lng * factor)
        encodeSigned(lat - prevLat, sb)
        encodeSigned(lng - prevLng, sb)
        prevLat = lat
        prevLng = lng
    }
    return sb.toString()
}

private fun encodeSigned(v: Long, sb: StringBuilder) {
    var value = if (v < 0) (v shl 1).inv() else (v shl 1)
    while (value >= 0x20) {
        sb.append(((0x20 or (value and 0x1f).toInt()) + 63).toChar())
        value = value shr 5
    }
    sb.append((value.toInt() + 63).toChar())
}

/**
 * Cumulative distance along [points] in metres using an equirectangular approximation (acceptable
 * for sub-kilometre segments at temperate latitudes; Barberfish targets road cycling, not polar
 * exploration). Returns a DoubleArray where `result[0] == 0.0` and `result[i] = result[i-1] +
 * distance(points[i-1], points[i])`.
 */
internal fun cumulativeDistancesM(points: List<LatLng>): DoubleArray {
    val out = DoubleArray(points.size)
    for (i in 1 until points.size) {
        out[i] = out[i - 1] + latLngDistanceM(points[i - 1], points[i])
    }
    return out
}

/**
 * Distance in metres between two points using the same equirectangular approximation as
 * [cumulativeDistancesM] — accurate enough for the sub-kilometre spans Barberfish works with.
 */
internal fun latLngDistanceM(a: LatLng, b: LatLng): Double {
    val meanLatRad = (a.lat + b.lat) * 0.5 * (PI / 180.0)
    val dLatRad = (b.lat - a.lat) * (PI / 180.0)
    val dLngRad = (b.lng - a.lng) * (PI / 180.0)
    val x = dLngRad * cos(meanLatRad)
    return EARTH_RADIUS_M * sqrt(x * x + dLatRad * dLatRad)
}

/**
 * Returns the sub-polyline covering [startM, endM] (clamped to the route bounds), linearly
 * interpolating lat/lng at each endpoint when the distance falls between two vertices. The result
 * always includes both endpoints in order and has size ≥ 2 when `endM > startM`.
 *
 * If `startM >= endM` after clamping, returns an empty list. Linear lat/lng interpolation is fine
 * for the visual overlay — elevation polyline spacing is ~80-100 m which is far below the scale
 * where spherical geometry matters.
 */
internal fun extractSubPolyline(
    points: List<LatLng>,
    cumDist: DoubleArray,
    startM: Double,
    endM: Double,
): List<LatLng> {
    if (points.size < 2 || cumDist.isEmpty()) return emptyList()
    val total = cumDist.last()
    val s = startM.coerceIn(0.0, total)
    val e = endM.coerceIn(0.0, total)
    if (e <= s) return emptyList()
    val out = mutableListOf<LatLng>()
    out += interpolateAt(points, cumDist, s)
    var i = firstIndexAtOrAfter(cumDist, s)
    while (i < cumDist.size && cumDist[i] < e) {
        if (cumDist[i] > s) out += points[i]
        i++
    }
    out += interpolateAt(points, cumDist, e)
    return out
}

/**
 * The first index i ≥ 1 with `cumDist[i] >= distanceM`, or `cumDist.size` if there is none. A
 * binary search, since cumDist is non-decreasing: route-length work per call would make every
 * per-piece and per-chevron lookup O(N).
 */
internal fun firstIndexAtOrAfter(cumDist: DoubleArray, distanceM: Double): Int {
    var lo = 1
    var hi = cumDist.size
    while (lo < hi) {
        val mid = (lo + hi) ushr 1
        if (cumDist[mid] < distanceM) lo = mid + 1 else hi = mid
    }
    return lo
}

/**
 * Returns the LatLng at distance [distanceM] along [points]. If it falls exactly on a vertex,
 * returns that vertex; otherwise linearly interpolates between the two bracketing vertices. Caller
 * must ensure `0 ≤ distanceM ≤ cumDist.last()`.
 */
internal fun interpolateAt(points: List<LatLng>, cumDist: DoubleArray, distanceM: Double): LatLng {
    if (distanceM <= 0.0) return points.first()
    if (distanceM >= cumDist.last()) return points.last()
    val i = firstIndexAtOrAfter(cumDist, distanceM)
    val d0 = cumDist[i - 1]
    val d1 = cumDist[i]
    if (d1 == d0) return points[i]
    val t = (distanceM - d0) / (d1 - d0)
    val a = points[i - 1]
    val b = points[i]
    return LatLng(a.lat + (b.lat - a.lat) * t, a.lng + (b.lng - a.lng) * t)
}

/**
 * How far along the segment from [a] to [b] its point nearest to [point] lies, from 0 at [a] to 1
 * at [b]. Evaluated in a local equirectangular metric space (longitude scaled by cos(meanLat)) so
 * the fraction is metrically correct at any latitude. 0 for a segment of no length.
 */
internal fun nearestFractionOnSegment(point: LatLng, a: LatLng, b: LatLng): Double {
    val kx = cos((a.lat + b.lat) * 0.5 * (PI / 180.0))
    val ax = a.lng * kx
    val ay = a.lat
    val dx = b.lng * kx - ax
    val dy = b.lat - ay
    val segSq = dx * dx + dy * dy
    return if (segSq == 0.0) 0.0
    else (((point.lng * kx - ax) * dx + (point.lat - ay) * dy) / segSq).coerceIn(0.0, 1.0)
}

/**
 * Projects [poi] onto the polyline [points] and returns its distance along the route in metres, or
 * null when the nearest point on the route lies farther than [maxCrossTrackM] (the POI is not close
 * enough to the route to be shown). Uses nearest-point-on-segment projection, evaluated in a local
 * equirectangular metric space (longitude scaled by cos(meanLat)) so the segment parameter is
 * metrically correct at any latitude. [cumDist] must be `cumulativeDistancesM(points)`. Returns the
 * single closest projection; a route that passes a POI more than once yields only the nearest pass.
 */
internal fun projectPoiAlongRoute(
    poi: LatLng,
    points: List<LatLng>,
    cumDist: DoubleArray,
    maxCrossTrackM: Double,
): Double? {
    if (points.size < 2) return null
    var bestCrossM = Double.MAX_VALUE
    var bestAlongM = 0.0
    for (i in 0 until points.size - 1) {
        val a = points[i]
        val b = points[i + 1]
        val t = nearestFractionOnSegment(poi, a, b)
        val near = LatLng(a.lat + (b.lat - a.lat) * t, a.lng + (b.lng - a.lng) * t)
        val crossM = latLngDistanceM(poi, near)
        if (crossM < bestCrossM) {
            bestCrossM = crossM
            bestAlongM = cumDist[i] + latLngDistanceM(a, near)
        }
    }
    return if (bestCrossM <= maxCrossTrackM) bestAlongM else null
}
