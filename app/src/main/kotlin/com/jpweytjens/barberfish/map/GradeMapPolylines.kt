package com.jpweytjens.barberfish.map

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.jpweytjens.barberfish.datatype.shared.GRADE_BASELINE_M
import com.jpweytjens.barberfish.datatype.shared.MatchedRoadLine
import com.jpweytjens.barberfish.datatype.shared.cumulativeDistancesM
import com.jpweytjens.barberfish.datatype.shared.decodeElevationPolyline
import com.jpweytjens.barberfish.datatype.shared.decodeGpsPolyline
import com.jpweytjens.barberfish.datatype.shared.encodeGpsPolyline
import com.jpweytjens.barberfish.datatype.shared.extractSubPolyline
import com.jpweytjens.barberfish.datatype.shared.gradeBandColor
import com.jpweytjens.barberfish.datatype.shared.mapNeutral
import com.jpweytjens.barberfish.datatype.shared.visvalingamWhyatt
import com.jpweytjens.barberfish.extension.GradePalette
import kotlin.math.abs
import kotlin.math.round

/** A single coloured fill polyline for one drawing piece: a colour run cut to one route visit. */
internal data class GradeMapPolylineSpec(
    val id: String,
    val encoded: String,
    val colorArgb: Int,
    // True when this end is the route's start or end. Renderers trim only these ends to
    // cancel the round cap overhang; interior junctions keep their cap overlap so no gap
    // opens to the native line.
    val trimStart: Boolean = false,
    val trimEnd: Boolean = false,
    // The black casing beneath this piece: the same extent, pulled in at the route ends by
    // the casing's own cap trim. Hidden and trimmed together with the fill.
    val casingEncoded: String = "",
    // The visit this piece belongs to (RouteVisit.key) and the piece's untrimmed extent on
    // the GPS axis. Visibility is decided on these, never on the drawn geometry.
    val visitKey: Int = 0,
    val startM: Double = 0.0,
    val endM: Double = 0.0,
    // Drawing priority inherited from the visit: lowest is put down first.
    val depth: Int = 1,
)

/**
 * A single chevron symbol placed along the route. Placement is route-wide, then filtered onto the
 * coloured gradient run it lands on. The bearing is the direction the chevron points, taken as a
 * chord across the bearing window (about 24 m on device); 10 m survives only as the fallback when
 * no window is configured. [colorArgb] is the gradient-band colour of the polyline run the chevron
 * sits on. [distanceM] is the placement's route distance in ride order, metres on the GPS axis.
 */
internal data class ClimbChevronSpec(
    val id: String,
    val lat: Double,
    val lng: Double,
    val bearingDeg: Float,
    val colorArgb: Int,
    val distanceM: Double,
)

/**
 * Positional symbol ids. Every id [buildGradeMapSpecs] mints for the route comes from these two
 * builders (the rejoin band's from its own pair, see [GradeMapIds]), so a fresh `startMap` can
 * clear whatever a dead predecessor painted by hiding `0 until span` of each kind — the rideapp
 * keeps drawn symbols across extension process death and startMap restarts.
 */
internal fun gradeMapSegmentId(index: Int): String = "barberfish-seg-$index"

/** The single black casing polyline drawn along the whole route beneath the fills. */
internal const val GRADE_MAP_CASING_ID = "barberfish-casing"

/** The casing beneath the fill [fillId]; derived so a stale span covers both. */
internal fun gradeMapPieceCasingId(fillId: String): String = "$fillId-casing"

internal fun gradeMapChevronId(index: Int): String = "barberfish-chev-$index"

/** The id family [buildGradeMapSpecs] mints from: the route band's, or the rejoin band's. */
internal class GradeMapIds(val segment: (Int) -> String, val chevron: (Int) -> String) {
    companion object {
        val ROUTE = GradeMapIds(::gradeMapSegmentId, ::gradeMapChevronId)
        val REJOIN = GradeMapIds(::gradeMapRejoinSegmentId, ::gradeMapRejoinChevronId)
    }
}

/**
 * Specs produced by [buildGradeMapSpecs]. Ids are minted from `0 until span` per kind; filtering
 * drops entries but keeps their indices, so the spans — not the list sizes — bound the id range a
 * later `startMap` must hide. Each fill's casing id derives from the fill's, so the segment span
 * covers both.
 */
internal data class GradeMapSpecs(
    val polylines: List<GradeMapPolylineSpec>,
    val chevrons: List<ClimbChevronSpec>,
    val segmentIdSpan: Int = 0,
    val chevronIdSpan: Int = 0,
)

/** Axis-aligned viewport bounding box in lat/lng. */
internal data class LatLngBounds(
    val minLat: Double,
    val maxLat: Double,
    val minLng: Double,
    val maxLng: Double,
) {
    fun contains(lat: Double, lng: Double): Boolean = lat in minLat..maxLat && lng in minLng..maxLng
}

/**
 * A maximal stretch of route sharing one band colour.
 *
 * Four granularities are in play here, finest to coarsest:
 * - segment: one adjacent pair of simplified elevation vertices.
 * - cell: a fixed length of route, coloured by its mean grade across the segments it covers.
 * - run: consecutive cells resolving to the same colour, merged.
 * - chain: consecutive runs with no distance gap between them.
 *
 * Under full coverage every cell yields a colour, so every run abuts its neighbours and the whole
 * route is a single chain.
 */
internal data class GradeRun(val startM: Double, val endM: Double, val colorArgb: Int)

/** A colour run cut to one visit: the extent of one drawing piece, on the GPS axis. */
internal data class VisitRun(
    val startM: Double,
    val endM: Double,
    val colorArgb: Int,
    val visitKey: Int,
    val depth: Int,
)

/**
 * Intersects [runs], already on the GPS axis and in route order, with the visits of [index]. A run
 * inside one visit is one piece; a run crossing a visit boundary is cut there. Pieces come out in
 * route order.
 */
internal fun cutRunsByVisits(runs: List<GradeRun>, index: RouteIndex): List<VisitRun> {
    val visits = index.visits
    val out = mutableListOf<VisitRun>()
    var first = 0
    for (run in runs) {
        while (first < visits.size && visits[first].endM <= run.startM) first++
        var i = first
        while (i < visits.size && visits[i].startM < run.endM) {
            val visit = visits[i]
            val startM = maxOf(run.startM, visit.startM)
            val endM = minOf(run.endM, visit.endM)
            if (endM > startM) out += VisitRun(startM, endM, run.colorArgb, visit.key, visit.depth)
            i++
        }
    }
    return out
}

/**
 * Where a piece of `[startM, endM]` is drawn: pulled in by [capTrimM] at whichever of its ends is a
 * route end, so the round cap lands on the true endpoint. The two trims never cross: each is capped
 * so a 0.5 m stub survives even when both ends of a lone short piece trim to the maximum.
 */
internal fun drawnExtent(
    startM: Double,
    endM: Double,
    trimStart: Boolean,
    trimEnd: Boolean,
    capTrimM: Double,
): Pair<Double, Double> {
    val maxTrim = ((endM - startM) * 0.5 - 0.5).coerceAtLeast(0.0)
    val drawStart = startM + (if (trimStart) capTrimM else 0.0).coerceAtMost(maxTrim)
    val drawEnd = endM - (if (trimEnd) capTrimM else 0.0).coerceAtMost(maxTrim)
    return drawStart to drawEnd
}

/** One stroke width on screen: the width the run is drawn at is the length it must own. */
internal const val MIN_RUN_PX = 12.0

/**
 * Ceiling on the cells one call may tile, and so the resampler's real precondition on its cell
 * length. See [resampleRunsToCells].
 */
private const val MAX_CELLS = 1e6

/**
 * Cell length: the grade baseline, or one stroke width on screen, whichever is larger.
 *
 * This is a legibility guard — it sets how much route one colour must own before the overlay may
 * change colour again, so a run is never drawn shorter than it is wide. The sparkline has no such
 * guard: its fills are polygons, and a sub-pixel one blends into its column through anti-aliasing
 * instead of coming out invisible.
 */
internal fun minRunLengthM(metresPerPixel: Double): Double =
    maxOf(GRADE_BASELINE_M, MIN_RUN_PX * metresPerPixel)

/**
 * Tiles `[0, routeEndM]` into cells of [cellM], colours each by the band of its mean grade, and
 * merges adjacent cells that land in the same band. No run comes out shorter than [cellM] except
 * the tail, where the route is not a whole number of cells.
 *
 * The mean grade is the chord `(elevAtM(end) - elevAtM(start)) / (end - start)`. A chord rather
 * than a fitted line: it meets the true profile at every cell boundary, where a fit meets it
 * nowhere. A mean rather than the cell's steepest segment: a short ramp inside an otherwise gentle
 * cell would otherwise repaint the whole cell at its own colour.
 */
internal fun resampleRunsToCells(
    routeEndM: Double,
    cellM: Double,
    elevAtM: (Double) -> Double,
    palette: GradePalette,
    climbEdge: Double?,
    descentEdge: Double?,
    neutral: Color,
    readable: Boolean,
): List<GradeRun> {
    // The loop advances by `startM = endM`, and for a cell short enough against the route that
    // addition is a no-op in double precision, so the loop never ends. Bounding the cell
    // count is the stronger precondition: it holds [cellM] many orders of magnitude above the
    // step between doubles near [routeEndM], and caps the work besides. Callers floor the cell
    // at GRADE_BASELINE_M, far inside this.
    if (routeEndM <= 0.0 || cellM <= 0.0 || routeEndM / cellM > MAX_CELLS) return emptyList()
    val runs = mutableListOf<GradeRun>()
    // Tiling starts at 0 rather than at the profile's first vertex — the signature carries no
    // start distance. A profile beginning past 0 would have its leading stretch coloured by a
    // chord clamped flat, so neutral, where the old per-segment walk left it uncoloured. Every
    // profile we decode starts at 0.
    var startM = 0.0
    while (startM < routeEndM) {
        val endM = minOf(startM + cellM, routeEndM)
        val chordPct = ((elevAtM(endM) - elevAtM(startM)) / (endM - startM)) * 100.0
        // Rounded before the band lookup. The chord subtracts two elevations interpolated
        // from vertices held as Float, so a cell inside a stretch of constant grade lands
        // either side of the grade the stretch actually holds — by up to one Float step at
        // the base elevation, spread over the cell. On the 30 m cell that is 4e-4 per cent at
        // 1200 m and 2e-3 per cent at 5000 m; the double arithmetic on top of it contributes
        // 1e-14. Band edges are whole per cents and a steady climb sits on one often enough
        // that this noise alone would stripe it into alternating bands.
        //
        // Rounding to 0.01 per cent is coarser than twice that error at any elevation a road
        // reaches, so both sides of an on-edge grade land back on the edge, and every band
        // edge is a whole multiple of it, so no edge shifts. It stays far finer than the
        // profile can resolve: one elevation quantum, 0.1 m, over a 30 m cell is a third of a
        // per cent, thirty times coarser than what this discards.
        val meanGradePct = round(chordPct * 100.0) / 100.0
        val color =
            gradeBandColor(
                    grade = meanGradePct,
                    palette = palette,
                    climbEdge = climbEdge,
                    descentEdge = descentEdge,
                    neutral = neutral,
                    readable = readable,
                )
                .toArgb()
        val last = runs.lastOrNull()
        if (last != null && last.colorArgb == color) {
            runs[runs.lastIndex] = last.copy(endM = endM)
        } else {
            runs += GradeRun(startM, endM, color)
        }
        startM = endM
    }
    return runs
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

/**
 * Builds gradient polyline specs and chevron symbol specs along a route's elevation profile,
 * mirroring the HUD elevation sparkline. The Karoo SDK `Climb` list is intentionally not used — the
 * rider's mental model of "where it gets coloured" must match the sparkline, and the sparkline is
 * driven purely by the elevation polyline + per-consumer simplification and grade edges. [tuning]
 * is the already-resolved tuning: callers hand it the output of `resolveGradeMapTuning`, so the
 * sparkline-sync question is settled before we are called and can never be answered differently
 * here.
 *
 * Algorithm:
 * 1. Decode the GPS polyline and compute cumulative distance.
 * 2. Decode the elevation polyline and run Visvalingam–Whyatt simplification at
 *    [effectiveMinAreaM2], which scales up from the base [EffectiveGradeMapTuning.simplification]
 *    as [metresPerPixel] grows (zooming out), so the profile coarsens instead of flooding the
 *    overlay with detail no zoom level can render.
 * 3. Resample the simplified profile into fixed-length cells with [resampleRunsToCells], sized by
 *    [minRunLengthM] from the same [metresPerPixel]. Every cell takes a colour from its mean grade:
 *    its grade band's when the mean is past that side's edge, the flat grey when it is not.
 *    Adjacent same-colour cells merge into runs, each emitting a single polyline spanning
 *    `[runStartM, runEndM]`. The runs tile the route, so our overlay covers Karoo's own route line
 *    everywhere, in both directions of travel, and none of them is too short to read.
 * 4. Place chevrons along the whole route with [placeChevronsByCadence], spacing them by the local
 *    blend of grade and grade-change sampled off the same simplified profile, then colour each
 *    placement with the run containing it and drop the placements that sit on no run. Placement is
 *    a property of the route, not of the runs: a run shorter than the local spacing carries a
 *    chevron only when a cadence position happens to fall inside it, so short runs are marked by
 *    their colour alone.
 * 5. If [chevronViewport] is non-null, drop any chevron whose lat/lng falls outside the viewport
 *    bounds. This keeps the emitted symbol count bounded regardless of route length — we only
 *    render what the rider can see.
 *
 * [elevation], when given, is the profile already decoded and is used in place of
 * [routeElevationPolyline]. [ids] names the id family every polyline and chevron takes.
 *
 * Returns empty lists if either polyline is missing.
 */
// Suppressed: the shape of this function is unchanged; taking one more input re-keyed the
// findings the baseline already carried for it.
@Suppress("LongParameterList", "LongMethod", "CyclomaticComplexMethod", "ReturnCount")
internal fun buildGradeMapSpecs(
    routePolyline: String,
    routeElevationPolyline: String?,
    palette: GradePalette,
    readable: Boolean,
    tuning: EffectiveGradeMapTuning,
    includeChevrons: Boolean = true,
    chevronBlend: Double = 0.5,
    chevronGradeFullPct: Double = 15.0,
    chevronChangeWindowM: Double = 60.0,
    chevronChangeFullPctPerM: Double = 0.2,
    chevronSpacingMaxM: Double = 0.0,
    chevronSpacingMinM: Double = 0.0,
    chevronWindowHalfM: Double = 0.0,
    chevronMinSpacingM: Double = 0.0,
    chevronViewport: LatLngBounds? = null,
    capTrimM: Double = 0.0,
    casingCapTrimM: Double = 0.0,
    reversed: Boolean = false,
    metresPerPixel: Double = 0.0,
    routeIndex: RouteIndex? = null,
    matchedRoadLine: MatchedRoadLine? = null,
    ids: GradeMapIds = GradeMapIds.ROUTE,
    elevation: List<Pair<Float, Float>>? = null,
): GradeMapSpecs {
    if (routePolyline.isBlank() || (elevation == null && routeElevationPolyline.isNullOrBlank())) {
        return GradeMapSpecs(emptyList(), emptyList())
    }
    val decoded = decodeGpsPolyline(routePolyline)
    val gps = if (reversed) decoded.asReversed() else decoded
    if (gps.size < 2) return GradeMapSpecs(emptyList(), emptyList())
    val cumDist = cumulativeDistancesM(gps)
    // A matched line belongs to one route line. One built for another route is dropped here,
    // where it would be used, so it can never move this route's band.
    val road = matchedRoadLine?.takeIf { it.points == decoded }
    val rawElev = elevation ?: decodeElevationPolyline(routeElevationPolyline.orEmpty())
    if (rawElev.isEmpty()) return GradeMapSpecs(emptyList(), emptyList())
    val elevPoints =
        visvalingamWhyatt(rawElev, effectiveMinAreaM2(tuning.simplification, metresPerPixel))
    if (elevPoints.size < 2) return GradeMapSpecs(emptyList(), emptyList())

    // Runs are cut on the elevation polyline's distance axis, but drawn by looking their
    // bounds up in arclength over the GPS polyline. The GPS polyline cuts chords across
    // curves, so its arclength runs slightly short of the elevation axis and the gap grows
    // along the route — segment bounds and chevron colours drift, worst at the far end.
    // Scaling elevation-axis distances by the ratio of the two totals pins the ends back
    // together. Chord shortfall stays well within a percent; a ratio outside the guard band
    // means the two polylines do not span the same extent (an elevation profile covering
    // only part of the route), where scaling would misplace every run, so it stays off.
    val elevToGps = profileToGpsScale(cumDist.last(), elevPoints.last().first.toDouble())

    // The runs have one derivation: the profile is resampled into cells and each takes the
    // band of its mean grade, so the vertex spacing decides nothing about where a colour may
    // change. Every cell gets a colour, so the runs tile the route and no gap can open onto
    // the line underneath.
    val runs =
        resampleRunsToCells(
            routeEndM = elevPoints.last().first.toDouble(),
            // Below 2.5 m/px (MIN_RUN_PX * metresPerPixel < GRADE_BASELINE_M) the 30 m floor
            // binds and this is unchanged from zoomed-in; it only grows zoomed out.
            cellM = minRunLengthM(metresPerPixel),
            elevAtM = { distanceM -> elevationAtM(elevPoints, distanceM) },
            palette = palette,
            climbEdge = tuning.climbEdge,
            descentEdge = tuning.descentEdge,
            neutral = mapNeutral(palette, readable),
            readable = readable,
        )

    // The band tiles the whole route: a run inside the emphasis edges draws in the map neutral
    // at full width, so the band never changes width along the route and the native line and
    // its chevrons stay covered end to end. Emphasis only decides which runs take a colour.
    //
    // Runs are cut where a visit begins or ends, so a piece belongs to exactly one pass over
    // its ground and can be hidden with that pass. The index is a property of the route, not
    // of the colouring, so callers hand in the one they built when the route loaded.
    val index = routeIndex ?: buildRouteIndex(gps, cumDist)
    val pieces =
        cutRunsByVisits(
            runs.map { GradeRun(it.startM * elevToGps, it.endM * elevToGps, it.colorArgb) },
            index,
        )
    val polylines = mutableListOf<GradeMapPolylineSpec>()
    pieces.forEachIndexed { idx, piece ->
        // Only the route's own two ends overhang the coloured extent via the renderer's round
        // line-cap, so only those are pulled in and the cap lands on the true endpoint.
        // Interior junctions stay full (cap overlap, no gap).
        val atRouteStart = idx == 0
        val atRouteEnd = idx == pieces.lastIndex
        val (drawStart, drawEnd) =
            drawnExtent(piece.startM, piece.endM, atRouteStart, atRouteEnd, capTrimM)
        val (casingStart, casingEnd) =
            drawnExtent(piece.startM, piece.endM, atRouteStart, atRouteEnd, casingCapTrimM)
        // The one step a matched road changes: turning a piece's distances into coordinates.
        val sub =
            road?.pointsBetween(drawStart, drawEnd, reversed)
                ?: extractSubPolyline(gps, cumDist, drawStart, drawEnd)
        val casingSub =
            road?.pointsBetween(casingStart, casingEnd, reversed)
                ?: extractSubPolyline(gps, cumDist, casingStart, casingEnd)
        if (sub.size >= 2 && casingSub.size >= 2) {
            polylines +=
                GradeMapPolylineSpec(
                    id = ids.segment(idx),
                    encoded = encodeGpsPolyline(sub),
                    colorArgb = piece.colorArgb,
                    trimStart = atRouteStart,
                    trimEnd = atRouteEnd,
                    casingEncoded = encodeGpsPolyline(casingSub),
                    visitKey = piece.visitKey,
                    startM = piece.startM,
                    endM = piece.endM,
                    depth = piece.depth,
                )
        }
    }
    // Cap-trim shifts where the polylines are drawn, never where chevrons sit, so placement
    // runs against the untrimmed run bounds.
    val chevronPlacements =
        if (includeChevrons) {
            // Grade and grade-change are read off the already-simplified profile, on the
            // elevation distance axis, then queried at GPS-axis distances via elevToGps. The
            // simplification has removed the jitter, so a change here is real, not noise.
            fun gradeAtElevM(d: Double): Double {
                val a = elevationAtM(elevPoints, d - 1.0)
                val b = elevationAtM(elevPoints, d + 1.0)
                return (b - a) / 2.0 * 100.0
            }
            val w = chevronChangeWindowM.coerceAtLeast(1.0)
            val gradeAtM: (Double) -> Double = { gpsM -> gradeAtElevM(gpsM / elevToGps) }
            val changeAtM: (Double) -> Double = { gpsM ->
                val d = gpsM / elevToGps
                abs(gradeAtElevM(d + w) - gradeAtElevM(d - w)) / (2.0 * w)
            }
            placeChevronsByCadence(
                gps = gps,
                cumDist = cumDist,
                gradeAtM = gradeAtM,
                changeAtM = changeAtM,
                alpha = chevronBlend,
                gradeFullPct = chevronGradeFullPct,
                changeFullPctPerM = chevronChangeFullPctPerM,
                spacingMaxM = chevronSpacingMaxM,
                spacingMinM = chevronSpacingMinM,
                collisionRadiusM = chevronMinSpacingM,
                windowHalfM = chevronWindowHalfM,
                // With a matched road the marks sit on it, as the band does.
                positionAt =
                    road?.let { line -> { distanceM -> line.positionAt(distanceM, reversed) } },
            )
        } else {
            emptyList()
        }
    // Placements and runs both come in route order, so one cursor walks the runs once instead
    // of a search from the first run per chevron.
    var runCursor = 0
    val chevrons = chevronPlacements.mapIndexedNotNull { idx, placement ->
        while (runCursor < runs.size && placement.distanceM >= runs[runCursor].endM * elevToGps) {
            runCursor++
        }
        val run =
            runs.getOrNull(runCursor)?.takeIf { placement.distanceM >= it.startM * elevToGps }
                ?: return@mapIndexedNotNull null
        ClimbChevronSpec(
            // Indexed over every placement on the route, so an id stays put when a
            // neighbouring run changes colour or the run list is re-cut.
            id = ids.chevron(idx),
            lat = placement.lat,
            lng = placement.lng,
            bearingDeg = placement.bearingDeg,
            colorArgb = run.colorArgb,
            distanceM = placement.distanceM,
        )
    }
    val filteredChevrons =
        if (chevronViewport != null) {
            chevrons.filter { chevronViewport.contains(it.lat, it.lng) }
        } else {
            chevrons
        }
    return GradeMapSpecs(
        polylines = polylines,
        chevrons = filteredChevrons,
        segmentIdSpan = pieces.size,
        chevronIdSpan = chevronPlacements.size,
    )
}
