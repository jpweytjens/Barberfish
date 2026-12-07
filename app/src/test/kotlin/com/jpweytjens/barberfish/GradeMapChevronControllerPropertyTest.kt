package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.ClimbChevronSpec
import com.jpweytjens.barberfish.datatype.shared.gradeMapChevronId
import com.jpweytjens.barberfish.extension.GradeMapChevronController
import io.hammerhead.karooext.internal.Emitter
import io.hammerhead.karooext.models.HideSymbols
import io.hammerhead.karooext.models.MapEffect
import io.hammerhead.karooext.models.ShowSymbols
import io.hammerhead.karooext.models.Symbol
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.constant
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.orNull
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

// --- Generators -----------------------------------------------------------------

// Few ids and few values per property, so consecutive emits often share a chevron unchanged, share
// an id at another place, or drop one.
private const val ID_COUNT = 6

// A chevron without its id.
private val chevronBody: Arb<ClimbChevronSpec> =
    Arb.bind(
        Arb.element(1.0, 2.0),
        Arb.element(0f, 90f),
        Arb.element(1, 2),
        Arb.element(0.0, 100.0, 200.0, 300.0),
    ) { lat, bearing, color, distanceM ->
        ClimbChevronSpec(
            id = "",
            lat = lat,
            lng = 4.0,
            bearingDeg = bearing,
            colorArgb = color,
            distanceM = distanceM,
        )
    }

// Each positional id is either absent or carries one chevron, so ids are unique within a list.
private val chevrons: Arb<List<ClimbChevronSpec>> =
    Arb.list(chevronBody.orNull(), ID_COUNT..ID_COUNT).map { slots ->
        slots.mapIndexedNotNull { index, body -> body?.copy(id = gradeMapChevronId(index)) }
    }

private sealed interface ChevronStep

private data class Emit(val specs: List<ClimbChevronSpec>, val iconRes: Int) : ChevronStep

private data class HidePassed(val progressM: Double) : ChevronStep

private data object ClearChevrons : ChevronStep

private val emit: Arb<Emit> =
    Arb.bind(
        chevrons,
        Arb.element(R.drawable.ic_climber_chevron_f0d800, R.drawable.ic_climber_chevron_feff00),
    ) { specs, icon ->
        Emit(specs, icon)
    }

private val chevronStep: Arb<ChevronStep> =
    Arb.choice(
        emit,
        emit,
        emit,
        Arb.element(50.0, 150.0, 250.0).map { HidePassed(it) },
        Arb.constant(ClearChevrons),
    )

private val chevronSteps: Arb<List<ChevronStep>> = Arb.list(chevronStep, 0..8)

// --- The map --------------------------------------------------------------------

/** One drawn chevron: what a show last gave its id. */
private data class Drawn(val lat: Double, val lng: Double, val iconRes: Int, val bearing: Float)

private class Recorder : Emitter<MapEffect> {
    val effects = mutableListOf<MapEffect>()

    override fun onNext(t: MapEffect) {
        effects += t
    }

    override fun onError(t: Throwable) {}

    override fun onComplete() {}

    override fun setCancellable(cancellable: () -> Unit) {}

    override fun cancel() {}
}

/** The effects one [step] sends. */
private fun GradeMapChevronController.run(step: ChevronStep): List<MapEffect> {
    val recorder = Recorder()
    when (step) {
        is Emit -> emit(recorder, step.specs, step.iconRes)
        is HidePassed -> hidePassed(recorder, step.progressM)
        ClearChevrons -> clearAll(recorder)
    }
    return recorder.effects
}

private fun hiddenIds(effects: List<MapEffect>) =
    effects.filterIsInstance<HideSymbols>().flatMap { it.symbolIds }.toSet()

private fun shown(effects: List<MapEffect>): List<Symbol.Icon> =
    effects.filterIsInstance<ShowSymbols>().flatMap { it.symbols }.filterIsInstance<Symbol.Icon>()

/** A show sets its id's chevron, a hide removes it. */
private fun MutableMap<String, Drawn>.apply(effects: List<MapEffect>) {
    hiddenIds(effects).forEach { remove(it) }
    shown(effects).forEach { this[it.id] = Drawn(it.lat, it.lng, it.iconRes, it.orientation) }
}

class GradeMapChevronControllerPropertyTest {

    @Test
    fun `after every step the map shows exactly that step's chevrons`() =
        runBlocking<Unit> {
            checkAll(chevronSteps) { steps ->
                val controller = GradeMapChevronController()
                val map = mutableMapOf<String, Drawn>()
                // Route distances of the last emit, which decide what a passed-hide removes.
                var distances = emptyMap<String, Double>()
                steps.forEach { step ->
                    val expected =
                        when (step) {
                            is Emit -> {
                                distances = step.specs.associate { it.id to it.distanceM }
                                step.specs.associate {
                                    it.id to Drawn(it.lat, it.lng, step.iconRes, it.bearingDeg)
                                }
                            }
                            is HidePassed ->
                                map.filterKeys { distances.getValue(it) >= step.progressM }.toMap()
                            ClearChevrons -> emptyMap()
                        }
                    map.apply(controller.run(step))
                    assertEquals(expected, map)
                }
            }
        }

    @Test
    fun `emitting the same chevrons again sends nothing new`() =
        runBlocking<Unit> {
            checkAll(chevronSteps, emit) { before, emit ->
                val controller = GradeMapChevronController()
                before.forEach { controller.run(it) }
                controller.run(emit)
                assertEquals(emptyList<Symbol.Icon>(), shown(controller.run(emit)))
            }
        }

    // A hide beside a show of the same id races it on the map and can blank the chevron.
    @Test
    fun `no step hides and shows the same chevron`() =
        runBlocking<Unit> {
            checkAll(chevronSteps) { steps ->
                val controller = GradeMapChevronController()
                steps.forEach { step ->
                    val effects = controller.run(step)
                    val shownIds = shown(effects).map { it.id }.toSet()
                    assertEquals(emptySet<String>(), hiddenIds(effects) intersect shownIds)
                }
            }
        }

    @Test
    fun `a hide is never sent for a chevron the step keeps`() =
        runBlocking<Unit> {
            checkAll(chevronSteps, emit) { before, emit ->
                val controller = GradeMapChevronController()
                before.forEach { controller.run(it) }
                val kept = emit.specs.map { it.id }.toSet()
                assertEquals(emptySet<String>(), hiddenIds(controller.run(emit)) intersect kept)
            }
        }
}
