package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.GRADE_BASELINE_M
import com.jpweytjens.barberfish.datatype.shared.GRADE_MIN_SAMPLE_SPACING_M
import com.jpweytjens.barberfish.datatype.shared.GRADE_SPEED_THRESHOLD_MS
import com.jpweytjens.barberfish.datatype.shared.GradeSmoother
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.constant
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.numericDouble
import io.kotest.property.arbitrary.numericFloat
import io.kotest.property.checkAll
import kotlin.math.abs
import kotlin.math.ceil
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private data class Sample(val elevM: Float, val distM: Float, val speedMs: Float)

private data class Step(val distanceM: Float, val climbM: Float, val speedMs: Float)

// A Float distance resolves the sample spacing up to here; a ride never gets longer.
private const val MAX_RIDE_M = 1_000_000.0

private val threshold = GRADE_SPEED_THRESHOLD_MS.toFloat()

// Frozen distance, an advance below the sample spacing, a normal advance, a jump past the window.
private val distanceStep: Arb<Float> =
    Arb.choice(
        Arb.constant(0f),
        Arb.numericFloat(0.01f, GRADE_MIN_SAMPLE_SPACING_M.toFloat() - 0.01f),
        Arb.numericFloat(GRADE_MIN_SAMPLE_SPACING_M.toFloat(), 15f),
        Arb.numericFloat(GRADE_BASELINE_M.toFloat(), 5000f),
    )

// Stopped, crawling just under the threshold, exactly on it, and riding.
private val speed: Arb<Float> =
    Arb.choice(
        Arb.constant(0f),
        Arb.numericFloat(threshold - 0.2f, threshold - 0.001f),
        Arb.constant(threshold),
        Arb.numericFloat(threshold, 25f),
    )

private val step: Arb<Step> = Arb.bind(distanceStep, Arb.numericFloat(-5f, 5f), speed, ::Step)

// A plausible ride: every value finite, distance never decreasing.
private val ride: Arb<List<Sample>> =
    Arb.bind(Arb.numericDouble(0.0, MAX_RIDE_M), Arb.list(step, 1..2000)) { start, steps ->
        var distance = start
        var elevation = 500.0
        steps.map {
            distance = (distance + it.distanceM).coerceAtMost(MAX_RIDE_M)
            elevation += it.climbM
            Sample(elevation.toFloat(), distance.toFloat(), it.speedMs)
        }
    }

private data class ConstantGradeRide(val gradePct: Double, val samples: List<Sample>)

private val constantGradeRide: Arb<ConstantGradeRide> =
    Arb.bind(
        Arb.numericDouble(-25.0, 25.0),
        Arb.numericDouble(0.0, 200_000.0),
        Arb.numericDouble(GRADE_MIN_SAMPLE_SPACING_M, 10.0),
        Arb.numericFloat(1f, 20f),
        Arb.numericDouble(0.0, 3000.0),
    ) { gradePct, start, stepM, speedMs, base ->
        val count = ceil(3 * GRADE_BASELINE_M / stepM).toInt() + 1
        ConstantGradeRide(
            gradePct,
            (0..count).map { i ->
                val travelled = i * stepM
                Sample(
                    elevM = (base + gradePct / 100.0 * travelled).toFloat(),
                    distM = (start + travelled).toFloat(),
                    speedMs = speedMs,
                )
            },
        )
    }

private const val GRADE_TOLERANCE_PCT = 0.05

class GradeSmootherPropertyTest {

    @Test
    fun `no plausible ride throws`() =
        runBlocking<Unit> {
            checkAll(ride) { samples ->
                val smoother = GradeSmoother()
                samples.forEach { smoother.update(it.elevM, it.distM, it.speedMs) }
            }
        }

    @Test
    fun `a sample below the speed threshold returns null`() =
        runBlocking<Unit> {
            checkAll(ride) { samples ->
                val smoother = GradeSmoother()
                samples.forEach {
                    val grade = smoother.update(it.elevM, it.distM, it.speedMs)
                    if (it.speedMs < threshold) assertNull(grade)
                }
            }
        }

    @Test
    fun `constant grade settles on that grade`() =
        runBlocking<Unit> {
            checkAll(constantGradeRide) { (gradePct, samples) ->
                val smoother = GradeSmoother()
                val start = samples.first().distM
                var last: Float? = null
                samples.forEach {
                    last = smoother.update(it.elevM, it.distM, it.speedMs)
                    val grade = last
                    if (grade != null && it.distM - start >= 2 * GRADE_BASELINE_M) {
                        assertTrue(
                            "grade $grade at ${it.distM - start} m, expected $gradePct",
                            abs(grade - gradePct) <= GRADE_TOLERANCE_PCT,
                        )
                    }
                }
                assertNotNull(last)
            }
        }
}
