package com.jpweytjens.barberfish.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.jpweytjens.barberfish.datatype.shared.ClimbPreviewFixture
import com.jpweytjens.barberfish.datatype.shared.LemonYellow
import com.jpweytjens.barberfish.datatype.shared.buildGradeMapSpecs
import com.jpweytjens.barberfish.datatype.shared.cumulativeDistancesM
import com.jpweytjens.barberfish.datatype.shared.decodeGpsPolyline
import com.jpweytjens.barberfish.datatype.shared.gradeChevronDrawable
import com.jpweytjens.barberfish.datatype.shared.mercatorBoundsAspect
import com.jpweytjens.barberfish.datatype.shared.placeChevronsByCadence
import com.jpweytjens.barberfish.datatype.shared.projectToUnit
import com.jpweytjens.barberfish.datatype.shared.resolveGradeMapTuning
import com.jpweytjens.barberfish.extension.GradeMapConfig
import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.extension.SparklineConfig
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// Fixed preview "zoom": the fixture's macro band runs are curated to stay comfortably
// longer than this spacing, so at MEDIUM and HEAVY simplification every coloured run
// contains a cadence position and shows a chevron. At NONE and MILD the texture tiers
// cut in far shorter runs and some go bare (no cadence position lands inside them) —
// the same as how the field renders on the device, which carries no per-run guarantee
// either. Bounds echo the live sparse-ceiling / dense-floor split so the blend slider
// still visibly changes cadence in the preview.
private const val PREVIEW_CHEVRON_SPACING_MAX_M = 150.0
private const val PREVIEW_CHEVRON_SPACING_MIN_M = 70.0

// Representative native-style chevron cadence, drawn as a yellow underlay beneath our own
// marks so the preview shows our marks stacked on the map's own always-present chevron
// layer, the same z-order as on the device. Evenly spaced; it does not track any measured
// on-device interval.
private const val PREVIEW_NATIVE_CHEVRON_SPACING_M = 200.0

// On-screen chevron widths. Ours (grade fill + black outline) is sized to sit within the
// route line; the representative native marker underneath is drawn a little wider, as the
// map's own direction chevrons read, so the two layers stay distinct. The drawable's 25x17
// viewport fixes the height ratio.
private val CHEVRON_WIDTH = 7.dp
private val NATIVE_CHEVRON_WIDTH = 14.dp
private const val CHEVRON_HEIGHT_RATIO = 17f / 25f

@Composable
internal fun GradeMapPreview(
    config: GradeMapConfig,
    sparklineConfig: SparklineConfig,
    gradePalette: GradePalette,
    modifier: Modifier = Modifier,
) {
    val specs =
        remember(config, sparklineConfig, gradePalette) {
            val eff = resolveGradeMapTuning(config, sparklineConfig, gradePalette)
            buildGradeMapSpecs(
                routePolyline = ClimbPreviewFixture.routePolyline,
                routeElevationPolyline = ClimbPreviewFixture.elevationPolyline,
                palette = gradePalette,
                readable = false,
                tuning = eff,
                // The toggle gates our own marks, same as the live path; native's own
                // chevrons are a separate underlay drawn unconditionally below.
                includeChevrons = config.showChevrons,
                chevronBlend = config.chevronBlend,
                chevronSpacingMaxM = PREVIEW_CHEVRON_SPACING_MAX_M,
                chevronSpacingMinM = PREVIEW_CHEVRON_SPACING_MIN_M,
            )
        }
    val routePoints = remember { decodeGpsPolyline(ClimbPreviewFixture.routePolyline) }
    val segmentPoints = remember(specs) { specs.polylines.map { decodeGpsPolyline(it.encoded) } }
    // Representative native-style chevrons, evenly spaced along the route; drawn under our
    // own marks regardless of the toggle, matching the map's own always-present layer.
    val nativePlacements =
        remember(routePoints) {
            val cumDist = cumulativeDistancesM(routePoints)
            placeChevronsByCadence(
                gps = routePoints,
                cumDist = cumDist,
                gradeAtM = { 0.0 },
                changeAtM = { 0.0 },
                alpha = 0.0,
                gradeFullPct = 1.0,
                changeFullPctPerM = 1.0,
                spacingMaxM = PREVIEW_NATIVE_CHEVRON_SPACING_M,
                spacingMinM = PREVIEW_NATIVE_CHEVRON_SPACING_M,
                collisionRadiusM = 0.0,
                windowHalfM = 0.0,
            )
        }
    val bounds = ClimbPreviewFixture.bounds
    val aspect = remember { mercatorBoundsAspect(bounds).toFloat() }

    // Rasterise one chevron bitmap per colour we will draw: every grade-band colour the
    // fixture can produce, plus the native LemonYellow underlay.
    val context = LocalContext.current
    val density = LocalDensity.current
    val chevW = with(density) { CHEVRON_WIDTH.toPx() }.roundToInt().coerceAtLeast(1)
    val chevH = (chevW * CHEVRON_HEIGHT_RATIO).roundToInt().coerceAtLeast(1)
    val nativeChevW = with(density) { NATIVE_CHEVRON_WIDTH.toPx() }.roundToInt().coerceAtLeast(1)
    val nativeChevH = (nativeChevW * CHEVRON_HEIGHT_RATIO).roundToInt().coerceAtLeast(1)
    val chevronBitmaps: Map<Int, ImageBitmap> =
        remember(specs, chevW, chevH) {
            specs.chevrons
                .map { it.colorArgb }
                .distinct()
                .mapNotNull { argb ->
                    val drawable =
                        ContextCompat.getDrawable(context, gradeChevronDrawable(argb))
                            ?: return@mapNotNull null
                    argb to drawable.toBitmap(width = chevW, height = chevH).asImageBitmap()
                }
                .toMap()
        }
    // Native underlay bitmap, rasterised at its own wider size so it reads distinctly from ours.
    val nativeBmp: ImageBitmap? =
        remember(nativeChevW, nativeChevH) {
            ContextCompat.getDrawable(context, gradeChevronDrawable(LemonYellow.toArgb()))
                ?.toBitmap(width = nativeChevW, height = nativeChevH)
                ?.asImageBitmap()
        }

    Canvas(modifier.fillMaxWidth().aspectRatio(aspect)) {
        drawSyntheticMap()

        fun project(lat: Double, lng: Double): Offset {
            val (u, v) = projectToUnit(bounds, lat, lng)
            return Offset((u * size.width).toFloat(), (v * size.height).toFloat())
        }

        // Lay the route on its own road (casing + fill) so the grade colours read as
        // painted on tarmac, like the highlighted route on the device map.
        val routePx = routePoints.map { project(it.lat, it.lng) }
        drawConnected(routePx, MAP_ROAD_CASING, 9.dp.toPx())
        drawConnected(routePx, MAP_ROAD_FILL, 6.dp.toPx())

        val routeWidth = 5.dp.toPx()
        // On the device the native line's round cap overhangs the route ends inside its own
        // casing; at preview widths the same overhang reads as a naked yellow blob past the
        // coloured extent. Pull the underlay's ends in like the overlay chains, so its cap
        // lands on the true endpoint too.
        drawConnected(
            trimEndsPx(routePx, routeWidth / 2f, routeWidth / 2f),
            LemonYellow,
            routeWidth,
        )

        // Native's own chevrons, drawn before the grade fill so the fill sits over them, the
        // way the extension line draws above the map's own direction markers on the device.
        if (nativeBmp != null) {
            nativePlacements.forEach { p ->
                drawChevron(nativeBmp, project(p.lat, p.lng), p.bearingDeg)
            }
        }

        // Grade-coloured segments overlay the native line and its chevrons when polylines are
        // on. Pull each contiguous chain's outer ends in by half the stroke so the round cap
        // lands on the true endpoint, mirroring the device's metre-space cap trim.
        if (config.showPolylines) {
            specs.polylines.zip(segmentPoints).forEach { (spec, points) ->
                val px = points.map { project(it.lat, it.lng) }
                val trimmed =
                    trimEndsPx(
                        px,
                        startPx = if (spec.trimStart) routeWidth / 2f else 0f,
                        endPx = if (spec.trimEnd) routeWidth / 2f else 0f,
                    )
                drawConnected(trimmed, Color(spec.colorArgb), routeWidth)
            }
        }

        specs.chevrons.forEach { ch ->
            val bmp = chevronBitmaps[ch.colorArgb] ?: return@forEach
            drawChevron(bmp, project(ch.lat, ch.lng), ch.bearingDeg)
        }
    }
}

// Map palette. Feature hues are our own approximation of the Karoo map: forest/wood #a8bc9a,
// water #6aabb8, road fill #ffffff over a #707070 casing. The base is shifted to an alpine meadow
// green and topo
// contour lines are added to evoke the reference (a Stelvio-style topo map). The Karoo map
// stays light even in system dark mode (see docs/hud_sparkline.jpg) and the config screen
// is always light, so the preview map is light in both modes.
private val MAP_BG = Color(0xFFD7E1C4)
private val MAP_FOREST = Color(0xFFA8BC9A)
private val MAP_SCREE = Color(0xFFD8D3C9)
private val MAP_WATER = Color(0xFF6AABB8)
private val MAP_CONTOUR = Color(0x73B0926E)
private val MAP_TRAIL = Color(0xFF5E7D4E)
private val MAP_ROAD_CASING = Color(0xFF707070)
private val MAP_ROAD_FILL = Color(0xFFFFFFFF)

// Schematic alpine-topo backdrop drawn entirely in Compose: a meadow-green fill with a
// scree patch, corner forests, a stream from the col, stacked contour lines, and an
// alpine lake below the pass, so the route reads as an up-and-over pass on a topo map
// without being any real place. Deterministic; fractions of the (square) canvas.
private fun DrawScope.drawSyntheticMap() {
    val w = size.width
    val h = size.height

    drawRect(MAP_BG)

    // Scree/rock field on the upper-left climb flank, below the col.
    drawPath(
        Path().apply {
            moveTo(0f, 0.06f * h)
            cubicTo(0.14f * w, 0.10f * h, 0.22f * w, 0.28f * h, 0.14f * w, 0.44f * h)
            cubicTo(0.08f * w, 0.54f * h, 0.03f * w, 0.56f * h, 0f, 0.58f * h)
            lineTo(0f, 0.06f * h)
            close()
        },
        MAP_SCREE,
    )

    // Forest patches tucked into the corners, clear of the road.
    drawPath(
        Path().apply {
            moveTo(0.88f * w, 0f)
            lineTo(w, 0f)
            lineTo(w, 0.20f * h)
            cubicTo(0.96f * w, 0.16f * h, 0.92f * w, 0.08f * h, 0.88f * w, 0f)
            close()
        },
        MAP_FOREST,
    )
    drawPath(
        Path().apply {
            moveTo(0f, 0.74f * h)
            cubicTo(0.06f * w, 0.80f * h, 0.10f * w, 0.90f * h, 0.14f * w, h)
            lineTo(0f, h)
            close()
        },
        MAP_FOREST,
    )

    // A few contour lines bowing into the valley between the two flanks. Kept sparse
    // and within the square so they read as topo without crowding the route.
    val contourStroke = Stroke(width = 1.dp.toPx())
    val n = 8
    for (i in 0 until n) {
        val y = (i + 0.5f) / n * 0.92f + 0.04f
        val dip = 0.05f + 0.012f * ((i + 1) % 3)
        val bias = 0.55f + 0.03f * ((i % 4) - 1.5f)
        drawPath(
            Path().apply {
                moveTo(0f, y * h)
                cubicTo(
                    0.22f * w,
                    (y - 0.018f) * h,
                    (bias - 0.14f) * w,
                    (y + dip) * h,
                    bias * w,
                    (y + dip) * h,
                )
                cubicTo(
                    (bias + 0.14f) * w,
                    (y + dip) * h,
                    0.82f * w,
                    (y - 0.018f) * h,
                    w,
                    y * h,
                )
            },
            MAP_CONTOUR,
            style = contourStroke,
        )
    }

    // Stream from the col valley down to the lake snout.
    drawPath(
        Path().apply {
            moveTo(0.53f * w, 0.10f * h)
            cubicTo(0.60f * w, 0.30f * h, 0.52f * w, 0.52f * h, 0.60f * w, 0.68f * h)
            cubicTo(0.66f * w, 0.78f * h, 0.72f * w, 0.82f * h, 0.74f * w, 0.87f * h)
        },
        MAP_WATER,
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    drawBarberfishLake(w, h)

    // Dashed trails (the Karoo map draws footways as dashed lines).
    val trailStroke =
        Stroke(
            width = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f)),
        )
    for (trail in
        listOf(
            Path().apply {
                moveTo(0.04f * w, 0.30f * h)
                cubicTo(0.16f * w, 0.44f * h, 0.10f * w, 0.62f * h, 0.20f * w, 0.80f * h)
            },
            Path().apply {
                moveTo(w, 0.30f * h)
                cubicTo(0.94f * w, 0.42f * h, 0.96f * w, 0.58f * h, 0.90f * w, 0.72f * h)
            },
        )) {
        drawPath(trail, MAP_TRAIL, style = trailStroke)
    }
}

// Alpine lake below the pass, its shoreline a barberfish (blacknose butterflyfish)
// silhouette with a small islet as the eye. Local coordinates (x right, y up), nose
// at -x, unit length 1.0 nose-to-tail; scaled by the lake length and rotated so the
// snout points at the route's end. Reads as a lake first; not a real place.
private val FISH_OUTLINE =
    listOf(
        -0.50f to -0.02f, // snout tip
        -0.42f to 0.06f,
        -0.30f to 0.17f, // steep forehead
        -0.12f to 0.26f,
        0.05f to 0.28f, // dorsal peak
        0.20f to 0.22f,
        0.30f to 0.10f, // upper peduncle
        0.36f to 0.06f,
        0.47f to 0.09f, // small truncate tail
        0.50f to 0.00f,
        0.47f to -0.09f,
        0.36f to -0.06f,
        0.28f to -0.13f,
        0.22f to -0.22f, // anal fin corner
        0.05f to -0.26f,
        -0.15f to -0.22f,
        -0.30f to -0.13f,
        -0.44f to -0.06f,
    )

private const val LAKE_ROTATION_DEG = 188.0

private fun DrawScope.drawBarberfishLake(w: Float, h: Float) {
    val cx = 0.63f * w
    val cy = 0.89f * h
    val len = 0.23f * w
    val cosT = cos(Math.toRadians(LAKE_ROTATION_DEG)).toFloat()
    val sinT = sin(Math.toRadians(LAKE_ROTATION_DEG)).toFloat()
    // Rotate in local y-up coordinates, then flip to canvas y-down.
    fun local(fx: Float, fy: Float): Offset {
        val rx = fx * cosT - fy * sinT
        val ry = fx * sinT + fy * cosT
        return Offset(cx + rx * len, cy - ry * len)
    }
    drawPath(
        Path().apply {
            val first = local(FISH_OUTLINE[0].first, FISH_OUTLINE[0].second)
            moveTo(first.x, first.y)
            for ((fx, fy) in FISH_OUTLINE.drop(1)) {
                val p = local(fx, fy)
                lineTo(p.x, p.y)
            }
            close()
        },
        MAP_WATER,
    )
    // Islet eye: small ellipse, stretched 1.3x horizontally. The 188-degree rotation is
    // near enough to 180 that an axis-aligned oval passes for the rotated ellipse.
    val eye = local(-0.30f, 0.07f)
    val eyeR = 0.035f * len
    drawOval(
        MAP_BG,
        topLeft = Offset(eye.x - eyeR * 1.3f, eye.y - eyeR),
        size = Size(eyeR * 2.6f, eyeR * 2f),
    )
}

/** Draws [bmp] centred at [center], rotated clockwise by [bearingDeg] (drawable points north). */
private fun DrawScope.drawChevron(bmp: ImageBitmap, center: Offset, bearingDeg: Float) {
    rotate(degrees = bearingDeg, pivot = center) {
        drawImage(
            image = bmp,
            topLeft = Offset(center.x - bmp.width / 2f, center.y - bmp.height / 2f),
        )
    }
}

private fun DrawScope.drawConnected(points: List<Offset>, color: Color, widthPx: Float) {
    if (points.size < 2) return
    val path =
        Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
        }
    drawPath(
        path,
        color,
        style = Stroke(width = widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/** Removes [startPx] from the front and [endPx] from the back of a projected polyline. */
private fun trimEndsPx(points: List<Offset>, startPx: Float, endPx: Float): List<Offset> {
    if (points.size < 2) return points
    var pts = points
    if (startPx > 0f) pts = dropFromStart(pts, startPx)
    if (endPx > 0f && pts.size >= 2) pts = dropFromStart(pts.asReversed(), endPx).asReversed()
    return pts
}

/** Drops [dist] pixels of length from the start of [points], interpolating a new first point. */
private fun dropFromStart(points: List<Offset>, dist: Float): List<Offset> {
    if (points.size < 2 || dist <= 0f) return points
    var remaining = dist
    for (i in 0 until points.size - 1) {
        val a = points[i]
        val b = points[i + 1]
        val seg = hypot(b.x - a.x, b.y - a.y)
        if (seg == 0f) continue
        if (seg >= remaining) {
            val t = remaining / seg
            val moved = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
            return listOf(moved) + points.subList(i + 1, points.size)
        }
        remaining -= seg
    }
    return listOf(points.last())
}
