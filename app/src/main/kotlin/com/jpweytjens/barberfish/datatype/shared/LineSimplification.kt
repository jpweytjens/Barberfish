package com.jpweytjens.barberfish.datatype.shared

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
