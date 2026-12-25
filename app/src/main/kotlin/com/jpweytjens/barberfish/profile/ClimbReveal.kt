package com.jpweytjens.barberfish.profile

import com.jpweytjens.barberfish.datatype.shared.elevationAt
import com.jpweytjens.barberfish.extension.SparklineMode

// Breathing room at the ends of the climb frame, as a fraction of climb length clamped to a
// floor and a cap. The lead (left) just keeps the position dot off the edge during the
// approach, so it is small; the tail (right) keeps the summit crest/POI off the edge. Both
// stay bounded so the longest climbs don't drag kilometres of terrain into the frame.
internal const val CLIMB_LEAD_MARGIN_FRAC = 0.03f
internal const val CLIMB_TAIL_MARGIN_FRAC = 0.08f
internal const val CLIMB_FRAME_MARGIN_MIN_M = 100f
internal const val CLIMB_FRAME_MARGIN_MAX_M = 800f

internal data class ClimbReveal(
    val visible: Boolean,
    val windowOverride: Pair<Float, Float>?,
    // "Climb n/total" heads-up shown in the strip during the counter phase, before the profile.
    val counterText: String? = null,
)

private data class ClimbFrame(
    val foot: Float,
    val summit: Float,
    val approachM: Float,
    val leadM: Float,
    val tailM: Float,
)

/**
 * Climb-only visibility for the HUD sparkline, shared by the live flow and the config preview. In
 * [SparklineMode.CLIMBS] each climb runs through three phases as you ride up to it: a counter phase
 * ("Climb n/total" text) one approach-length before the profile reveals, then the elevation profile
 * pinned to the climb (foot → top, left edge tracking you through the approach), then it hides past
 * the summit. [SparklineMode.OFF] hides it; [SparklineMode.ON] shows it with no window override.
 * Approach distance scales with the PCS climb score (see [climbApproachM]).
 */
internal fun resolveClimbReveal(
    mode: SparklineMode,
    climbRanges: List<Pair<Float, Float>>,
    elevationPoints: List<Pair<Float, Float>>,
    positionM: Float,
): ClimbReveal =
    when (mode) {
        SparklineMode.OFF -> ClimbReveal(visible = false, windowOverride = null)
        SparklineMode.ON -> ClimbReveal(visible = true, windowOverride = null)
        SparklineMode.CLIMBS -> {
            val frames = climbRanges.mapNotNull { (startM, endM) ->
                val startElev = elevationAt(elevationPoints, startM) ?: return@mapNotNull null
                val endElev = elevationAt(elevationPoints, endM) ?: return@mapNotNull null
                if (endElev <= startElev) return@mapNotNull null
                val lengthF = endM - startM
                val gradePct = if (lengthF > 0f) (endElev - startElev) / lengthF * 100.0 else 0.0
                val approachM = climbApproachM(pcsClimbScore(gradePct, lengthF.toDouble()))
                val leadM =
                    (lengthF * CLIMB_LEAD_MARGIN_FRAC).coerceIn(
                        CLIMB_FRAME_MARGIN_MIN_M,
                        CLIMB_FRAME_MARGIN_MAX_M,
                    )
                val tailM =
                    (lengthF * CLIMB_TAIL_MARGIN_FRAC).coerceIn(
                        CLIMB_FRAME_MARGIN_MIN_M,
                        CLIMB_FRAME_MARGIN_MAX_M,
                    )
                ClimbFrame(startM, endM, approachM, leadM, tailM)
            }
            val total = frames.size
            // Active from one approach before the counter through the summit tail; nearest finish
            // wins.
            val active =
                frames
                    .withIndex()
                    .filter { (_, f) ->
                        positionM in (f.foot - 2f * f.approachM)..(f.summit + f.tailM)
                    }
                    .minByOrNull { it.value.summit }
            when {
                active == null -> ClimbReveal(visible = false, windowOverride = null)
                positionM < active.value.foot - active.value.approachM ->
                    // Counter phase: heads-up text before the profile reveals.
                    ClimbReveal(
                        visible = true,
                        windowOverride = null,
                        counterText = "Climb ${active.index + 1}/$total",
                    )
                else -> {
                    // Profile phase: left edge tracks the rider through the approach (lead-in
                    // shrinks),
                    // then locks at the foot; the lead margin keeps the dot off the left edge and
                    // the
                    // tail keeps the summit off the right.
                    val f = active.value
                    val windowStart = minOf(positionM, f.foot) - f.leadM
                    // Clamped to the profile, so the frame never reaches past the route's ends.
                    ClimbReveal(
                        visible = true,
                        windowOverride =
                            windowStart.coerceAtLeast(elevationPoints.first().first) to
                                (f.summit + f.tailM).coerceAtMost(elevationPoints.last().first),
                    )
                }
            }
        }
    }
