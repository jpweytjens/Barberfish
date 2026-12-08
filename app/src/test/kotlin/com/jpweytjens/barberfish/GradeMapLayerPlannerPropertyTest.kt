package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.GradeMapPolylineSpec
import com.jpweytjens.barberfish.datatype.shared.gradeMapPieceCasingId
import com.jpweytjens.barberfish.datatype.shared.gradeMapSegmentId
import com.jpweytjens.barberfish.extension.CASING_COLOR
import com.jpweytjens.barberfish.extension.GradeMapLayerPlanner
import com.jpweytjens.barberfish.extension.LayerBatch
import io.hammerhead.karooext.models.HidePolyline
import io.hammerhead.karooext.models.ShowPolyline
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.constant
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.orNull
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// --- Generators -----------------------------------------------------------------

// Few ids and few values per property, so consecutive plans often share a piece unchanged, share
// an id with a different shape, colour or depth, or drop one.
private const val ID_COUNT = 6

// A piece without its id: its shape, colour, casing and depth.
private val pieceBody: Arb<GradeMapPolylineSpec> =
    Arb.bind(Arb.element("a", "b", "c"), Arb.element(1, 2), Arb.element("x", "y"), Arb.int(1..3)) {
        encoded,
        color,
        casing,
        depth ->
        GradeMapPolylineSpec(
            id = "",
            encoded = encoded,
            colorArgb = color,
            casingEncoded = casing,
            depth = depth,
        )
    }

// Each positional id is either absent or carries one piece, so ids are unique within a list.
private val pieces: Arb<List<GradeMapPolylineSpec>> =
    Arb.list(pieceBody.orNull(), ID_COUNT..ID_COUNT).map { slots ->
        slots.mapIndexedNotNull { index, body -> body?.copy(id = gradeMapSegmentId(index)) }
    }

private sealed interface LayerStep

private data class PlanLayers(
    val pieces: List<GradeMapPolylineSpec>,
    val fillWidth: Int,
    val casingWidth: Int,
) : LayerStep

private data object ClearLayers : LayerStep

// A casing width of 0 draws no casing.
private val plan: Arb<PlanLayers> =
    Arb.bind(pieces, Arb.element(8, 12), Arb.element(0, 14, 18)) { pieces, fill, casing ->
        PlanLayers(pieces, fill, casing)
    }

// The same ids, depths and widths as the plan before, each piece redrawn or dropped: the change a
// zoom re-cut or a passed stretch makes, which the planner updates in place.
private data class Recut(val bodies: List<GradeMapPolylineSpec?>)

private val recut: Arb<Recut> =
    Arb.list(pieceBody.orNull(0.2), ID_COUNT..ID_COUNT).map { Recut(it) }

private fun PlanLayers.recut(recut: Recut): PlanLayers =
    copy(
        pieces =
            pieces.mapIndexedNotNull { index, piece ->
                recut.bodies[index]?.copy(id = piece.id, depth = piece.depth)
            }
    )

// A plan, a recut of the plan before it, or a clear.
private val change: Arb<Any> = Arb.choice(plan, recut, recut, Arb.constant(ClearLayers))

// Every recut resolved against the last plan, so half the plans keep ids, depths and widths.
private val steps: Arb<List<LayerStep>> =
    Arb.list(change, 0..8).map { changes ->
        var last = PlanLayers(emptyList(), fillWidth = 8, casingWidth = 14)
        changes.map { change ->
            when (change) {
                is PlanLayers -> change.also { last = it }
                is Recut -> last.recut(change).also { last = it }
                else -> ClearLayers
            }
        }
    }

// --- The map, as the planner's contract describes it -----------------------------

/** One drawn layer: what a show last gave its id. */
private data class Layer(val encoded: String, val color: Int, val width: Int)

/**
 * A show sets its id's layer, a hide removes it; batches arrive in order. [layers] runs from the
 * bottom of the stack to the top: an id the map does not hold goes on top, a show for an id it
 * holds leaves the layer where it is.
 */
private class DrawnMap {
    val layers = linkedMapOf<String, Layer>()

    fun apply(batches: List<LayerBatch>) {
        batches
            .flatMap { it.effects }
            .forEach { effect ->
                when (effect) {
                    is ShowPolyline ->
                        layers[effect.id] =
                            Layer(effect.encodedPolyline, effect.color, effect.width)
                    is HidePolyline -> layers.remove(effect.id)
                    else -> error("not a polyline effect: $effect")
                }
            }
    }
}

private fun GradeMapLayerPlanner.run(step: LayerStep): List<LayerBatch> =
    when (step) {
        is PlanLayers -> plan(step.pieces, step.fillWidth, step.casingWidth)
        ClearLayers -> clearAll()
    }

/** What the map should show after [step]: every piece's fill, and its casing when one is drawn. */
private fun layersAfter(step: LayerStep): Map<String, Layer> =
    when (step) {
        ClearLayers -> emptyMap()
        is PlanLayers -> {
            val fills =
                step.pieces.associate { it.id to Layer(it.encoded, it.colorArgb, step.fillWidth) }
            val casings =
                if (step.casingWidth == 0) emptyMap()
                else
                    step.pieces.associate {
                        gradeMapPieceCasingId(it.id) to
                            Layer(it.casingEncoded, CASING_COLOR, step.casingWidth)
                    }
            fills + casings
        }
    }

private fun hiddenIds(batch: LayerBatch) =
    batch.effects.filterIsInstance<HidePolyline>().map { it.id }.toSet()

private fun shownIds(batch: LayerBatch) =
    batch.effects.filterIsInstance<ShowPolyline>().map { it.id }.toSet()

class GradeMapLayerPlannerPropertyTest {

    @Test
    fun `after every step the map shows exactly that step's layers`() =
        runBlocking<Unit> {
            checkAll(steps) { steps ->
                val planner = GradeMapLayerPlanner()
                val map = DrawnMap()
                steps.forEach { step ->
                    map.apply(planner.run(step))
                    assertEquals(layersAfter(step), map.layers)
                }
            }
        }

    @Test
    fun `every casing lies beneath every fill, and fills are stacked by depth`() =
        runBlocking<Unit> {
            checkAll(steps) { steps ->
                val planner = GradeMapLayerPlanner()
                val map = DrawnMap()
                steps.filterIsInstance<PlanLayers>().forEach { step ->
                    map.apply(planner.run(step))
                    val depthOf = step.pieces.associate { it.id to it.depth }
                    // A casing counts as depth 0, beneath the lowest fill.
                    val stack = map.layers.keys.map { depthOf[it] ?: 0 }
                    assertEquals(stack.sorted(), stack)
                }
            }
        }

    @Test
    fun `planning the same pieces again sends nothing`() =
        runBlocking<Unit> {
            checkAll(steps, plan) { before, plan ->
                val planner = GradeMapLayerPlanner()
                before.forEach { planner.run(it) }
                planner.run(plan)
                assertEquals(emptyList<LayerBatch>(), planner.run(plan))
            }
        }

    // The map does not process a batch in the order it was sent.
    @Test
    fun `no batch hides and shows the same layer`() =
        runBlocking<Unit> {
            checkAll(steps) { steps ->
                val planner = GradeMapLayerPlanner()
                steps
                    .flatMap { planner.run(it) }
                    .forEach { batch ->
                        assertEquals(emptySet<String>(), hiddenIds(batch) intersect shownIds(batch))
                    }
            }
        }

    @Test
    fun `a recut hides only the pieces it drops and does not settle`() =
        runBlocking<Unit> {
            checkAll(steps, plan, recut) { before, plan, recut ->
                val planner = GradeMapLayerPlanner()
                before.forEach { planner.run(it) }
                planner.run(plan)
                val next = plan.recut(recut)
                val dropped = plan.pieces.map { it.id } - next.pieces.map { it.id }.toSet()
                val batches = planner.run(next)
                assertEquals(
                    dropped.flatMap { listOf(it, gradeMapPieceCasingId(it)) }.toSet(),
                    batches.flatMap { hiddenIds(it) }.toSet(),
                )
                assertTrue(batches.none { it.settleAfter })
            }
        }
}
