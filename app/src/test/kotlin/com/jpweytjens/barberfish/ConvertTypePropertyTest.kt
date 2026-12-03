package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.ConvertType
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.UserProfile.PreferredUnit.UnitType
import io.kotest.property.Arb
import io.kotest.property.arbitrary.double
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.numericDouble
import io.kotest.property.arbitrary.of
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private fun profile(distance: UnitType, elevation: UnitType = distance) =
    UserProfile(
        weight = 70f,
        preferredUnit =
            UserProfile.PreferredUnit(
                distance = distance,
                elevation = elevation,
                temperature = UnitType.METRIC,
                weight = UnitType.METRIC,
            ),
        maxHr = 190,
        restingHr = 60,
        heartRateZones = emptyList(),
        ftp = 250,
        powerZones = emptyList(),
    )

// Values as a config screen shows them: two decimals, 0.00 to 1000.00.
private val twoDecimal: Arb<Double> = Arb.long(0L..100_000L).map { it / 100.0 }

private val unitSystem: Arb<UnitType> = Arb.enum<UnitType>()

// The two types toDisplay and fromDisplay convert; the rest pass through.
private val displayConverted: Arb<ConvertType> = Arb.of(ConvertType.SPEED, ConvertType.DISTANCE)

private val passedThrough: Arb<ConvertType> =
    Arb.of(ConvertType.NONE, ConvertType.TIME, ConvertType.ELEVATION)

class ConvertTypePropertyTest {

    @Test
    fun `display to metric and back returns the display value`() =
        runBlocking<Unit> {
            val imperial = profile(UnitType.IMPERIAL)
            checkAll(displayConverted, twoDecimal) { type, display ->
                val metric = type.fromDisplay(display, imperial)
                assertEquals(display, type.toDisplay(metric, imperial), 0.0)
            }
        }

    @Test
    fun `metric display conversion is the identity`() =
        runBlocking<Unit> {
            val metric = profile(UnitType.METRIC)
            checkAll(Arb.enum<ConvertType>(), twoDecimal) { type, value ->
                assertEquals(value, type.toDisplay(value, metric), 0.0)
                assertEquals(value, type.fromDisplay(value, metric), 0.0)
            }
        }

    @Test
    fun `unitless types are never converted`() =
        runBlocking<Unit> {
            checkAll(passedThrough, unitSystem, unitSystem, twoDecimal) {
                type,
                distance,
                elevation,
                value ->
                val p = profile(distance, elevation)
                assertEquals(value, type.toDisplay(value, p), 0.0)
                assertEquals(value, type.fromDisplay(value, p), 0.0)
            }
        }

    @Test
    fun `apply preserves order`() =
        runBlocking<Unit> {
            checkAll(
                Arb.enum<ConvertType>(),
                unitSystem,
                unitSystem,
                Arb.numericDouble(),
                Arb.numericDouble(),
            ) { type, distance, elevation, a, b ->
                val p = profile(distance, elevation)
                val low = minOf(a, b)
                val high = maxOf(a, b)
                assertTrue(type.apply(low, p) <= type.apply(high, p))
            }
        }

    // Drawn on the imperial branch only: it is the one that does arithmetic, and a NaN that
    // also had to meet an imperial profile and a converted type was too rare to be found.
    @Test
    fun `display conversion never throws`() =
        runBlocking<Unit> {
            val imperial = profile(UnitType.IMPERIAL)
            checkAll(displayConverted, Arb.double()) { type, value ->
                type.toDisplay(value, imperial)
                type.fromDisplay(value, imperial)
            }
        }

    @Test
    fun `a value that is not a number passes through unchanged`() =
        runBlocking<Unit> {
            val imperial = profile(UnitType.IMPERIAL)
            val notFinite = Arb.of(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)
            checkAll(displayConverted, notFinite) { type, value ->
                assertEquals(value, type.toDisplay(value, imperial), 0.0)
                assertEquals(value, type.fromDisplay(value, imperial), 0.0)
            }
        }
}
