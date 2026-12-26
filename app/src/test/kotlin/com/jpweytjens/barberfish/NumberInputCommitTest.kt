package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.UnitConversion
import com.jpweytjens.barberfish.screens.formatSpeedInput
import com.jpweytjens.barberfish.screens.textToCommit
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.UserProfile.PreferredUnit.UnitType
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.of
import io.kotest.property.checkAll
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberInputCommitTest {

    private fun profile(units: UnitType) =
        UserProfile(
            weight = 70f,
            preferredUnit =
                UserProfile.PreferredUnit(
                    distance = units,
                    elevation = units,
                    temperature = UnitType.METRIC,
                    weight = UnitType.METRIC,
                ),
            maxHr = 190,
            restingHr = 60,
            heartRateZones = emptyList(),
            ftp = 250,
            powerZones = emptyList(),
        )

    private val metric = profile(UnitType.METRIC)
    private val imperial = profile(UnitType.IMPERIAL)

    @Test
    fun `text the rider did not touch is not committed`() {
        assertNull(textToCommit(shown = "15.53", text = "15.53"))
        assertNull(textToCommit(shown = "", text = ""))
    }

    @Test
    fun `edited text is committed`() {
        assertEquals("16", textToCommit(shown = "15.53", text = "16"))
        assertEquals("", textToCommit(shown = "15.53", text = ""))
    }

    // 25 km/h shows as 15.5 mph, and 15.5 mph reads back as 24.94 km/h. Leaving the field without
    // typing must therefore store nothing.
    @Test
    fun `a speed threshold survives focus without an edit on an imperial profile`() {
        val shown = formatSpeedInput(25.0, imperial)
        assertEquals("15.5", shown)
        assertEquals(24.94, UnitConversion.SPEED.fromDisplay(shown.toDouble(), imperial), 0.0)
        assertNull(textToCommit(shown = shown, text = shown))
    }

    @Test
    fun `a speed input shows one decimal, like the speed field`() {
        assertEquals("25.0", formatSpeedInput(25.0, metric))
        assertEquals("25.6", formatSpeedInput(25.57, metric))
        assertEquals("15.5", formatSpeedInput(25.0, imperial))
    }

    // What the rider types is what the field shows the next time it opens.
    @Test
    fun `a typed speed reads back as typed`() =
        runBlocking<Unit> {
            checkAll(Arb.int(0..3000), Arb.of(metric, imperial)) { tenths, profile ->
                val typed = "%.1f".format(Locale.ROOT, tenths / 10.0)
                val stored = UnitConversion.SPEED.fromDisplay(typed.toDouble(), profile)
                assertEquals(typed, formatSpeedInput(stored, profile))
            }
        }
}
