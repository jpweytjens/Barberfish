package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.UnitConversion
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
import kotlin.math.roundToLong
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

// Two decimals, 0.00 to 1000.00: the grid a stored value and a displayed distance are on.
private val twoDecimal: Arb<Double> = Arb.long(0L..100_000L).map { it / 100.0 }

// One decimal, 0.0 to 300.0: the grid a displayed speed is on.
private val oneDecimal: Arb<Double> = Arb.long(0L..3000L).map { it / 10.0 }

private fun onDisplayGrid(type: UnitConversion): Arb<Double> =
    if (type == UnitConversion.SPEED) oneDecimal else twoDecimal

private val unitSystem: Arb<UnitType> = Arb.enum<UnitType>()

// The two types toDisplay and fromDisplay convert; the rest pass through.
private val displayConverted: Arb<UnitConversion> =
    Arb.of(UnitConversion.SPEED, UnitConversion.DISTANCE)

private val passedThrough: Arb<UnitConversion> =
    Arb.of(UnitConversion.NONE, UnitConversion.TIME, UnitConversion.ELEVATION)

class UnitConversionPropertyTest {

    @Test
    fun `display to metric and back returns the display value`() =
        runBlocking<Unit> {
            checkAll(displayConverted, unitSystem) { type, units ->
                val p = profile(units)
                checkAll(onDisplayGrid(type)) { display ->
                    val metric = type.fromDisplay(display, p)
                    assertEquals(display, type.toDisplay(metric, p), 0.0)
                }
            }
        }

    @Test
    fun `metric display conversion is the identity on the display grid`() =
        runBlocking<Unit> {
            val metric = profile(UnitType.METRIC)
            UnitConversion.entries.forEach { type ->
                checkAll(onDisplayGrid(type)) { value ->
                    assertEquals(value, type.toDisplay(value, metric), 0.0)
                    assertEquals(value, type.fromDisplay(value, metric), 0.0)
                }
            }
        }

    @Test
    fun `a speed in display units has one decimal`() =
        runBlocking<Unit> {
            checkAll(unitSystem, Arb.numericDouble(0.0, 500.0)) { units, storedKph ->
                val shown = UnitConversion.SPEED.toDisplay(storedKph, profile(units))
                assertEquals(shown, (shown * 10.0).roundToLong() / 10.0, 0.0)
            }
        }

    @Test
    fun `a typed speed counts to one decimal`() =
        runBlocking<Unit> {
            checkAll(unitSystem, twoDecimal) { units, typed ->
                val p = profile(units)
                val toOneDecimal = (typed * 10.0).roundToLong() / 10.0
                assertEquals(
                    UnitConversion.SPEED.fromDisplay(toOneDecimal, p),
                    UnitConversion.SPEED.fromDisplay(typed, p),
                    0.0,
                )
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
                Arb.enum<UnitConversion>(),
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
