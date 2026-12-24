package com.jpweytjens.barberfish.map

import com.jpweytjens.barberfish.datatype.shared.groundResolution
import com.jpweytjens.barberfish.datatype.shared.snapGradeEdges
import com.jpweytjens.barberfish.extension.ElevationSimplification
import com.jpweytjens.barberfish.extension.GradeMapConfig
import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.extension.SparklineConfig
import kotlin.math.floor
import kotlin.math.pow

/** Emphasis/simplification/edges actually used to render the climb overlay. */
data class EffectiveGradeMapTuning(
    val skipBands: Int,
    val simplification: ElevationSimplification,
    val climbEdge: Double?,
    val descentEdge: Double?,
)

/**
 * When [map].syncWithSparkline is true the overlay follows the field sparkline's emphasis,
 * simplification and grade edges; otherwise it uses its own stored values. The edges resolve
 * against [palette] because a stored config may still carry the legacy band-skip count.
 *
 * The descent edge is the exception: a map config that has never stored one (its descent handle was
 * never dragged) keeps following the field sparkline's descent edge rather than dropping to the
 * migrated edge of 0 and colouring every descent. A stored [GradeMapConfig.descentEdge] wins once
 * the descent handle writes one. Either way the pair is snapped against [palette] together with the
 * map's own climb edge.
 */
fun resolveGradeMapTuning(
    map: GradeMapConfig,
    sparkline: SparklineConfig,
    palette: GradePalette,
): EffectiveGradeMapTuning =
    if (map.syncWithSparkline) {
        val (climbEdge, descentEdge) = sparkline.gradeEdges(palette)
        EffectiveGradeMapTuning(
            sparkline.skipBands,
            sparkline.simplification,
            climbEdge,
            descentEdge,
        )
    } else {
        val (climbEdge, _) = map.gradeEdges(palette)
        val (_, sparklineDescentEdge) = sparkline.gradeEdges(palette)
        // Snap the combined pair: the map's own stored descent edge has not been through
        // gradeEdges, and the sparkline's was bounded by the sparkline's climb handle, not
        // this one.
        val (climb, descent) =
            snapGradeEdges(palette, climbEdge, map.descentEdge ?: sparklineDescentEdge)
        EffectiveGradeMapTuning(
            map.skipBands,
            map.simplification,
            climb,
            descent,
        )
    }

// Metres per screen pixel measured at REFERENCE_ZOOM, three independent scale-bar anchors
// agreeing within 0.008 zoom; the doubling law below verified across zoom 12.13-15.13 with
// max deviation 0.55%.
internal const val REFERENCE_ZOOM = 14.98
internal const val REFERENCE_M_PER_PX = 1.54

/** Metres per screen pixel at [zoom], anchored on the measured reference. */
internal fun metresPerPixel(zoom: Double): Double =
    REFERENCE_M_PER_PX * 2.0.pow(REFERENCE_ZOOM - zoom)

/**
 * Ground metres a round line cap overhangs the line's last point: half of [widthDp] in pixels, at
 * the map resolution for [lat] and [zoom]. The band is only re-emitted when the zoom crosses an
 * integer band, so the trim is priced once and held while the rendered zoom moves across the band.
 * It is priced at the band's fine end, where a pixel covers the fewest metres, so the held trim is
 * never too long: the error is always a cap overhanging the endpoint by up to half the width at the
 * band's coarse end, never a gap exposing the line beneath. [lat] is the route's, not the rider's:
 * the trim describes the drawn line, and the rider's location is the equator until the first GPS
 * fix.
 */
internal fun lineCapTrimM(widthDp: Int, density: Float, lat: Double, zoom: Double): Double =
    (widthDp * density / 2.0) * groundResolution(lat, floor(zoom) + 1.0)

/**
 * Visvalingam area threshold for the map at the current zoom. Area is metres of distance times
 * metres of elevation, and only the distance axis scales with zoom, so the threshold scales
 * linearly with [metresPerPixel] rather than quadratically.
 */
internal fun effectiveMinAreaM2(base: ElevationSimplification, metresPerPixel: Double): Float =
    (base.minAreaM2 * maxOf(1.0, metresPerPixel / REFERENCE_M_PER_PX)).toFloat()
