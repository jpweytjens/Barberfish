package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.ZonePalette
import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.extension.ZoneConfig
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoneConfigSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `beta SURGEONFISH palettes decode as Barberfish`() {
        val beta =
            """{"hrPalette":"SURGEONFISH","powerPalette":"WAHOO","gradePalette":"SURGEONFISH"}"""
        assertEquals(
            ZoneConfig(
                hrPalette = ZonePalette.BARBERFISH,
                powerPalette = ZonePalette.WAHOO_LEGACY,
                gradePalette = GradePalette.BARBERFISH,
            ),
            json.decodeFromString<ZoneConfig>(beta),
        )
    }

    // Riders who chose Wahoo before the Wahoo app's colors were added keep the colors they had.
    @Test
    fun `a stored WAHOO palette stays Wahoo Legacy`() {
        val stored = json.encodeToString(ZoneConfig(hrPalette = ZonePalette.WAHOO_LEGACY))
        assertEquals(true, stored.contains(""""hrPalette":"WAHOO""""))
        assertEquals(
            ZonePalette.WAHOO_LEGACY,
            json.decodeFromString<ZoneConfig>("""{"hrPalette":"WAHOO"}""").hrPalette,
        )
        assertEquals(
            ZonePalette.WAHOO_GEN3,
            json.decodeFromString<ZoneConfig>("""{"hrPalette":"WAHOO_GEN3"}""").hrPalette,
        )
    }
}
