package com.jpweytjens.barberfish.road

import com.jpweytjens.barberfish.datatype.shared.LatLng
import com.jpweytjens.barberfish.datatype.shared.cumulativeDistancesM
import com.jpweytjens.barberfish.datatype.shared.extractSubPolyline
import com.jpweytjens.barberfish.datatype.shared.firstIndexAtOrAfter
import com.jpweytjens.barberfish.datatype.shared.interpolateAt
import com.jpweytjens.barberfish.datatype.shared.latLngDistanceM
import com.jpweytjens.barberfish.datatype.shared.nearestFractionOnSegment

/** A chord follows the road only when both its ends lie within this distance of the road. */
internal const val MAX_ROAD_OFFSET_M = 5.0

/**
 * A chord follows the road only when the road between its ends is at most this many chords long.
 */
internal const val MAX_ROAD_STRETCH = 2.0

// How far along the road a point is searched for, in multiples of the distance since the last
// point found. Above MAX_ROAD_STRETCH, so a stretch that is too long is found and refused by
// its own test without costing the next chord its start.
private const val SEARCH_STRETCH = 4.0

/** A following chord's path, joints included, with the distance along it of each point. */
private class ChordPath(val points: List<LatLng>, val cumDist: DoubleArray)

private class RoadProjection(val arcM: Double, val offsetM: Double)

/** A matched road with the arc position of each of its points. */
private class Road(val points: List<LatLng>) {
    val cum = cumulativeDistancesM(points)

    /** The point of segment [k] nearest to [point], kept within arc positions [arcs]. */
    private fun nearestOnSegment(
        point: LatLng,
        k: Int,
        arcs: ClosedFloatingPointRange<Double>,
    ): RoadProjection {
        val a = points[k]
        val b = points[k + 1]
        val t = nearestFractionOnSegment(point, a, b)
        val segM = cum[k + 1] - cum[k]
        val arc =
            (cum[k] + t * segM).coerceIn(arcs.start, arcs.endInclusive).coerceIn(cum[k], cum[k + 1])
        val u = if (segM == 0.0) 0.0 else (arc - cum[k]) / segM
        val near = LatLng(a.lat + (b.lat - a.lat) * u, a.lng + (b.lng - a.lng) * u)
        return RoadProjection(arc, latLngDistanceM(point, near))
    }

    /**
     * Where [point] meets the road going forward through [arcs]. Stops at the first approach within
     * [MAX_ROAD_OFFSET_M]: on an out-and-back the return pass lies on the same ground further along
     * the road, and must not win a tie.
     */
    fun projectForward(point: LatLng, arcs: ClosedFloatingPointRange<Double>): RoadProjection? {
        var k = lastIndexAtOrBefore(arcs.start).coerceIn(0, points.lastIndex - 1)
        var best: RoadProjection? = null
        while (k < points.lastIndex && cum[k] <= arcs.endInclusive) {
            val here = nearestOnSegment(point, k, arcs)
            val soFar = best
            if (soFar == null || here.offsetM < soFar.offsetM) {
                best = here
            } else if (soFar.offsetM <= MAX_ROAD_OFFSET_M && here.offsetM > soFar.offsetM) {
                break
            }
            k++
        }
        return best
    }

    // The last index i with cum[i] <= arcM; -1 when there is none. A binary search: this runs for
    // every route point of a piece.
    private fun lastIndexAtOrBefore(arcM: Double): Int {
        var lo = 0
        var hi = cum.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (cum[mid] <= arcM) lo = mid + 1 else hi = mid
        }
        return lo - 1
    }
}

/**
 * Where the points of a line meet its road. [arcs] holds the distance along the road of each point
 * of the range, NaN for a point not found on it within [MAX_ROAD_OFFSET_M], which includes a point
 * the forward search window misses. [chords] has one entry per chord, its stretch of road, null
 * where the chord does not follow the road.
 */
internal class RoadAlignment(val arcs: DoubleArray, val chords: List<List<LatLng>?>)

/**
 * Lays the chords between the points of [pointRange] onto [road], the matched road for those
 * points. One entry per chord, its stretch of road from the projection of its first end to that of
 * its second, null where the chord does not follow the road: an end further than
 * [MAX_ROAD_OFFSET_M] from it, or a stretch of road longer than [MAX_ROAD_STRETCH] chords.
 * [cumDist] is `cumulativeDistancesM(points)`.
 */
internal fun alignChords(
    points: List<LatLng>,
    cumDist: DoubleArray,
    pointRange: IntRange,
    road: List<LatLng>,
): List<List<LatLng>?> = alignToRoad(points, cumDist, pointRange, road).chords

/** [alignChords] with the arc position of each point of [pointRange] as well. */
internal fun alignToRoad(
    points: List<LatLng>,
    cumDist: DoubleArray,
    pointRange: IntRange,
    road: List<LatLng>,
): RoadAlignment {
    val chordCount = maxOf(pointRange.last - pointRange.first, 0)
    if (chordCount == 0 || road.size < 2) {
        val pointCount = maxOf(pointRange.last - pointRange.first + 1, 0)
        return RoadAlignment(DoubleArray(pointCount) { Double.NaN }, List(chordCount) { null })
    }
    val onRoad = Road(road)
    // Arc position on the road of each point that lies on it; NaN for one that does not.
    val arcs = DoubleArray(chordCount + 1) { Double.NaN }
    var anchorArc = 0.0
    var anchorM = cumDist[pointRange.first]
    for ((n, i) in pointRange.withIndex()) {
        val toArc = anchorArc + SEARCH_STRETCH * (cumDist[i] - anchorM) + 2 * MAX_ROAD_OFFSET_M
        val found = onRoad.projectForward(points[i], anchorArc..toArc)
        if (found != null && found.offsetM <= MAX_ROAD_OFFSET_M) {
            arcs[n] = found.arcM
            anchorArc = found.arcM
            anchorM = cumDist[i]
        }
    }
    val chords =
        List(chordCount) { j ->
            val chordM = cumDist[pointRange.first + j + 1] - cumDist[pointRange.first + j]
            val stretchM = arcs[j + 1] - arcs[j]
            // A NaN end fails both comparisons.
            if (chordM > 0.0 && stretchM > 0.0 && stretchM <= MAX_ROAD_STRETCH * chordM) {
                extractSubPolyline(onRoad.points, onRoad.cum, arcs[j], arcs[j + 1])
            } else {
                null
            }
        }
    return RoadAlignment(arcs, chords)
}

/**
 * The handed-over route line with, for each chord that follows the road, the stretch of road it
 * stands for. Immutable: [with] gives a new line. [points] and [cumDist] are the handed-over line
 * in saved order; distances are distances along it, and never change.
 *
 * Every saved point has one joint, the single position its distance maps to. It is the saved point
 * itself when either chord meeting there is straight, and otherwise the road end of the earlier
 * chord (at the route start, the road start of the first chord). A chord that follows the road runs
 * from its joint, along its road, to its next joint, so the step onto the road belongs to that
 * chord and a straight chord is drawn exactly as without a road.
 */
internal class MatchedRoadLine
private constructor(
    val points: List<LatLng>,
    private val cumDist: DoubleArray,
    private val roads: Array<List<LatLng>?>,
) {
    constructor(
        points: List<LatLng>,
        cumDist: DoubleArray,
    ) : this(points, cumDist, arrayOfNulls(maxOf(points.size - 1, 0)))

    /** How many chords follow the road. */
    val followingChords: Int = roads.count { it != null }

    internal val totalM = cumDist.lastOrNull() ?: 0.0

    // A following chord's path, joints included; null for a straight chord.
    private val paths: Array<ChordPath?> =
        Array(roads.size) { j ->
            roads[j]?.let { road ->
                val path = mutableListOf(joint(j))
                for (p in road + joint(j + 1)) if (p != path.last()) path += p
                ChordPath(path, cumulativeDistancesM(path))
            }
        }

    /**
     * The same line with the chords from [firstChord] on taking [chordRoads]. A null entry leaves
     * its chord as it is, and all null gives this line itself. The result does not depend on the
     * order of calls on different chords.
     */
    fun with(firstChord: Int, chordRoads: List<List<LatLng>?>): MatchedRoadLine {
        if (chordRoads.all { it == null }) return this
        val next = roads.copyOf()
        chordRoads.forEachIndexed { n, road ->
            if (road != null && firstChord + n in next.indices) next[firstChord + n] = road
        }
        return MatchedRoadLine(points, cumDist, next)
    }

    private fun joint(i: Int): LatLng {
        val before = roads.getOrNull(i - 1)
        val after = roads.getOrNull(i)
        return when {
            i == 0 -> after?.first() ?: points[i]
            i == points.lastIndex -> before?.last() ?: points[i]
            before == null || after == null -> points[i]
            else -> before.last()
        }
    }

    // Position at [savedM], a distance along the saved line within its bounds.
    private fun positionAtSaved(savedM: Double): LatLng {
        val i = firstIndexAtOrAfter(cumDist, savedM).coerceAtMost(points.lastIndex)
        val path = paths[i - 1]
        return when {
            savedM <= 0.0 -> joint(0)
            savedM >= totalM -> joint(points.lastIndex)
            cumDist[i] == savedM && (roads[i - 1] == null || roads.getOrNull(i) == null) ->
                interpolateAt(points, cumDist, savedM)
            cumDist[i] == savedM -> joint(i)
            path == null -> interpolateAt(points, cumDist, savedM)
            else -> {
                val t = (savedM - cumDist[i - 1]) / (cumDist[i] - cumDist[i - 1])
                interpolateAt(path.points, path.cumDist, t * path.cumDist.last())
            }
        }
    }

    /**
     * The position at [distanceM] along the line, clamped to its ends. With [reversed], the
     * distance runs from the saved line's end.
     */
    fun positionAt(distanceM: Double, reversed: Boolean = false): LatLng {
        val d = distanceM.coerceIn(0.0, totalM)
        return positionAtSaved(if (reversed) totalM - d else d)
    }

    // The road points of chord [j] that lie strictly between saved distances [s] and [e].
    private fun roadPointsInside(j: Int, s: Double, e: Double): List<LatLng> {
        val path = paths[j] ?: return emptyList()
        val chordM = cumDist[j + 1] - cumDist[j]
        val pathM = path.cumDist.last()
        return (1 until path.points.lastIndex).mapNotNull { k ->
            val at = cumDist[j] + path.cumDist[k] / pathM * chordM
            path.points[k].takeIf { at > s && at < e }
        }
    }

    /**
     * The points between two distances along the line, in ride order: road points where a chord
     * follows the road, the chord's ends where it does not. Clamps and returns empty as
     * [extractSubPolyline] does, and equals it when no chord follows the road. With [reversed],
     * distances run from the saved line's end.
     */
    fun pointsBetween(startM: Double, endM: Double, reversed: Boolean = false): List<LatLng> {
        val rideStart = startM.coerceIn(0.0, totalM)
        val rideEnd = endM.coerceIn(0.0, totalM)
        if (points.size < 2 || rideEnd <= rideStart) return emptyList()
        val s = if (reversed) totalM - rideEnd else rideStart
        val e = if (reversed) totalM - rideStart else rideEnd
        val out = mutableListOf(positionAtSaved(s))
        var i = firstIndexAtOrAfter(cumDist, s)
        while (i < cumDist.size) {
            out += roadPointsInside(i - 1, s, e)
            if (cumDist[i] >= e) break
            if (cumDist[i] > s) out += joint(i)
            i++
        }
        out += positionAtSaved(e)
        if (reversed) out.reverse()
        return out
    }
}
