package com.jpweytjens.barberfish.profile

// Finer than typical elevation polyline spacing (~80-100m), GPS movement per render irrelevant
private const val WARP_STEP_TARGET_M = 25f

/**
 * Position-tracking window for the default (non-climb) mode: [lookaheadM] wide, clamped to the
 * route bounds so the strip fills the full width, but never so tight that the rider ends up on a
 * window edge. An edge maps to x = 0 (or x = widthPx), so a rider sitting on one would draw the
 * position dot half outside the bitmap.
 *
 * The reserve is [markerEdgeMarginM], the route distance one dot radius covers, so at the route
 * ends the dot still reads as sitting on the edge and the empty strip in front of the route is no
 * wider than the dot itself. The climb frame in [resolveClimbReveal] reserves its own margins the
 * same way.
 */
internal fun sparklineWindow(
    firstDist: Float,
    lastDist: Float,
    positionM: Float,
    lookaheadM: Float,
    positionFraction: Float,
    widthPx: Int,
    logWarpK: Float,
): Pair<Float, Float> {
    val edgeMarginM = markerEdgeMarginM(lookaheadM, widthPx, logWarpK)
    val end =
        (positionM - lookaheadM * positionFraction + lookaheadM)
            .coerceAtMost(lastDist)
            .coerceAtLeast(positionM + edgeMarginM)
    val start = (end - lookaheadM).coerceAtLeast(firstDist).coerceAtMost(positionM - edgeMarginM)
    return start to end
}

/**
 * Window that fits a line [lengthM] long to a strip [widthPx] wide, whatever the lookahead or warp:
 * the line starts one pad (plus the rounding pixel [markerEdgeMarginM] also asks for) in from the
 * left edge and ends as far from the right. With `p` that share of the strip, a margin `m` on each
 * side gives `p = m / (L + 2m)`, so `m = p * L / (1 - 2p)`. Pass it as `windowOverride`, which the
 * renderer maps linearly as given. A strip too narrow for two pads caps `p` at a quarter, which
 * keeps the window finite.
 */
internal fun rejoinWindow(lengthM: Float, widthPx: Int): Pair<Float, Float> {
    val padFraction = markerPadFraction(widthPx).coerceAtMost(0.25f)
    val marginM = padFraction * lengthM / (1f - 2f * padFraction)
    return -marginM to lengthM + marginM
}

/**
 * Route distance that spans [MARKER_PAD_PX] pixels right at the rider, where [buildWarpedXMapper]
 * packs the most pixels per metre.
 *
 * Pixels per metre there are `(1 + logWarpK) / totalBudget * widthPx`. At either route end the
 * window lies entirely on one side of the rider, so the budget integrates to `lookaheadM * (1 +
 * 2(1 - exp(-logWarpK / 2)))`, and the pad's own share of that budget is folded back in so the
 * result holds once the window has been widened by it.
 *
 * That closed form lands within about a pixel of the mapper's discrete stepping (density is not
 * quite flat across the reserve, and the window at a route end is not quite `lookaheadM` wide), so
 * it asks for one pixel more than the pad to keep the dot on the inside of the rounding. Pinned by
 * `position_dot_clears_the_marker_pad_at_both_route_ends`.
 */
private fun markerEdgeMarginM(lookaheadM: Float, widthPx: Int, logWarpK: Float): Float {
    val padFraction = markerPadFraction(widthPx).coerceAtMost(0.5f)
    val oneSidedBudget = lookaheadM * (1f + 2f * (1f - kotlin.math.exp(-logWarpK / 2f)))
    return padFraction * oneSidedBudget / ((1f + logWarpK) * (1f - padFraction))
}

// The uncapped share of a strip [widthPx] wide that a marker pad and its rounding pixel take.
private fun markerPadFraction(widthPx: Int): Float = (MARKER_PAD_PX + 1f) / widthPx.coerceAtLeast(1)

/**
 * Builds a monotonic function mapping a route distance in metres to a screen x-coordinate in
 * [0, widthPx]. Applies log-warp so pixels near [positionM] get more density than pixels farther
 * away: `mag(d) = 1 + K·exp(-normalised_distance · K/2)`. With `logWarpK = 0f` the mapping
 * collapses to linear (every metre gets one pixel budget).
 */
internal fun buildWarpedXMapper(
    windowStart: Float,
    windowEnd: Float,
    positionM: Float,
    lookaheadM: Float,
    widthPx: Int,
    logWarpK: Float,
): (Float) -> Float {
    val steps = (lookaheadM / WARP_STEP_TARGET_M).toInt()
    val cumulative = FloatArray(steps + 1)
    val stepM = (windowEnd - windowStart) / steps
    for (step in 0 until steps) {
        val routeDistanceM = windowStart + step * stepM
        val normalisedDistanceFromDot = kotlin.math.abs(routeDistanceM - positionM) / lookaheadM
        val pixelsPerMetre =
            1f + logWarpK * kotlin.math.exp(-normalisedDistanceFromDot * logWarpK * 0.5f)
        cumulative[step + 1] = cumulative[step] + pixelsPerMetre * stepM
    }
    val totalBudget = cumulative[steps]
    return { routeDistanceM ->
        val windowFraction =
            ((routeDistanceM - windowStart) / (windowEnd - windowStart)).coerceIn(0f, 1f)
        val lookupIndex = windowFraction * steps
        val lowerStep = lookupIndex.toInt().coerceIn(0, steps - 1)
        val interpolationFraction = lookupIndex - lowerStep
        val budgetConsumed =
            cumulative[lowerStep] +
                interpolationFraction * (cumulative[lowerStep + 1] - cumulative[lowerStep])
        ((budgetConsumed / totalBudget) * widthPx).coerceIn(0f, widthPx.toFloat())
    }
}
