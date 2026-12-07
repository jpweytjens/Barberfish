package com.jpweytjens.barberfish.datatype.shared

import androidx.compose.ui.graphics.Color
import io.hammerhead.karooext.models.UserProfile
import kotlin.math.abs
import kotlin.math.pow

// APCA-W3 (SAPC-0.98G-4g) Accessible Perceptual Contrast Algorithm.
// Returns Lc value: |Lc| ≥ 50 is the minimum for readable large text (~18 sp+).
// Positive = normal polarity (dark text on light bg); negative = reverse (light text on dark bg).
// Reference: https://github.com/Myndex/SAPC-APCA
internal fun apcaContrast(textColor: Color, bgColor: Color): Double {
    // APCA-W3 v0.1.7: luminance uses simple ^2.4 power (not piecewise sRGB linearization).
    fun luminance(c: Color): Double =
        c.red.toDouble().pow(2.4) * 0.2126729 +
            c.green.toDouble().pow(2.4) * 0.7151522 +
            c.blue.toDouble().pow(2.4) * 0.0721750
    // Soft clamp for near-black levels (no scaling factor in v0.1.7).
    fun softClamp(y: Double) = if (y < 0.022) y + (0.022 - y).pow(1.414) else y

    val yt = softClamp(luminance(textColor))
    val yb = softClamp(luminance(bgColor))
    if (abs(yb - yt) < 0.0005) return 0.0
    val sapc =
        when {
            yt < yb -> (yb.pow(0.56) - yt.pow(0.57)) * 1.14 // normal: dark text on light bg
            else -> (yb.pow(0.65) - yt.pow(0.62)) * 1.14 // reverse: light text on dark bg
        }
    return when {
        abs(sapc) < 0.1 -> 0.0
        sapc > 0 -> (sapc - 0.027) * 100
        else -> (sapc + 0.027) * 100
    }
}

// The Karoo dark ride screen background color.
internal val karooDark = Color(0xFF1B2D2D)

// True when this color meets minimum APCA contrast on the Karoo dark ride screen.
internal fun Color.isReadableOnKaroo(minLc: Double = 45.0) =
    abs(apcaContrast(this, karooDark)) >= minLc

// Pick whichever of [textOptions] yields the higher APCA |Lc| against [bg].
// Used in BACKGROUND colorMode so dark fills (Turbo crimson, etc.) get black
// text while light fills keep white, regardless of system night mode.
internal fun bestTextOnBackground(
    bg: Color,
    textOptions: Pair<Color, Color> = Color.White to Color.Black,
): Color {
    val (a, b) = textOptions
    return if (abs(apcaContrast(a, bg)) >= abs(apcaContrast(b, bg))) a else b
}

internal const val MAX_POWER_ZONES = 7
// HR palettes hold seven colors: the five-zone set, then two for the top of seven-zone models
// (Friel's 5a/5b/5c, Intervals.icu's default). Riders with five zones see the first five only.
internal const val MAX_HR_ZONES = 7

// Karoo power zones (7 zones, low to high)
internal val karooPowerColors =
    listOf(
        Color(0xFF60EEB2), // Zone 1 – Active Recovery   (mint green)
        Color(0xFF00B988), // Zone 2 – Endurance         (green)
        Color(0xFFFFF500), // Zone 3 – Tempo             (yellow)
        Color(0xFFFB8C65), // Zone 4 – Lactate Threshold (salmon)
        Color(0xFFFE581F), // Zone 5 – VO2 Max           (orange)
        Color(0xFFD60404), // Zone 6 – Anaerobic         (red)
        Color(0xFFB700A2), // Zone 7 – Neuromuscular     (purple)
    )

// Karoo HR zones — the [0,1,2,3,5] subset of power the readable variants also use, then power's
// purple (Zone 6) and a deeper violet (Zone 7) for seven-zone models
internal val karooHrColors =
    listOf(0, 1, 2, 3, 5, 6).map { karooPowerColors[it] } + Color(0xFF481FC2)

// Barberfish power zones (7 zones) — the Barberfish grade gradient sliced into zones: its flat
// band is Zone 1, its six climb bands are Zones 2–7. An even-progression sibling of the Karoo
// palette. Source of truth for the Barberfish grade climb bands (see GradeBands.kt).
internal val barberfishPowerColors =
    listOf(
        Color(0xFF5CC066), // Zone 1 – Active Recovery   (flat green)
        Color(0xFFB2D40F), // Zone 2 – Endurance         (yellow-green)
        Color(0xFFF5E313), // Zone 3 – Tempo             (yellow)
        Color(0xFFEC990C), // Zone 4 – Lactate Threshold (orange)
        Color(0xFFEA6607), // Zone 5 – VO2 Max           (red-orange)
        Color(0xFFD7040A), // Zone 6 – Anaerobic         (red)
        Color(0xFF7404A8), // Zone 7 – Neuromuscular     (purple)
    )

// Barberfish HR zones — same subset as Karoo (drops Zone 5), then power's purple (Zone 6) and a
// deeper violet (Zone 7) for seven-zone models
internal val barberfishHrColors =
    listOf(0, 1, 2, 3, 5, 6).map { barberfishPowerColors[it] } + Color(0xFF3413C2)

// Wahoo power zones (7 zones, low to high)
internal val wahooPowerColors =
    listOf(
        Color(0xFFE6E6E8), // Zone 1 – Recovery Miles    (grey)
        Color(0xFF213665), // Zone 2 – Foundation Miles  (navy)
        Color(0xFF4394C9), // Zone 3 – Endurance Miles   (blue)
        Color(0xFF6ED65D), // Zone 4 – Tempo             (green)
        Color(0xFFF9EB4D), // Zone 5 – Steady State      (yellow)
        Color(0xFFE96D2D), // Zone 6 – Climbing Repeats  (orange)
        Color(0xFFE43226), // Zone 7 – Power Intervals   (red)
    )

// Wahoo HR zones — the [0,1,3,5,6] subset of power the readable variants also use. Power ends at
// red, so Zones 6 and 7 of seven-zone models continue into purple.
internal val wahooHrColors =
    listOf(0, 1, 3, 5, 6).map { wahooPowerColors[it] } +
        listOf(Color(0xFFA62CA2), Color(0xFF761DA8))

// Intervals.icu power zones (7 zones)
internal val intervalsPowerColors =
    listOf(
        Color(0xFF009E80), // Zone 1 – Active Recovery   (teal)
        Color(0xFF009E00), // Zone 2 – Endurance         (green)
        Color(0xFFFFCB0E), // Zone 3 – Tempo             (yellow)
        Color(0xFFFF7F0E), // Zone 4 – Lactate Threshold (orange)
        Color(0xFFDD0447), // Zone 5 – VO2 Max           (pink)
        Color(0xFF6633CC), // Zone 6 – Anaerobic         (purple)
        Color(0xFF504861), // Zone 7 – Neuromuscular     (grey-purple)
    )

// Intervals.icu HR zones — the power palette, as Intervals.icu colors its own HR zones
internal val intervalsHrColors = intervalsPowerColors.take(7)

// Zwift power zones (6 zones; zone 7 reuses zone 6 color)
internal val zwiftPowerColors =
    listOf(
        Color(0xFF7F7F7F), // Zone 1 – Active Recovery   (grey)
        Color(0xFF2C88FF), // Zone 2 – Endurance         (blue)
        Color(0xFF56C151), // Zone 3 – Tempo             (green)
        Color(0xFFFFCE20), // Zone 4 – Lactate Threshold (yellow)
        Color(0xFFFF652D), // Zone 5 – VO2 Max           (orange)
        Color(0xFFFF2F00), // Zone 6 – Anaerobic         (red)
        Color(0xFFFF2F00), // Zone 7 – Neuromuscular     (red, same as zone 6)
    )

// Zwift HR zones — the first 6 of the Zwift palette (its Zone 7 repeats Zone 6), then purple
internal val zwiftHrColors = zwiftPowerColors.take(6) + Color(0xFF9B26C7)

// HSLuv power zones: L=62, S=100, hue starts at 260° with steps of -50° (Z1: S=10)
internal val hsluvPowerColors =
    listOf(
        Color(0xFF9395A1), // Z1 Recovery       (h=260° s=10  l=62)
        Color(0xFF00A5B8), // Z2 Endurance      (h=210° s=100 l=62)
        Color(0xFF00AA86), // Z3 Tempo          (h=160° s=100 l=62)
        Color(0xFF71A500), // Z4 Threshold      (h=110° s=100 l=62)
        Color(0xFFBB9000), // Z5 VO₂max         (h= 60° s=100 l=62)
        Color(0xFFFF5F68), // Z6 Anaerobic      (h= 10° s=100 l=62)
        Color(0xFFFF41DF), // Z7 Neuromuscular  (h=320° s=100 l=62)
    )

// HSLuv HR zones: Z1, Z2, Z4, Z6, Z7 from the power palette (Wahoo-style selection), then
// h=290° and h=272° (s=100 l=62) for Zones 6 and 7 of seven-zone models
internal val hsluvHrColors =
    listOf(0, 1, 3, 5, 6).map { hsluvPowerColors[it] } +
        listOf(Color(0xFFCE69FF), Color(0xFF9D82FF))

// Readable palettes: HSLuv-corrected to |Lc| ≥ 45 against the datafield
// background. Dark variants target #000000 (night mode); Light variants
// target #FFFFFF (day mode). Pre-computed via scripts/apca_hsluv.py.
// HR palettes are index subsets of their power palette, plus the HR-only Zone 6/7 colors
// corrected the same way (adjust_for_readability in scripts/palettes.py).
internal val karooPowerColorsReadableDark =
    listOf(
        Color(0xFF60EEB2), // Zone 1 – Active Recovery   (mint green)
        Color(0xFF00B988), // Zone 2 – Endurance         (green)
        Color(0xFFFFF500), // Zone 3 – Tempo             (yellow)
        Color(0xFFFB8C65), // Zone 4 – Lactate Threshold (salmon)
        Color(0xFFFE5D2C), // Zone 5 – VO2 Max           (orange), was #FE581F
        Color(0xFFFE5A5A), // Zone 6 – Anaerobic         (red), was #D60404
        Color(0xFFFF26E3), // Zone 7 – Neuromuscular     (purple), was #B700A2
    )
internal val karooHrColorsReadableDark =
    listOf(0, 1, 2, 3, 5, 6).map { karooPowerColorsReadableDark[it] } + Color(0xFF9586F4)

internal val barberfishPowerColorsReadableDark =
    listOf(
        Color(0xFF5CC066), // Zone 1 – Active Recovery   (flat green)
        Color(0xFFB2D40F), // Zone 2 – Endurance         (yellow-green)
        Color(0xFFF5E313), // Zone 3 – Tempo             (yellow)
        Color(0xFFEC990C), // Zone 4 – Lactate Threshold (orange)
        Color(0xFFF26A08), // Zone 5 – VO2 Max           (red-orange), was #EA6607
        Color(0xFFFE5A5B), // Zone 6 – Anaerobic         (red), was #D7040A
        Color(0xFFC06FFE), // Zone 7 – Neuromuscular     (purple), was #7404A8
    )
internal val barberfishHrColorsReadableDark =
    listOf(0, 1, 2, 3, 5, 6).map { barberfishPowerColorsReadableDark[it] } + Color(0xFF9086F9)

internal val wahooPowerColorsReadableDark =
    listOf(
        Color(0xFFE6E6E8), // Zone 1 – Recovery Miles    (grey)
        Color(0xFF7692E1), // Zone 2 – Foundation Miles  (navy), was #213665
        Color(0xFF479CD3), // Zone 3 – Endurance Miles   (blue), was #4394C9
        Color(0xFF6ED65D), // Zone 4 – Tempo             (green)
        Color(0xFFF9EB4D), // Zone 5 – Steady State      (yellow)
        Color(0xFFEC6F2E), // Zone 6 – Climbing Repeats  (orange), was #E96D2D
        Color(0xFFF6635D), // Zone 7 – Power Intervals   (red), was #E43226
    )
internal val wahooHrColorsReadableDark =
    listOf(0, 1, 3, 5, 6).map { wahooPowerColorsReadableDark[it] } +
        listOf(Color(0xFFEE4AE9), Color(0xFFBC74F4))

internal val intervalsPowerColorsReadableDark =
    listOf(
        Color(0xFF00A787), // Zone 1 – Active Recovery   (teal), was #009E80
        Color(0xFF00AC00), // Zone 2 – Endurance         (green), was #009E00
        Color(0xFFFFCB0E), // Zone 3 – Tempo             (yellow)
        Color(0xFFFF7F0E), // Zone 4 – Lactate Threshold (orange)
        Color(0xFFFE5773), // Zone 5 – VO2 Max           (pink), was #DD0447
        Color(0xFF9D85EB), // Zone 6 – Anaerobic         (purple), was #6633CC
        Color(0xFF9992AA), // Zone 7 – Neuromuscular     (grey-purple), was #504861
    )
internal val intervalsHrColorsReadableDark = intervalsPowerColorsReadableDark.take(7)

internal val zwiftPowerColorsReadableDark =
    listOf(
        Color(0xFF959595), // Zone 1 – Active Recovery   (grey), was #7F7F7F
        Color(0xFF5193FF), // Zone 2 – Endurance         (blue), was #2C88FF
        Color(0xFF56C151), // Zone 3 – Tempo             (green)
        Color(0xFFFFCE20), // Zone 4 – Lactate Threshold (yellow)
        Color(0xFFFF652D), // Zone 5 – VO2 Max           (orange)
        Color(0xFFFF5A4D), // Zone 6 – Anaerobic         (red), was #FF2F00
        Color(0xFFFF5A4D), // Zone 7 – Neuromuscular     (red, same as zone 6), was #FF2F00
    )
internal val zwiftHrColorsReadableDark = zwiftPowerColorsReadableDark.take(6) + Color(0xFFC76DF4)

internal val karooPowerColorsReadableLight =
    listOf(
        Color(0xFF4BBE8E), // Zone 1 – Active Recovery   (mint green), was #60EEB2
        Color(0xFF00B988), // Zone 2 – Endurance         (green)
        Color(0xFFB7AF00), // Zone 3 – Tempo             (yellow), was #FFF500
        Color(0xFFFB8C65), // Zone 4 – Lactate Threshold (salmon)
        Color(0xFFFE581F), // Zone 5 – VO2 Max           (orange)
        Color(0xFFD60404), // Zone 6 – Anaerobic         (red)
        Color(0xFFB700A2), // Zone 7 – Neuromuscular     (purple)
    )
internal val karooHrColorsReadableLight =
    listOf(0, 1, 2, 3, 5, 6).map { karooPowerColorsReadableLight[it] } + Color(0xFF481FC2)

internal val barberfishPowerColorsReadableLight =
    listOf(
        Color(0xFF5CBF66), // Zone 1 – Active Recovery   (flat green), was #5CC066
        Color(0xFF9AB70B), // Zone 2 – Endurance         (yellow-green), was #B2D40F
        Color(0xFFBCAD0C), // Zone 3 – Tempo             (yellow), was #F5E313
        Color(0xFFEB990C), // Zone 4 – Lactate Threshold (orange), was #EC990C
        Color(0xFFEA6607), // Zone 5 – VO2 Max           (red-orange)
        Color(0xFFD7040A), // Zone 6 – Anaerobic         (red)
        Color(0xFF7404A8), // Zone 7 – Neuromuscular     (purple)
    )
internal val barberfishHrColorsReadableLight =
    listOf(0, 1, 2, 3, 5, 6).map { barberfishPowerColorsReadableLight[it] } + Color(0xFF3413C2)

internal val wahooPowerColorsReadableLight =
    listOf(
        Color(0xFFABABB2), // Zone 1 – Recovery Miles    (grey), was #E6E6E8
        Color(0xFF213665), // Zone 2 – Foundation Miles  (navy)
        Color(0xFF4394C9), // Zone 3 – Endurance Miles   (blue)
        Color(0xFF62BF52), // Zone 4 – Tempo             (green), was #6ED65D
        Color(0xFFB9AE37), // Zone 5 – Steady State      (yellow), was #F9EB4D
        Color(0xFFE96D2D), // Zone 6 – Climbing Repeats  (orange)
        Color(0xFFE43226), // Zone 7 – Power Intervals   (red)
    )
internal val wahooHrColorsReadableLight =
    listOf(0, 1, 3, 5, 6).map { wahooPowerColorsReadableLight[it] } +
        listOf(Color(0xFFA62CA2), Color(0xFF761DA8))

internal val intervalsPowerColorsReadableLight =
    listOf(
        Color(0xFF009E80), // Zone 1 – Active Recovery   (teal)
        Color(0xFF009E00), // Zone 2 – Endurance         (green)
        Color(0xFFD1A500), // Zone 3 – Tempo             (yellow), was #FFCB0E
        Color(0xFFFF7F0E), // Zone 4 – Lactate Threshold (orange)
        Color(0xFFDD0447), // Zone 5 – VO2 Max           (pink)
        Color(0xFF6633CC), // Zone 6 – Anaerobic         (purple)
        Color(0xFF504861), // Zone 7 – Neuromuscular     (grey-purple)
    )
internal val intervalsHrColorsReadableLight = intervalsPowerColorsReadableLight.take(7)

internal val zwiftPowerColorsReadableLight =
    listOf(
        Color(0xFF7F7F7F), // Zone 1 – Active Recovery   (grey)
        Color(0xFF2C88FF), // Zone 2 – Endurance         (blue)
        Color(0xFF56C051), // Zone 3 – Tempo             (green), was #56C151
        Color(0xFFD0A600), // Zone 4 – Lactate Threshold (yellow), was #FFCE20
        Color(0xFFFF652D), // Zone 5 – VO2 Max           (orange)
        Color(0xFFFF2F00), // Zone 6 – Anaerobic         (red)
        Color(0xFFFF2F00), // Zone 7 – Neuromuscular     (red, same as zone 6)
    )
internal val zwiftHrColorsReadableLight = zwiftPowerColorsReadableLight.take(6) + Color(0xFF9B26C7)

// When readable = true, isNightMode picks between the dark-bg-corrected
// (#000000) and light-bg-corrected (#FFFFFF) variant of the palette.
// readable = false ignores isNightMode and returns the original fill
// palette — BACKGROUND mode renders this color as the cell fill and lets
// bestTextOnBackground handle text contrast on top.
fun powerZoneColor(
    zone: Int,
    palette: ZonePalette = ZonePalette.KAROO,
    readable: Boolean = true,
    isNightMode: Boolean = true,
): Color {
    val colors =
        when (palette) {
            ZonePalette.KAROO ->
                when {
                    !readable -> karooPowerColors
                    isNightMode -> karooPowerColorsReadableDark
                    else -> karooPowerColorsReadableLight
                }
            ZonePalette.BARBERFISH ->
                when {
                    !readable -> barberfishPowerColors
                    isNightMode -> barberfishPowerColorsReadableDark
                    else -> barberfishPowerColorsReadableLight
                }
            ZonePalette.WAHOO ->
                when {
                    !readable -> wahooPowerColors
                    isNightMode -> wahooPowerColorsReadableDark
                    else -> wahooPowerColorsReadableLight
                }
            ZonePalette.INTERVALS ->
                when {
                    !readable -> intervalsPowerColors
                    isNightMode -> intervalsPowerColorsReadableDark
                    else -> intervalsPowerColorsReadableLight
                }
            ZonePalette.ZWIFT ->
                when {
                    !readable -> zwiftPowerColors
                    isNightMode -> zwiftPowerColorsReadableDark
                    else -> zwiftPowerColorsReadableLight
                }
            ZonePalette.HSLUV -> hsluvPowerColors
        }
    // A profile can have more zones than the palette has colors; those share the last color.
    return colors[(zone - 1).coerceIn(0, colors.lastIndex)]
}

fun hrZoneColor(
    zone: Int,
    palette: ZonePalette = ZonePalette.KAROO,
    readable: Boolean = true,
    isNightMode: Boolean = true,
): Color {
    val colors =
        when (palette) {
            ZonePalette.KAROO ->
                when {
                    !readable -> karooHrColors
                    isNightMode -> karooHrColorsReadableDark
                    else -> karooHrColorsReadableLight
                }
            ZonePalette.BARBERFISH ->
                when {
                    !readable -> barberfishHrColors
                    isNightMode -> barberfishHrColorsReadableDark
                    else -> barberfishHrColorsReadableLight
                }
            ZonePalette.WAHOO ->
                when {
                    !readable -> wahooHrColors
                    isNightMode -> wahooHrColorsReadableDark
                    else -> wahooHrColorsReadableLight
                }
            ZonePalette.INTERVALS ->
                when {
                    !readable -> intervalsHrColors
                    isNightMode -> intervalsHrColorsReadableDark
                    else -> intervalsHrColorsReadableLight
                }
            ZonePalette.ZWIFT ->
                when {
                    !readable -> zwiftHrColors
                    isNightMode -> zwiftHrColorsReadableDark
                    else -> zwiftHrColorsReadableLight
                }
            ZonePalette.HSLUV -> hsluvHrColors
        }
    // A profile can have more zones than the palette has colors; those share the last color.
    return colors[(zone - 1).coerceIn(0, colors.lastIndex)]
}

// Zone boundary math using the SDK-provided zone lists (respects the user's
// configured zones on their Karoo device, rather than hardcoded % thresholds).

fun powerZone(watts: Double, zones: List<UserProfile.Zone>): Int {
    if (zones.isEmpty()) return 1
    return zones.indexOfFirst { watts <= it.max }.let { if (it < 0) zones.size else it + 1 }
}

// Upper bound for a zone number shown by the zone fields: the profile's own zone count, or the
// palette size when the profile has no zones. Profiles can define any number of zones.
internal fun zoneLimit(zones: List<UserProfile.Zone>, paletteSize: Int): Int =
    zones.size.takeIf { it > 0 } ?: paletteSize

fun hrZone(bpm: Double, zones: List<UserProfile.Zone>): Int {
    if (zones.isEmpty()) return 1
    return zones.indexOfFirst { bpm <= it.max }.let { if (it < 0) zones.size else it + 1 }
}
