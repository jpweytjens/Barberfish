package com.jpweytjens.barberfish.profile

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.graphics.toArgb
import com.jpweytjens.barberfish.datatype.shared.BarberfishYellow
import com.jpweytjens.barberfish.datatype.shared.CLIMBER_BLUE
import com.jpweytjens.barberfish.datatype.shared.SPARKLINE_PAST_CLIMB
import com.jpweytjens.barberfish.datatype.shared.SPARKLINE_PAST_OUTLINE
import com.jpweytjens.barberfish.datatype.shared.SPARKLINE_PAST_OVERLAY_DAY
import com.jpweytjens.barberfish.datatype.shared.SPARKLINE_PAST_OVERLAY_NIGHT
import com.jpweytjens.barberfish.datatype.shared.SPARKLINE_POI_FILL_DAY
import com.jpweytjens.barberfish.datatype.shared.SPARKLINE_POI_FILL_NIGHT
import com.jpweytjens.barberfish.datatype.shared.SPARKLINE_SILHOUETTE_DAY
import com.jpweytjens.barberfish.datatype.shared.SPARKLINE_SILHOUETTE_NIGHT
import com.jpweytjens.barberfish.datatype.shared.gradeBandColor
import com.jpweytjens.barberfish.extension.GradePalette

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
 * Simplifies an elevation polyline using Visvalingam–Whyatt.
 *
 * Repeatedly removes the interior point whose triangle with its two live neighbours has the
 * smallest area, stopping when the smallest remaining area ≥ [minAreaM2]. Endpoints are always
 * preserved. Input is `(distanceM, elevationM)` pairs, so the triangle area is in m² and has a
 * direct physical meaning: roughly the smallest bump (width × height) the simplifier refuses to
 * erase.
 *
 * Returns [points] unchanged when `points.size < 3` or `minAreaM2 <= 0f`.
 */
internal fun visvalingamWhyatt(
    points: List<Pair<Float, Float>>,
    minAreaM2: Float,
): List<Pair<Float, Float>> {
    if (minAreaM2 <= 0f) return points
    // Area-tolerance mode: drop points until the smallest effective area meets the floor.
    return vwSimplify(points) { smallestArea, _ -> smallestArea >= minAreaM2 }
}

/**
 * Visvalingam-Whyatt simplified to a fixed vertex budget: keeps the [targetCount] most significant
 * points (by effective area) and drops the rest. Unlike the area-tolerance variant this
 * self-normalises across route lengths, so a given level reads equally coarse on a short route or a
 * long one. Used by the whole-route overview, where absolute m² thresholds are invisible at
 * full-route zoom. Returns [points] unchanged when it already has at most [targetCount] points.
 */
internal fun visvalingamToCount(
    points: List<Pair<Float, Float>>,
    targetCount: Int,
): List<Pair<Float, Float>> {
    if (points.size <= targetCount) return points
    return vwSimplify(points) { _, aliveCount -> aliveCount <= targetCount }
}

/**
 * Shared Visvalingam-Whyatt core. Repeatedly removes the interior point whose triangle with its two
 * live neighbours has the smallest area (the canonical VW ranking), stopping when [stop] returns
 * true for the smallest remaining area and the current live-point count. Endpoints are always
 * preserved. Input is `(distanceM, elevationM)` pairs, so the triangle area is in m² and has a
 * direct physical meaning.
 */
private fun vwSimplify(
    points: List<Pair<Float, Float>>,
    stop: (smallestArea: Float, aliveCount: Int) -> Boolean,
): List<Pair<Float, Float>> {
    if (points.size < 3) return points

    val n = points.size
    val prev = IntArray(n) { it - 1 }
    val next = IntArray(n) { it + 1 }
    val alive = BooleanArray(n) { true }
    val version = IntArray(n) // bump to invalidate stale heap entries
    var aliveCount = n

    fun triArea(i: Int): Float {
        val p = prev[i]
        val q = next[i]
        val (d1, e1) = points[p]
        val (d2, e2) = points[i]
        val (d3, e3) = points[q]
        return 0.5f * kotlin.math.abs((d2 - d1) * (e3 - e1) - (d3 - d1) * (e2 - e1))
    }

    data class HeapEntry(val index: Int, val area: Float, val ver: Int)
    val heap = java.util.PriorityQueue<HeapEntry>(n, compareBy { it.area })
    for (i in 1 until n - 1) heap.add(HeapEntry(i, triArea(i), version[i]))

    while (true) {
        val top = heap.poll() ?: break
        if (!alive[top.index] || top.ver != version[top.index]) continue
        if (stop(top.area, aliveCount)) break

        // Remove point `top.index` from the linked list.
        val l = prev[top.index]
        val r = next[top.index]
        alive[top.index] = false
        next[l] = r
        prev[r] = l
        aliveCount--

        // Re-enqueue each neighbour with a refreshed area, unless it is an endpoint.
        if (l > 0) {
            version[l]++
            heap.add(HeapEntry(l, triArea(l), version[l]))
        }
        if (r < n - 1) {
            version[r]++
            heap.add(HeapEntry(r, triArea(r), version[r]))
        }
    }

    val out = ArrayList<Pair<Float, Float>>(n)
    var i = 0
    while (i < n) {
        out.add(points[i])
        i = next[i]
    }
    return out
}

/**
 * Renders a Tufte-style elevation sparkline strip. Returns a bitmap plus the current ratchet range;
 * the bitmap is null if [elevationPoints] is empty.
 *
 * Rendering layers (bottom to top):
 * 1. Ahead silhouette fill (~6% alpha; white on night, black on day)
 * 2. Climb and descent fills, coloured by gradeBandColor() from [climbEdge] and [descentEdge];
 *    consecutive same-colour segments are merged into a single polygon to eliminate seams. 2b.
 *    Overlay on the past region to grey out grade fills behind the dot (night: 55% alpha black;
 *    day: 78% alpha mid-grey — grey desaturates bright grade colours more effectively than white,
 *    which just pastels them)
 * 3. Past outline (left of dot): opaque grey(100,100,100), strokeWidth 3px
 * 4. Ahead outline (right of dot): opaque white on night / black on day, strokeWidth 3px
 * 5. Position dot: circle radius [DOT_RADIUS_PX], colour from [dotColor] (default teal)
 */
private const val RATCHET_DECAY_M_PER_M = 40f / 1000f // 40 m scale decay per 1000 m ridden
private const val DOT_RADIUS_PX = 7f
private const val POI_RADIUS_PX = 7f
private const val MARKER_STROKE_PX = 1.5f
// Half-stroke + radius, ceil'd: keeps the stroked outer edge of the dot/POI inside the bitmap.
internal const val MARKER_PAD_PX = 8f

/** Consecutive segments of one fill colour: the points from the run's first to its last. */
internal data class FillRun(val points: List<Pair<Float, Float>>, val color: Int)

/**
 * Groups the segments of [points] into same-colour runs, one polygon each, so segments of one
 * colour share no vertical seam. [colorOf] maps a segment's grade in percent to its fill colour, or
 * null for a segment that draws no fill; a null segment ends the run before it, and so does a
 * change of colour or a segment that does not advance along the road. Every run is kept, however
 * narrow the x mapping makes it: a sub-pixel polygon blends into its column through anti-aliasing,
 * so a far-end stretch too compressed to resolve shows the mix of its bands rather than a gap. Not
 * the map overlay's minRunLengthM, which is a legibility guard sized to the stroke width and
 * decides where a colour may change at all.
 */
internal fun gradeFillRuns(
    points: List<Pair<Float, Float>>,
    colorOf: (grade: Double) -> Int?,
): List<FillRun> {
    val runs = mutableListOf<FillRun>()
    var runColor: Int? = null
    val runPts = mutableListOf<Pair<Float, Float>>()

    fun flushRun() {
        runColor?.let { runs.add(FillRun(runPts.toList(), it)) }
        runPts.clear()
        runColor = null
    }

    for (i in 0 until points.lastIndex) {
        val (d1, e1) = points[i]
        val (d2, e2) = points[i + 1]
        val distDelta = d2 - d1
        if (distDelta <= 0f) {
            flushRun()
            continue
        }
        val segColor = colorOf((e2 - e1) / distDelta * 100.0)
        if (segColor == null) {
            flushRun()
            continue
        }
        if (segColor != runColor) {
            flushRun()
            runColor = segColor
        }
        if (runPts.isEmpty()) runPts.add(d1 to e1)
        runPts.add(d2 to e2)
    }
    flushRun()
    return runs
}

/** Result of [renderElevationSparkline]. Destructurable for call-site convenience. */
internal data class ElevationSparklineResult(val bitmap: Bitmap?, val displayedRange: Float)

internal fun renderElevationSparkline(
    elevationPoints: List<Pair<Float, Float>>, // (distanceM, elevationM)
    positionM: Float,
    widthPx: Int,
    heightPx: Int,
    density: Float,
    palette: GradePalette,
    readable: Boolean,
    lookaheadM: Float = 10_000f,
    climbEdge: Double? = null,
    descentEdge: Double? = null,
    displayedRange: Float = 0f,
    distanceDeltaM: Float = 0f,
    dotColor: Int = BarberfishYellow.toArgb(),
    isNightMode: Boolean = true,
    minElevRangeM: Float = 50f,
    logWarpK: Float = 8f,
    positionFraction: Float = 0.05f,
    climbRanges: List<Pair<Float, Float>> = emptyList(),
    showClimbs: Boolean = false,
    poiDistances: List<Float> = emptyList(),
    showPois: Boolean = false,
    windowOverride: Pair<Float, Float>? = null,
): ElevationSparklineResult {
    if (elevationPoints.isEmpty()) return ElevationSparklineResult(null, displayedRange)

    val firstDist = elevationPoints.first().first
    val lastDist = elevationPoints.last().first
    val windowStart: Float
    val windowEnd: Float
    val effWarpK: Float
    if (windowOverride != null) {
        // Climb-only mode: pin the frame to the climb (foot → top) and map linearly —
        // warp centred on the rider is meaningless while approaching from outside the window.
        windowStart = windowOverride.first
        windowEnd = windowOverride.second
        effWarpK = 0f
    } else {
        val window =
            lookaheadWindow(
                firstDist,
                lastDist,
                positionM,
                lookaheadM,
                positionFraction,
                widthPx,
                logWarpK,
            )
        windowStart = window.first
        windowEnd = window.second
        effWarpK = logWarpK
    }

    // Include one point beyond each edge so segments spanning the window boundary
    // are partially drawn instead of popping in only when fully visible.
    val firstInside = elevationPoints.indexOfFirst { it.first >= windowStart }
    val lastInside = elevationPoints.indexOfLast { it.first <= windowEnd }
    if (firstInside < 0 || lastInside < 0 || firstInside > lastInside + 1) {
        return ElevationSparklineResult(null, displayedRange)
    }
    val sliceStart = (firstInside - 1).coerceAtLeast(0)
    val sliceEnd = (lastInside + 1).coerceAtMost(elevationPoints.lastIndex)
    val visible = elevationPoints.subList(sliceStart, sliceEnd + 1)
    if (visible.isEmpty()) return ElevationSparklineResult(null, displayedRange)

    // Y-axis: derived from the visible window only.
    // The ratchet below still stabilises the scale during climbs that *are* on screen.
    val elevMin = visible.minOf { it.second }
    val elevMax = visible.maxOf { it.second }
    val elevRange = (elevMax - elevMin).coerceAtLeast(minElevRangeM)

    // Ratchet: grow instantly, decay slowly as distance is ridden.
    val newDisplayedRange =
        if (elevRange > displayedRange) elevRange
        else (displayedRange - RATCHET_DECAY_M_PER_M * distanceDeltaM).coerceAtLeast(elevRange)

    val toX = buildWarpedXMapper(windowStart, windowEnd, positionM, lookaheadM, widthPx, effWarpK)
    fun toY(e: Float) =
        (heightPx -
                (e - elevMin) / newDisplayedRange * (heightPx - 2 * MARKER_PAD_PX) -
                MARKER_PAD_PX)
            .coerceIn(0f, heightPx.toFloat())

    // Partition `visible` around positionM once. Points exactly at positionM appear in
    // both lists so past/ahead polygons meet cleanly at the dot (mirrors the old
    // `d <= positionM` / `d >= positionM` filter semantics).
    val pastEnd =
        visible.indexOfFirst { it.first > positionM }.let { if (it < 0) visible.size else it }
    val aheadStart =
        visible.indexOfFirst { it.first >= positionM }.let { if (it < 0) visible.size else it }
    val pastSilPts = visible.subList(0, pastEnd)
    val aheadSilPts = visible.subList(aheadStart, visible.size)

    val dotX = toX(positionM)
    // Linear-interpolated elevation at positionM keeps the dot on the outline since
    // the outline pass below uses the same interpolation at the positionM breakpoint.
    // When the rider is outside the window (climb-only approach phase), anchor the dot to
    // the nearest edge (the climb foot) instead of dropping to the bottom fallback.
    val dotAnchorM = positionM.coerceIn(windowStart, windowEnd)
    val dotY = elevationAt(visible, dotAnchorM)?.let { toY(it) } ?: (heightPx * 0.9f)

    val bitmap =
        Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888).also {
            it.density = Bitmap.DENSITY_NONE // prevent RemoteViews auto-scaling; fitXY handles fill
        }
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // 1. Ahead silhouette fill — subtle (~6% alpha)
    if (aheadSilPts.isNotEmpty()) {
        paint.style = Paint.Style.FILL
        paint.color =
            (if (isNightMode) SPARKLINE_SILHOUETTE_NIGHT else SPARKLINE_SILHOUETTE_DAY).toArgb()
        val path =
            Path().apply {
                moveTo(dotX, dotY)
                aheadSilPts.forEach { (d, e) -> lineTo(toX(d), toY(e)) }
                lineTo(toX(aheadSilPts.last().first), heightPx.toFloat())
                lineTo(dotX, heightPx.toFloat())
                close()
            }
        canvas.drawPath(path, paint)
    }

    // 2. Climb fills: one polygon per same-colour run, so segments of one colour share no seam.
    // The silhouette is this strip's neutral: a segment inside the edges draws no polygon at
    // all and the silhouette painted in step 1 shows through.
    paint.style = Paint.Style.FILL
    val neutral = if (isNightMode) SPARKLINE_SILHOUETTE_NIGHT else SPARKLINE_SILHOUETTE_DAY
    val fillRuns =
        gradeFillRuns(visible) { grade ->
            val resolved =
                gradeBandColor(
                    grade = grade,
                    palette = palette,
                    climbEdge = climbEdge,
                    descentEdge = descentEdge,
                    neutral = neutral,
                    readable = readable,
                    isNightMode = isNightMode,
                )
            if (resolved == neutral) null else resolved.toArgb()
        }
    fillRuns.forEach { run ->
        val path = Path()
        path.moveTo(toX(run.points.first().first), toY(run.points.first().second))
        run.points.drop(1).forEach { (d, e) -> path.lineTo(toX(d), toY(e)) }
        path.lineTo(toX(run.points.last().first), heightPx.toFloat())
        path.lineTo(toX(run.points.first().first), heightPx.toFloat())
        path.close()
        paint.color = run.color
        canvas.drawPath(path, paint)
    }

    // 2b. Dark overlay on past region to grey out grade fills
    if (pastSilPts.isNotEmpty()) {
        paint.style = Paint.Style.FILL
        paint.color =
            (if (isNightMode) SPARKLINE_PAST_OVERLAY_NIGHT else SPARKLINE_PAST_OVERLAY_DAY).toArgb()
        val path =
            Path().apply {
                moveTo(toX(pastSilPts.first().first), toY(pastSilPts.first().second))
                pastSilPts.drop(1).forEach { (d, e) -> lineTo(toX(d), toY(e)) }
                lineTo(dotX, dotY)
                lineTo(dotX, heightPx.toFloat())
                lineTo(toX(pastSilPts.first().first), heightPx.toFloat())
                close()
            }
        canvas.drawPath(path, paint)
    }

    // 3+4. Outline — single walk over `visible` with per-segment colour. Splits each
    // polyline segment at positionM and at climb boundaries so colour transitions land
    // on the exact breakpoint rather than at polyline-sample midpoints. Colour roles:
    //   past + climb  → muted blue   (CLIMBER_BLUE blended halfway with the past grey)
    //   past          → past grey    (matches the existing dim-past treatment)
    //   ahead + climb → CLIMBER_BLUE
    //   ahead         → white (night) / black (day)
    if (visible.size >= 2) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.strokeJoin = Paint.Join.ROUND

        val pastGrey = SPARKLINE_PAST_OUTLINE.toArgb()
        val aheadColor =
            if (isNightMode) android.graphics.Color.WHITE else android.graphics.Color.BLACK
        val aheadClimb = CLIMBER_BLUE.toArgb()
        val pastClimb = SPARKLINE_PAST_CLIMB.toArgb()

        val visibleStart = visible.first().first
        val visibleEnd = visible.last().first
        val breakpoints =
            sortedSetOf<Float>().apply {
                if (positionM in visibleStart..visibleEnd) add(positionM)
                if (showClimbs) {
                    climbRanges.forEach { (s, e) ->
                        if (s in visibleStart..visibleEnd) add(s)
                        if (e in visibleStart..visibleEnd) add(e)
                    }
                }
            }

        // Build a walkable polyline that includes interpolated points at every breakpoint.
        val walkable = ArrayList<Pair<Float, Float>>(visible.size + breakpoints.size)
        walkable.add(visible[0])
        for (i in 0 until visible.lastIndex) {
            val (d1, e1) = visible[i]
            val (d2, e2) = visible[i + 1]
            if (d2 > d1) {
                breakpoints.subSet(d1, false, d2, false).forEach { c ->
                    val t = (c - d1) / (d2 - d1)
                    walkable.add(c to (e1 + (e2 - e1) * t))
                }
            }
            walkable.add(visible[i + 1])
        }

        fun colorAt(d: Float): Int {
            val isPast = d < positionM
            val isClimb = showClimbs && climbRanges.any { (s, e) -> d in s..e }
            return when {
                isPast && isClimb -> pastClimb
                isPast -> pastGrey
                isClimb -> aheadClimb
                else -> aheadColor
            }
        }

        // Walk walkable, batching consecutive same-colour sub-segments into one Path each.
        var runStart = 0
        while (runStart < walkable.lastIndex) {
            val midD = (walkable[runStart].first + walkable[runStart + 1].first) / 2f
            val runColor = colorAt(midD)
            var runEnd = runStart + 1
            while (runEnd < walkable.lastIndex) {
                val nextMidD = (walkable[runEnd].first + walkable[runEnd + 1].first) / 2f
                if (colorAt(nextMidD) != runColor) break
                runEnd++
            }
            val path =
                Path().apply {
                    val (d0, e0) = walkable[runStart]
                    moveTo(toX(d0), toY(e0))
                    for (j in runStart + 1..runEnd) {
                        val (d, e) = walkable[j]
                        lineTo(toX(d), toY(e))
                    }
                }
            paint.color = runColor
            canvas.drawPath(path, paint)
            runStart = runEnd
        }
    }

    // 4c. POI markers — generic filled circle, drawn under the position dot.
    // Past markers use the past-outline grey to match the muting applied to the past
    // outline; ahead markers keep their bright fill so upcoming POIs stay legible.
    if (showPois && poiDistances.isNotEmpty()) {
        val aheadFill =
            (if (isNightMode) SPARKLINE_POI_FILL_NIGHT else SPARKLINE_POI_FILL_DAY).toArgb()
        val aheadStroke =
            if (isNightMode) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        val pastFill = SPARKLINE_PAST_OUTLINE.toArgb()
        val pastStroke =
            if (isNightMode) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        for (d in poiDistances) {
            if (d < windowStart || d > windowEnd) continue
            val elev = elevationAt(visible, d) ?: continue
            val cx = toX(d)
            val cy = toY(elev).coerceIn(MARKER_PAD_PX, heightPx - MARKER_PAD_PX)
            val isPast = d < positionM
            paint.style = Paint.Style.FILL
            paint.color = if (isPast) pastFill else aheadFill
            canvas.drawCircle(cx, cy, POI_RADIUS_PX, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = MARKER_STROKE_PX
            paint.color = if (isPast) pastStroke else aheadStroke
            canvas.drawCircle(cx, cy, POI_RADIUS_PX, paint)
        }
    }

    // 5. Position dot — matches POI markers in size and outline so they share visual weight.
    paint.style = Paint.Style.FILL
    paint.color = dotColor
    canvas.drawCircle(dotX, dotY, DOT_RADIUS_PX, paint)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = MARKER_STROKE_PX
    paint.color = if (isNightMode) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    canvas.drawCircle(dotX, dotY, DOT_RADIUS_PX, paint)

    return ElevationSparklineResult(bitmap, newDisplayedRange)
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
