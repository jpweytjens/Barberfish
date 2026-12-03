package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.ConvertType
import com.jpweytjens.barberfish.screens.textToCommit
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.UserProfile.PreferredUnit.UnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberInputCommitTest {

    private val imperial =
        UserProfile(
            weight = 70f,
            preferredUnit =
                UserProfile.PreferredUnit(
                    distance = UnitType.IMPERIAL,
                    elevation = UnitType.IMPERIAL,
                    temperature = UnitType.METRIC,
                    weight = UnitType.METRIC,
                ),
            maxHr = 190,
            restingHr = 60,
            heartRateZones = emptyList(),
            ftp = 250,
            powerZones = emptyList(),
        )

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

    // 25.00 km/h shows as 15.53 mph, and 15.53 mph reads back as 24.99 km/h. Leaving the field
    // without typing must therefore store nothing.
    @Test
    fun `a speed threshold survives focus without an edit on an imperial profile`() {
        val storedKph = 25.0
        val shown = ConvertType.SPEED.toDisplay(storedKph, imperial).toString()
        assertEquals("15.53", shown)
        assertEquals(24.99, ConvertType.SPEED.fromDisplay(shown.toDouble(), imperial), 0.0)
        assertNull(textToCommit(shown = shown, text = shown))
    }
}
