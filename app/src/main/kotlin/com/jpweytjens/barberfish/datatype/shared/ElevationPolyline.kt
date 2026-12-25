package com.jpweytjens.barberfish.datatype.shared

// Elevation polyline: Google Encoded Polyline, precision=1 (divisor=10),
// lat = cumulative distance in metres, lng = elevation in metres.
// Consistent with karoo-routegraph source
// (LineString.fromPolyline(it, 1)).

/**
 * Decodes the Karoo elevation polyline into a list of (distanceM, elevationM) pairs. Returns empty
 * list for blank or invalid input. Returns whatever was decoded up to the truncation point if
 * [encoded] ends mid-varint.
 */
internal fun decodeElevationPolyline(encoded: String): List<Pair<Float, Float>> {
    if (encoded.isBlank()) return emptyList()
    val result = mutableListOf<Pair<Float, Float>>()
    var index = 0
    var lat = 0
    var lng = 0
    while (index < encoded.length) {
        val latDelta = readVarint(encoded, index) ?: break
        lat += latDelta.value
        index = latDelta.nextIndex

        val lngDelta = readVarint(encoded, index) ?: break
        lng += lngDelta.value
        index = lngDelta.nextIndex

        result.add(Pair(lat / 10f, lng / 10f))
    }
    return result
}

internal data class VarintResult(val value: Int, val nextIndex: Int)

/** Reads one zig-zag varint starting at [start]. Returns null if the input is truncated. */
internal fun readVarint(encoded: String, start: Int): VarintResult? {
    var index = start
    var shift = 0
    var value = 0
    while (true) {
        if (index >= encoded.length) return null
        val b = encoded[index++].code - 63
        value = value or ((b and 0x1f) shl shift)
        if (b < 0x20) break
        shift += 5
    }
    val decoded = if (value and 1 != 0) (value shr 1).inv() else value shr 1
    return VarintResult(decoded, index)
}

/**
 * Linear-interpolates the elevation at a given route distance from a sorted-by-distance list of
 * `(distanceM, elevationM)` polyline points. Returns null on an empty input. Distances outside the
 * polyline range clamp to the first/last sample.
 */
internal fun elevationAt(points: List<Pair<Float, Float>>, distanceM: Float): Float? {
    if (points.isEmpty()) return null
    if (distanceM <= points.first().first) return points.first().second
    if (distanceM >= points.last().first) return points.last().second
    for (i in 0 until points.lastIndex) {
        val (d1, e1) = points[i]
        val (d2, e2) = points[i + 1]
        if (distanceM in d1..d2) {
            val t = if (d2 > d1) (distanceM - d1) / (d2 - d1) else 0f
            return e1 + (e2 - e1) * t
        }
    }
    return null
}

/**
 * Linear-interpolated elevation at [distanceM] along [points], a distance-ascending profile. Clamps
 * to the first and last vertex outside the profile's own extent. [points] must hold at least one
 * vertex.
 */
internal fun elevationAtM(points: List<Pair<Float, Float>>, distanceM: Double): Double {
    val first = points.first()
    if (distanceM <= first.first) return first.second.toDouble()
    val last = points.last()
    if (distanceM >= last.first) return last.second.toDouble()
    var lo = 0
    var hi = points.lastIndex
    while (lo + 1 < hi) {
        val mid = (lo + hi) / 2
        if (points[mid].first <= distanceM) lo = mid else hi = mid
    }
    val (d0, e0) = points[lo]
    val (d1, e1) = points[hi]
    val spanM = (d1 - d0).toDouble()
    if (spanM <= 0.0) return e1.toDouble()
    return e0 + (e1 - e0) * (distanceM - d0) / spanM
}

/**
 * The factor that puts a distance on the route's elevation profile, [profileSpanM] long, onto its
 * GPS line, [gpsLengthM] long: multiply a profile distance by it, divide a GPS distance by it. It
 * is the ratio of the two lengths, and 1 when that ratio falls outside 0.9..1.1, where the two do
 * not span the same extent.
 */
internal fun profileToGpsScale(gpsLengthM: Double, profileSpanM: Double): Double {
    val ratio = if (profileSpanM > 0.0) gpsLengthM / profileSpanM else 1.0
    return if (ratio in 0.9..1.1) ratio else 1.0
}
