package com.jpweytjens.barberfish

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.GradePalette
import com.jpweytjens.barberfish.color.MAX_ZONES
import com.jpweytjens.barberfish.color.ZonePalette
import com.jpweytjens.barberfish.color.apcaContrast
import com.jpweytjens.barberfish.color.bestTextOnBackground
import com.jpweytjens.barberfish.color.gradeColor
import com.jpweytjens.barberfish.color.zoneColor
import com.jpweytjens.barberfish.color.zoneSelection
import com.jpweytjens.barberfish.datatype.shared.DEFAULT_HR_ZONES
import com.jpweytjens.barberfish.datatype.shared.DEFAULT_POWER_ZONES
import com.jpweytjens.barberfish.datatype.shared.hrZone
import com.jpweytjens.barberfish.datatype.shared.powerZone
import io.hammerhead.karooext.models.UserProfile
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneColorsTest {

    // --- APCA contrast utility ---

    // Reference values from apcacontrast.com, background #1B2D2D (Karoo dark ride screen)
    private val karooDark = Color(0xFF1B2D2D)

    private fun assertApca(text: String, textColor: Color, expected: Double) {
        val lc = apcaContrast(textColor, karooDark)
        assertEquals("$text Lc", expected, lc, 1.0)
    }

    @Test
    fun `APCA ref 40D078 on 1B2D2D is -60 3`() = assertApca("#40D078", Color(0xFF40D078), -60.3)

    @Test
    fun `APCA ref F0D800 on 1B2D2D is -78 5`() = assertApca("#F0D800", Color(0xFFF0D800), -78.5)

    @Test
    fun `APCA ref 59B962 on 1B2D2D is -50 1`() = assertApca("#59B962", Color(0xFF59B962), -50.1)

    @Test
    fun `APCA ref F06020 on 1B2D2D is -38 7`() = assertApca("#F06020", Color(0xFFF06020), -38.7)

    @Test fun `APCA ref 253070 on 1B2D2D is 0`() = assertApca("#253070", Color(0xFF253070), 0.0)

    // --- Readability audit: APCA-adjusted palettes vs black (#000000) datafield background ---
    // Adjusted palettes must achieve |Lc| ≥ 45 (minimum for large bold text).
    // HSLuv palette uses |Lc| ≥ 43 (colors are designed for this target, not post-adjusted).

    private val black = Color(0xFF000000)

    // The colors the app draws as text at the default zone count: seven for power, five for HR.
    private fun textColors(palette: ZonePalette, isHr: Boolean, isNightMode: Boolean) =
        (if (isHr) DEFAULT_HR_ZONES else DEFAULT_POWER_ZONES).let { count ->
            (1..count).map {
                zoneColor(FieldColor.Zone(it, count, palette, isHr), isNightMode = isNightMode)
            }
        }

    private fun textOnDark(palette: ZonePalette, isHr: Boolean) =
        textColors(palette, isHr, isNightMode = true)

    private fun textOnLight(palette: ZonePalette, isHr: Boolean) =
        textColors(palette, isHr, isNightMode = false)

    private fun assertReadable(name: String, color: Color, threshold: Double = 45.0) {
        val lc = abs(apcaContrast(color, black))
        assertTrue(
            "$name hex=${color.value.toString(16).uppercase()} Lc=${"%.1f".format(lc)} < $threshold",
            lc >= threshold,
        )
    }

    @Test
    fun `Karoo Z1 readable on karoo dark`() =
        assertReadable("Karoo Z1", textOnDark(ZonePalette.KAROO, isHr = false)[0])

    @Test
    fun `Karoo Z2 readable on karoo dark`() =
        assertReadable("Karoo Z2", textOnDark(ZonePalette.KAROO, isHr = false)[1])

    @Test
    fun `Karoo Z3 readable on karoo dark`() =
        assertReadable("Karoo Z3", textOnDark(ZonePalette.KAROO, isHr = false)[2])

    @Test
    fun `Karoo Z4 readable on karoo dark`() =
        assertReadable("Karoo Z4", textOnDark(ZonePalette.KAROO, isHr = false)[3])

    @Test
    fun `Karoo Z5 readable on karoo dark`() =
        assertReadable("Karoo Z5", textOnDark(ZonePalette.KAROO, isHr = false)[4])

    @Test
    fun `Karoo Z6 readable on karoo dark`() =
        assertReadable("Karoo Z6", textOnDark(ZonePalette.KAROO, isHr = false)[5])

    @Test
    fun `Karoo Z7 readable on karoo dark`() =
        assertReadable("Karoo Z7", textOnDark(ZonePalette.KAROO, isHr = false)[6])

    @Test
    fun `Karoo HR Z1 readable on karoo dark`() =
        assertReadable("Karoo HR Z1", textOnDark(ZonePalette.KAROO, isHr = true)[0])

    @Test
    fun `Karoo HR Z2 readable on karoo dark`() =
        assertReadable("Karoo HR Z2", textOnDark(ZonePalette.KAROO, isHr = true)[1])

    @Test
    fun `Karoo HR Z3 readable on karoo dark`() =
        assertReadable("Karoo HR Z3", textOnDark(ZonePalette.KAROO, isHr = true)[2])

    @Test
    fun `Karoo HR Z4 readable on karoo dark`() =
        assertReadable("Karoo HR Z4", textOnDark(ZonePalette.KAROO, isHr = true)[3])

    @Test
    fun `Karoo HR Z5 readable on karoo dark`() =
        assertReadable("Karoo HR Z5", textOnDark(ZonePalette.KAROO, isHr = true)[4])

    @Test
    fun `Wahoo Z1 readable on karoo dark`() =
        assertReadable("Wahoo Z1", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = false)[0])

    @Test
    fun `Wahoo Z2 readable on karoo dark`() =
        assertReadable("Wahoo Z2", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = false)[1])

    @Test
    fun `Wahoo Z3 readable on karoo dark`() =
        assertReadable("Wahoo Z3", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = false)[2])

    @Test
    fun `Wahoo Z4 readable on karoo dark`() =
        assertReadable("Wahoo Z4", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = false)[3])

    @Test
    fun `Wahoo Z5 readable on karoo dark`() =
        assertReadable("Wahoo Z5", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = false)[4])

    @Test
    fun `Wahoo Z6 readable on karoo dark`() =
        assertReadable("Wahoo Z6", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = false)[5])

    @Test
    fun `Wahoo Z7 readable on karoo dark`() =
        assertReadable("Wahoo Z7", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = false)[6])

    @Test
    fun `Wahoo HR Z1 readable on karoo dark`() =
        assertReadable("Wahoo HR Z1", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = true)[0])

    @Test
    fun `Wahoo HR Z2 readable on karoo dark`() =
        assertReadable("Wahoo HR Z2", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = true)[1])

    @Test
    fun `Wahoo HR Z3 readable on karoo dark`() =
        assertReadable("Wahoo HR Z3", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = true)[2])

    @Test
    fun `Wahoo HR Z4 readable on karoo dark`() =
        assertReadable("Wahoo HR Z4", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = true)[3])

    @Test
    fun `Wahoo HR Z5 readable on karoo dark`() =
        assertReadable("Wahoo HR Z5", textOnDark(ZonePalette.WAHOO_LEGACY, isHr = true)[4])

    @Test
    fun `Intervals Z1 readable on karoo dark`() =
        assertReadable("Intervals Z1", textOnDark(ZonePalette.INTERVALS, isHr = false)[0])

    @Test
    fun `Intervals Z2 readable on karoo dark`() =
        assertReadable("Intervals Z2", textOnDark(ZonePalette.INTERVALS, isHr = false)[1])

    @Test
    fun `Intervals Z3 readable on karoo dark`() =
        assertReadable("Intervals Z3", textOnDark(ZonePalette.INTERVALS, isHr = false)[2])

    @Test
    fun `Intervals Z4 readable on karoo dark`() =
        assertReadable("Intervals Z4", textOnDark(ZonePalette.INTERVALS, isHr = false)[3])

    @Test
    fun `Intervals Z5 readable on karoo dark`() =
        assertReadable("Intervals Z5", textOnDark(ZonePalette.INTERVALS, isHr = false)[4])

    @Test
    fun `Intervals Z6 readable on karoo dark`() =
        assertReadable("Intervals Z6", textOnDark(ZonePalette.INTERVALS, isHr = false)[5])

    @Test
    fun `Intervals Z7 readable on karoo dark`() =
        assertReadable("Intervals Z7", textOnDark(ZonePalette.INTERVALS, isHr = false)[6])

    @Test
    fun `Intervals HR Z1 readable on karoo dark`() =
        assertReadable("Intervals HR Z1", textOnDark(ZonePalette.INTERVALS, isHr = true)[0])

    @Test
    fun `Intervals HR Z2 readable on karoo dark`() =
        assertReadable("Intervals HR Z2", textOnDark(ZonePalette.INTERVALS, isHr = true)[1])

    @Test
    fun `Intervals HR Z3 readable on karoo dark`() =
        assertReadable("Intervals HR Z3", textOnDark(ZonePalette.INTERVALS, isHr = true)[2])

    @Test
    fun `Intervals HR Z4 readable on karoo dark`() =
        assertReadable("Intervals HR Z4", textOnDark(ZonePalette.INTERVALS, isHr = true)[3])

    @Test
    fun `Intervals HR Z5 readable on karoo dark`() =
        assertReadable("Intervals HR Z5", textOnDark(ZonePalette.INTERVALS, isHr = true)[4])

    @Test
    fun `Zwift Z1 readable on karoo dark`() =
        assertReadable("Zwift Z1", textOnDark(ZonePalette.ZWIFT, isHr = false)[0])

    @Test
    fun `Zwift Z2 readable on karoo dark`() =
        assertReadable("Zwift Z2", textOnDark(ZonePalette.ZWIFT, isHr = false)[1])

    @Test
    fun `Zwift Z3 readable on karoo dark`() =
        assertReadable("Zwift Z3", textOnDark(ZonePalette.ZWIFT, isHr = false)[2])

    @Test
    fun `Zwift Z4 readable on karoo dark`() =
        assertReadable("Zwift Z4", textOnDark(ZonePalette.ZWIFT, isHr = false)[3])

    @Test
    fun `Zwift Z5 readable on karoo dark`() =
        assertReadable("Zwift Z5", textOnDark(ZonePalette.ZWIFT, isHr = false)[4])

    @Test
    fun `Zwift Z6 readable on karoo dark`() =
        assertReadable("Zwift Z6", textOnDark(ZonePalette.ZWIFT, isHr = false)[5])

    @Test
    fun `Zwift Z7 readable on karoo dark`() =
        assertReadable("Zwift Z7", textOnDark(ZonePalette.ZWIFT, isHr = false)[6])

    @Test
    fun `Zwift HR Z1 readable on karoo dark`() =
        assertReadable("Zwift HR Z1", textOnDark(ZonePalette.ZWIFT, isHr = true)[0])

    @Test
    fun `Zwift HR Z2 readable on karoo dark`() =
        assertReadable("Zwift HR Z2", textOnDark(ZonePalette.ZWIFT, isHr = true)[1])

    @Test
    fun `Zwift HR Z3 readable on karoo dark`() =
        assertReadable("Zwift HR Z3", textOnDark(ZonePalette.ZWIFT, isHr = true)[2])

    @Test
    fun `Zwift HR Z4 readable on karoo dark`() =
        assertReadable("Zwift HR Z4", textOnDark(ZonePalette.ZWIFT, isHr = true)[3])

    @Test
    fun `Zwift HR Z5 readable on karoo dark`() =
        assertReadable("Zwift HR Z5", textOnDark(ZonePalette.ZWIFT, isHr = true)[4])

    // --- Readability audit: light-mode palettes vs white (#FFFFFF) datafield background ---

    private val white = Color(0xFFFFFFFF)

    private fun assertReadableOnWhite(name: String, color: Color, threshold: Double = 45.0) {
        val lc = abs(apcaContrast(color, white))
        assertTrue(
            "$name hex=${color.value.toString(16).uppercase()} Lc=${"%.1f".format(lc)} < $threshold",
            lc >= threshold,
        )
    }

    @Test
    fun `every text-on-light power palette zone meets contrast on white`() {
        val palettes =
            mapOf(
                "Karoo" to textOnLight(ZonePalette.KAROO, isHr = false),
                "Barberfish" to textOnLight(ZonePalette.BARBERFISH, isHr = false),
                "Wahoo" to textOnLight(ZonePalette.WAHOO_LEGACY, isHr = false),
                "Intervals" to textOnLight(ZonePalette.INTERVALS, isHr = false),
                "Zwift" to textOnLight(ZonePalette.ZWIFT, isHr = false),
            )
        for ((name, colors) in palettes) {
            colors.forEachIndexed { i, c -> assertReadableOnWhite("$name Z${i + 1}", c) }
        }
    }

    @Test
    fun `every text-on-light hr palette zone meets contrast on white`() {
        val palettes =
            mapOf(
                "Karoo HR" to textOnLight(ZonePalette.KAROO, isHr = true),
                "Barberfish HR" to textOnLight(ZonePalette.BARBERFISH, isHr = true),
                "Wahoo HR" to textOnLight(ZonePalette.WAHOO_LEGACY, isHr = true),
                "Intervals HR" to textOnLight(ZonePalette.INTERVALS, isHr = true),
                "Zwift HR" to textOnLight(ZonePalette.ZWIFT, isHr = true),
            )
        for ((name, colors) in palettes) {
            colors.forEachIndexed { i, c -> assertReadableOnWhite("$name Z${i + 1}", c) }
        }
    }

    // --- Barberfish palette (improved-progression sibling of Karoo) ---

    @Test
    fun `every Barberfish text-on-dark zone meets contrast on black`() {
        textOnDark(ZonePalette.BARBERFISH, isHr = false).forEachIndexed { i, c ->
            assertReadable("Barberfish Z${i + 1}", c)
        }
        textOnDark(ZonePalette.BARBERFISH, isHr = true).forEachIndexed { i, c ->
            assertReadable("Barberfish HR Z${i + 1}", c)
        }
    }

    // Five HR zones are the same [0,1,2,3,5] slice of the power palette Karoo uses (drops Z5).
    @Test
    fun `Barberfish HR palette is the power subset 0 1 2 3 5`() {
        val subset = listOf(0, 1, 2, 3, 5)
        val power = fills(ZonePalette.BARBERFISH, false, DEFAULT_POWER_ZONES)
        val hr = fills(ZonePalette.BARBERFISH, true, DEFAULT_HR_ZONES)
        assertEquals(subset.map { power[it] }, hr)
        assertEquals(
            subset.map { textOnDark(ZonePalette.BARBERFISH, isHr = false)[it] },
            textOnDark(ZonePalette.BARBERFISH, isHr = true),
        )
        assertEquals(
            subset.map { textOnLight(ZonePalette.BARBERFISH, isHr = false)[it] },
            textOnLight(ZonePalette.BARBERFISH, isHr = true),
        )
    }

    // --- bestTextOnBackground picker ---
    // The runtime rule in FieldColor.toColorConfig: in BACKGROUND mode, pick the
    // text color (white vs black) with max APCA |Lc| against the fill color.

    private fun assertPickReadable(name: String, bg: Color, threshold: Double = 45.0) {
        val pick = bestTextOnBackground(bg)
        val lc = abs(apcaContrast(pick, bg))
        val bgHex = bg.value.toString(16).uppercase().takeLast(8)
        assertTrue("$name (bg=#$bgHex) Lc=${"%.1f".format(lc)} < $threshold", lc >= threshold)
    }

    @Test
    fun `picker chooses white on pure black`() =
        assertEquals(Color.White, bestTextOnBackground(Color.Black))

    @Test
    fun `picker chooses black on pure white`() =
        assertEquals(Color.Black, bestTextOnBackground(Color.White))

    @Test
    fun `picker yields readable contrast on every zone of every count`() {
        forEveryZone { name, palette, isHr, count, zone ->
            for (forText in listOf(true, false)) {
                assertPickReadable(
                    "$name forText=$forText",
                    zoneColor(FieldColor.Zone(zone, count, palette, isHr), forText),
                )
            }
        }
    }

    @Test
    fun `picker yields readable contrast on every grade palette band`() {
        // Sweep grades wide enough to hit every band on every palette (incl. Turbo's negatives).
        val grades = generateSequence(-15.0) { if (it >= 30.0) null else it + 0.5 }.toList()
        for (palette in GradePalette.entries) {
            for (forText in listOf(true, false)) {
                val seen = mutableSetOf<ULong>()
                for (g in grades) {
                    val bg = gradeColor(g, palette, forText) ?: continue
                    if (!seen.add(bg.value)) continue
                    assertPickReadable("$palette grade=$g forText=$forText", bg)
                }
            }
        }
    }

    @Test
    fun `picker yields readable contrast across the threshold gradient`() {
        // Reconstructs thresholdBackgroundColor's lerp (Black/White → RDYLGN_RED/GREEN with sqrt).
        val red = Color(0xFFD73027)
        val green = Color(0xFF1A9850)
        for (isNight in listOf(true, false)) {
            val neutral = if (isNight) Color.Black else Color.White
            for (i in -10..10) {
                val f = i / 10f
                val end = if (f >= 0f) green else red
                val bg = lerp(neutral, end, sqrt(abs(f)))
                assertPickReadable("threshold isNight=$isNight factor=$f", bg)
            }
        }
    }

    // Turbo extremes — sanity check that the picker actually flips on bright shades.
    @Test
    fun `Turbo crimson keeps white text`() =
        assertEquals(Color.White, bestTextOnBackground(Color(0xFF8E1201)))

    @Test
    fun `Turbo dark purple keeps white text`() =
        assertEquals(Color.White, bestTextOnBackground(Color(0xFF401C4C)))

    @Test
    fun `Turbo yellow flips to black text`() =
        assertEquals(Color.Black, bestTextOnBackground(Color(0xFFF1D749)))

    @Test
    fun `Turbo lime flips to black text`() =
        assertEquals(Color.Black, bestTextOnBackground(Color(0xFFB0F94D)))

    @Test
    fun `Turbo mint flips to black text`() =
        assertEquals(Color.Black, bestTextOnBackground(Color(0xFF30F0A9)))

    // --- Zone boundary math ---

    private fun zones(vararg maxes: Int) = maxes.map { UserProfile.Zone(min = 0, max = it) }

    @Test
    fun `powerZone returns 1 below first threshold`() {
        val zones = zones(150, 200, 250, 300, 350, 400)
        assertEquals(1, powerZone(100.0, zones))
    }

    @Test
    fun `powerZone returns correct zone at exact boundary`() {
        val zones = zones(150, 200, 250)
        assertEquals(1, powerZone(150.0, zones))
        assertEquals(2, powerZone(151.0, zones))
        assertEquals(2, powerZone(200.0, zones))
    }

    @Test
    fun `powerZone returns last zone above all thresholds`() {
        val zones = zones(150, 200, 250)
        assertEquals(3, powerZone(300.0, zones))
    }

    @Test
    fun `powerZone with empty zones returns 1`() {
        assertEquals(1, powerZone(999.0, emptyList()))
    }

    @Test
    fun `hrZone returns 1 below first threshold`() {
        val zones = zones(120, 140, 160, 180)
        assertEquals(1, hrZone(100.0, zones))
    }

    @Test
    fun `hrZone returns last zone above all thresholds`() {
        val zones = zones(120, 140, 160, 180)
        assertEquals(4, hrZone(200.0, zones))
    }

    // --- Colors by zone count ---

    private fun forEveryZone(
        check: (name: String, palette: ZonePalette, isHr: Boolean, count: Int, zone: Int) -> Unit
    ) {
        val tables = ZonePalette.entries.flatMap { p -> listOf(true, false).map { p to it } }
        val zones = (1..MAX_ZONES).flatMap { count -> (1..count).map { count to it } }
        for ((palette, isHr) in tables) {
            for ((count, zone) in zones) {
                val kind = if (isHr) "HR" else "power"
                check("$palette $kind Z$zone of $count", palette, isHr, count, zone)
            }
        }
    }

    private fun fills(palette: ZonePalette, isHr: Boolean, count: Int) =
        (1..count).map { zoneColor(FieldColor.Zone(it, count, palette, isHr), forText = false) }

    private val blue = Color(0xFF2386D9)
    private val mint = Color(0xFF60EEB2)
    private val green = Color(0xFF00B988)
    private val yellow = Color(0xFFFFF500)
    private val amber = Color(0xFFFDC84C)
    private val salmon = Color(0xFFFB8C65)
    private val orange = Color(0xFFFE581F)
    private val red = Color(0xFFD60404)
    private val purple = Color(0xFFB700A2)

    @Test
    fun `every selection table has a row of n zones for each count up to nine`() {
        for (palette in ZonePalette.entries) {
            for (isHr in listOf(true, false)) {
                val table = zoneSelection(palette, isHr)
                assertEquals("$palette isHr=$isHr", (1..MAX_ZONES).toList(), table.map { it.size })
            }
        }
    }

    // The Karoo's zone editor: five zones run mint to red, then purple, orange, blue and amber
    // join in that order. Power and HR zones show the same colors.
    @Test
    fun `Karoo colors follow the zone count`() {
        val expected =
            mapOf(
                1 to listOf(yellow),
                2 to listOf(mint, red),
                3 to listOf(mint, yellow, red),
                4 to listOf(mint, yellow, salmon, red),
                5 to listOf(mint, green, yellow, salmon, red),
                6 to listOf(mint, green, yellow, salmon, red, purple),
                7 to listOf(mint, green, yellow, salmon, orange, red, purple),
                8 to listOf(blue, mint, green, yellow, salmon, orange, red, purple),
                9 to listOf(blue, mint, green, yellow, amber, salmon, orange, red, purple),
            )
        for ((count, colors) in expected) {
            assertEquals("power, $count zones", colors, fills(ZonePalette.KAROO, false, count))
            assertEquals("HR, $count zones", colors, fills(ZonePalette.KAROO, true, count))
        }
    }

    @Test
    fun `Barberfish follows the Karoo pick up to seven zones`() {
        val p = fills(ZonePalette.BARBERFISH, false, DEFAULT_POWER_ZONES)
        val five = listOf(p[0], p[1], p[2], p[3], p[5])
        assertEquals(listOf(p[0], p[2], p[5]), fills(ZonePalette.BARBERFISH, true, 3))
        assertEquals(five, fills(ZonePalette.BARBERFISH, false, 5))
        assertEquals(five + p[6], fills(ZonePalette.BARBERFISH, true, 6))
        assertEquals(p, fills(ZonePalette.BARBERFISH, true, 7))
    }

    // Zones stay a slice of the grade gradient: the azure of -2 to -6 per cent joins at eight
    // zones and the blue of -6 to -10 at nine.
    @Test
    fun `Barberfish adds its grade descent blues at eight and nine zones`() {
        val azure = gradeColor(-4.0, GradePalette.BARBERFISH, forText = false)!!
        val blue = gradeColor(-8.0, GradePalette.BARBERFISH, forText = false)!!
        val seven = fills(ZonePalette.BARBERFISH, false, DEFAULT_POWER_ZONES)
        for (isHr in listOf(true, false)) {
            assertEquals(
                listOf(azure) + seven,
                fills(ZonePalette.BARBERFISH, isHr, 8),
            )
            assertEquals(
                listOf(blue, azure) + seven,
                fills(ZonePalette.BARBERFISH, isHr, 9),
            )
        }
    }

    @Test
    fun `Intervals drops the teal below five zones and colors HR like power`() {
        val teal = Color(0xFF009E80)
        val p = fills(ZonePalette.INTERVALS, false, 7)
        assertEquals(teal, p[0])
        assertEquals(listOf(p[1], p[2], p[4]), fills(ZonePalette.INTERVALS, false, 3))
        assertEquals(listOf(p[1], p[2], p[3], p[4]), fills(ZonePalette.INTERVALS, false, 4))
        assertEquals(p.take(5), fills(ZonePalette.INTERVALS, true, 5))
        assertEquals(p, fills(ZonePalette.INTERVALS, true, 7))
    }

    @Test
    fun `Zwift HR zones run blue to red without the grey`() {
        assertEquals(
            fills(ZonePalette.ZWIFT, false, 6).drop(1),
            fills(ZonePalette.ZWIFT, true, 5),
        )
    }

    // A rider who adds a zone keeps every color they had. HSLuv is the exception by design: its
    // hues shift with the count.
    @Test
    fun `no palette drops a color when a zone is added from five up`() {
        for (palette in ZonePalette.entries - ZonePalette.HSLUV) {
            for (isHr in listOf(true, false)) {
                for (count in DEFAULT_HR_ZONES until MAX_ZONES) {
                    val missing =
                        fills(palette, isHr, count) - fills(palette, isHr, count + 1).toSet()
                    assertEquals(
                        "$palette isHr=$isHr $count to ${count + 1}",
                        emptyList<Color>(),
                        missing,
                    )
                }
            }
        }
    }

    // Wahoo Legacy picks five of its seven colors for five HR zones, adds the yellow at six, and
    // from seven matches the power zones.
    @Test
    fun `Wahoo Legacy HR zones add yellow at six and match power from seven`() {
        val p = fills(ZonePalette.WAHOO_LEGACY, false, 7)
        assertEquals(listOf(p[0], p[1], p[3], p[5], p[6]), fills(ZonePalette.WAHOO_LEGACY, true, 5))
        assertEquals(
            listOf(p[0], p[1], p[3], p[4], p[5], p[6]),
            fills(ZonePalette.WAHOO_LEGACY, true, 6),
        )
        for (count in 7..MAX_ZONES) {
            assertEquals(
                "$count zones",
                fills(ZonePalette.WAHOO_LEGACY, false, count),
                fills(ZonePalette.WAHOO_LEGACY, true, count),
            )
        }
    }

    // The Wahoo app: five HR zones are grey, cyan, green, yellow and red; six power zones add
    // the orange and seven the teal.
    @Test
    fun `Wahoo adds orange at six zones and teal at seven`() {
        val grey = Color(0xFFB3B3B3)
        val teal = Color(0xFF307080)
        val cyan = Color(0xFF5FDFFF)
        val green = Color(0xFF4ECD00)
        val yellow = Color(0xFFFFC500)
        val orange = Color(0xFFFB8B04)
        val red = Color(0xFFDD0000)
        for (isHr in listOf(true, false)) {
            assertEquals(
                listOf(grey, cyan, green, yellow, red),
                fills(ZonePalette.WAHOO_GEN3, isHr, 5),
            )
            assertEquals(
                listOf(grey, cyan, green, yellow, orange, red),
                fills(ZonePalette.WAHOO_GEN3, isHr, 6),
            )
            assertEquals(
                listOf(grey, teal, cyan, green, yellow, orange, red, red, red),
                fills(ZonePalette.WAHOO_GEN3, isHr, 9),
            )
        }
    }

    // HSLuv spreads n hues evenly over one arc, so its colors shift with the zone count and
    // every zone has its own color at every count. Both ends of the arc stay fixed.
    @Test
    fun `HSLuv spreads its hues evenly for each zone count`() {
        fun hex(vararg rgb: Long) = rgb.map { Color(0xFF000000 or it) }
        assertEquals(
            hex(0x9395A1, 0x00A5B8, 0x00AA86, 0x71A500, 0xBB9000, 0xFF5F68, 0xFF41DF),
            fills(ZonePalette.HSLUV, false, 7),
        )
        assertEquals(
            hex(0x9395A1, 0x00A8A0, 0x71A500, 0xE17C00, 0xFF41DF),
            fills(ZonePalette.HSLUV, true, 5),
        )
        for (count in 2..MAX_ZONES) {
            val colors = fills(ZonePalette.HSLUV, false, count)
            assertEquals("$count zones", colors, fills(ZonePalette.HSLUV, true, count))
            assertEquals("$count zones", count, colors.distinct().size)
            assertEquals("$count zones", Color(0xFF9395A1), colors.first())
            assertEquals("$count zones", Color(0xFFFF41DF), colors.last())
        }
    }

    @Test
    fun `a palette with fewer colors than zones repeats its top color`() {
        val zwiftRed = Color(0xFFFF2F00)
        assertEquals(
            listOf(zwiftRed, zwiftRed, zwiftRed),
            fills(ZonePalette.ZWIFT, false, 8).drop(5),
        )
        assertEquals(listOf(zwiftRed, zwiftRed), fills(ZonePalette.ZWIFT, true, 6).drop(4))
        val intervals = fills(ZonePalette.INTERVALS, false, 9)
        assertEquals(intervals[6], intervals[8])
    }

    @Test
    fun `zones and counts out of range take the nearest color instead of white`() {
        for (palette in ZonePalette.entries) {
            for (isHr in listOf(true, false)) {
                val top = zoneColor(FieldColor.Zone(MAX_ZONES, MAX_ZONES, palette, isHr))
                assertEquals(
                    "$palette zone past count",
                    top,
                    zoneColor(FieldColor.Zone(12, MAX_ZONES, palette, isHr)),
                )
                assertEquals(
                    "$palette count past nine",
                    top,
                    zoneColor(FieldColor.Zone(12, 12, palette, isHr)),
                )
                assertEquals(
                    "$palette zone below one",
                    zoneColor(FieldColor.Zone(1, DEFAULT_HR_ZONES, palette, isHr)),
                    zoneColor(FieldColor.Zone(0, DEFAULT_HR_ZONES, palette, isHr)),
                )
                assertEquals(
                    "$palette count below one",
                    zoneColor(FieldColor.Zone(1, 1, palette, isHr)),
                    zoneColor(FieldColor.Zone(1, 0, palette, isHr)),
                )
            }
        }
    }

    // HSLuv colors are designed for |Lc| ≥ 43 and are not corrected per theme.
    @Test
    fun `every zone color for text meets contrast on its theme`() {
        forEveryZone { name, palette, isHr, count, zone ->
            val threshold = if (palette == ZonePalette.HSLUV) 43.0 else 45.0
            assertReadable(
                name,
                zoneColor(FieldColor.Zone(zone, count, palette, isHr), isNightMode = true),
                threshold,
            )
            if (palette != ZonePalette.HSLUV) {
                assertReadableOnWhite(
                    name,
                    zoneColor(FieldColor.Zone(zone, count, palette, isHr), isNightMode = false),
                )
            }
        }
    }

    @Test
    fun `default zone counts are seven for power and five for HR`() {
        assertEquals(7, DEFAULT_POWER_ZONES)
        assertEquals(5, DEFAULT_HR_ZONES)
    }
}
