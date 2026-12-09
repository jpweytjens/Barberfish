package com.jpweytjens.barberfish.datatype.shared

import androidx.compose.ui.graphics.Color
import com.jpweytjens.barberfish.log.LogComponent
import io.hammerhead.karooext.models.UserProfile
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.pow
import timber.log.Timber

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

// The most zones a Karoo profile can hold. The selection tables below have a row for each count.
internal const val MAX_ZONES = 9

// The zone counts most profiles have. They stand in where no profile is at hand: the palette
// previews, and the zone fields when the profile lists no zones.
internal const val DEFAULT_POWER_ZONES = 7
internal const val DEFAULT_HR_ZONES = 5

// Every palette below is a list of colors, low to high, and a selection table. Row n of the
// table lists which of the colors a profile with n zones gets, by index and in zone order, so
// the color of a zone can depend on how many zones there are. A row repeats its top index
// where the palette has no further color to give.

// Karoo zone colors, low to high: the nine the Karoo's zone editor shows for a nine-zone
// profile. Power and HR zones share them, and the Karoo grade bands use the same colors.
internal val karooZoneColors =
    listOf(
        Color(0xFF2386D9), // blue
        Color(0xFF60EEB2), // mint green
        Color(0xFF00B988), // green
        Color(0xFFFFF500), // yellow
        Color(0xFFFDC84C), // amber
        Color(0xFFFB8C65), // salmon
        Color(0xFFFE581F), // orange
        Color(0xFFD60404), // red
        Color(0xFFB700A2), // purple
    )

// The Karoo's own pick for each zone count: five zones run mint to red, then purple, orange,
// blue and amber join in that order.
internal val karooZoneSelection =
    listOf(
        listOf(3),
        listOf(1, 7),
        listOf(1, 3, 7),
        listOf(1, 3, 5, 7),
        listOf(1, 2, 3, 5, 7),
        listOf(1, 2, 3, 5, 7, 8),
        listOf(1, 2, 3, 5, 6, 7, 8),
        listOf(0, 1, 2, 3, 5, 6, 7, 8),
        listOf(0, 1, 2, 3, 4, 5, 6, 7, 8),
    )

// The seven- and five-zone rows by name, for the grade bands and the palette previews.
internal val karooPowerColors = listOf(1, 2, 3, 5, 6, 7, 8).map { karooZoneColors[it] }
internal val karooHrColors = listOf(1, 2, 3, 5, 7).map { karooZoneColors[it] }

// Barberfish zone colors, low to high — the Barberfish grade gradient sliced into zones: two
// of its descent blues, its flat band and its six climb bands. An even-progression sibling of
// the Karoo palette. Source of truth for the Barberfish grade bands (see GradeBands.kt).
internal val barberfishZoneColors =
    listOf(
        Color(0xFF1A74B3), // blue
        Color(0xFF3298C4), // azure
        Color(0xFF5CC066), // flat green
        Color(0xFFB2D40F), // yellow-green
        Color(0xFFF5E313), // yellow
        Color(0xFFEC990C), // orange
        Color(0xFFEA6607), // red-orange
        Color(0xFFD7040A), // red
        Color(0xFF7404A8), // purple
    )

// Barberfish power zones (7 zones) — the flat band is Zone 1, the climb bands are Zones 2–7
internal val barberfishPowerColors = listOf(2, 3, 4, 5, 6, 7, 8).map { barberfishZoneColors[it] }

// Barberfish HR zones (5 zones) — the five-zone row below
internal val barberfishHrColors = listOf(0, 1, 2, 3, 5).map { barberfishPowerColors[it] }

// Barberfish follows the Karoo's pick up to seven zones, with its own colors. Eight zones add
// the azure below the flat green and nine the blue below that, the order the grade gradient
// descends in.
internal val barberfishZoneSelection =
    listOf(
        listOf(4),
        listOf(2, 7),
        listOf(2, 4, 7),
        listOf(2, 4, 5, 7),
        listOf(2, 3, 4, 5, 7),
        listOf(2, 3, 4, 5, 7, 8),
        listOf(2, 3, 4, 5, 6, 7, 8),
        listOf(1, 2, 3, 4, 5, 6, 7, 8),
        listOf(0, 1, 2, 3, 4, 5, 6, 7, 8),
    )

// Wahoo zone colors, low to high: the colors of the Wahoo app and the ELEMNT computers set up
// with it.
internal val wahooZoneColors =
    listOf(
        Color(0xFFB3B3B3), // grey
        Color(0xFF307080), // teal
        Color(0xFF5FDFFF), // cyan
        Color(0xFF4ECD00), // green
        Color(0xFFFFC500), // yellow
        Color(0xFFFB8B04), // orange
        Color(0xFFDD0000), // red
    )

// The app shows five HR zones as grey, cyan, green, yellow and red, adds the orange for six
// power zones and the teal for seven. Power and HR zones share the table here.
internal val wahooZoneSelection =
    listOf(
        listOf(0),
        listOf(0, 2),
        listOf(0, 2, 3),
        listOf(0, 2, 3, 4),
        listOf(0, 2, 3, 4, 6),
        listOf(0, 2, 3, 4, 5, 6),
        listOf(0, 1, 2, 3, 4, 5, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6, 6),
    )

// The seven- and five-zone rows by name, for the palette previews.
internal val wahooPowerColors = wahooZoneColors.take(7)
internal val wahooHrColors = listOf(0, 2, 3, 4, 6).map { wahooZoneColors[it] }

// Wahoo Legacy power zones (7 zones, low to high): the colors of the older ELEMNT companion
// app
internal val wahooLegacyPowerColors =
    listOf(
        Color(0xFFE6E6E8), // Zone 1 – Recovery Miles    (grey)
        Color(0xFF213665), // Zone 2 – Foundation Miles  (navy)
        Color(0xFF4394C9), // Zone 3 – Endurance Miles   (blue)
        Color(0xFF6ED65D), // Zone 4 – Tempo             (green)
        Color(0xFFF9EB4D), // Zone 5 – Steady State      (yellow)
        Color(0xFFE96D2D), // Zone 6 – Climbing Repeats  (orange)
        Color(0xFFE43226), // Zone 7 – Power Intervals   (red)
    )

// Wahoo Legacy HR zones (5 zones) — the [0,1,3,5,6] subset of power
internal val wahooLegacyHrColors = listOf(0, 1, 3, 5, 6).map { wahooLegacyPowerColors[it] }

// Power zones take the colors in order, as the app does for six and seven zones.
internal val wahooLegacyPowerSelection =
    listOf(
        listOf(0),
        listOf(0, 1),
        listOf(0, 1, 2),
        listOf(0, 1, 2, 3),
        listOf(0, 1, 2, 3, 4),
        listOf(0, 1, 2, 3, 4, 5),
        listOf(0, 1, 2, 3, 4, 5, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6, 6),
    )

// Up to five HR zones take the five-zone subset. Six zones add the yellow and seven the blue,
// so no color is dropped as zones are added.
internal val wahooLegacyHrSelection =
    listOf(
        listOf(0),
        listOf(0, 1),
        listOf(0, 1, 3),
        listOf(0, 1, 3, 5),
        listOf(0, 1, 3, 5, 6),
        listOf(0, 1, 3, 4, 5, 6),
        listOf(0, 1, 2, 3, 4, 5, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6, 6),
    )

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

// Intervals.icu HR zones (5 zones — first 5 of power palette)
internal val intervalsHrColors = intervalsPowerColors.take(5)

// Intervals.icu colors power and HR zones alike: from five zones in order, and with four or
// three zones a shorter set without the teal. It has no zones past seven.
internal val intervalsZoneSelection =
    listOf(
        listOf(1),
        listOf(1, 2),
        listOf(1, 2, 4),
        listOf(1, 2, 3, 4),
        listOf(0, 1, 2, 3, 4),
        listOf(0, 1, 2, 3, 4, 5),
        listOf(0, 1, 2, 3, 4, 5, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6, 6),
    )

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

// Zwift HR zones (5 zones) — the power colors without the grey, blue to red
internal val zwiftHrColors = listOf(1, 2, 3, 4, 5).map { zwiftPowerColors[it] }

// Zwift has six power zones; any above take its red.
internal val zwiftPowerSelection =
    listOf(
        listOf(0),
        listOf(0, 1),
        listOf(0, 1, 2),
        listOf(0, 1, 2, 3),
        listOf(0, 1, 2, 3, 4),
        listOf(0, 1, 2, 3, 4, 5),
        listOf(0, 1, 2, 3, 4, 5, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6),
        listOf(0, 1, 2, 3, 4, 5, 6, 6, 6),
    )

// Zwift has five HR zones, blue to red.
internal val zwiftHrSelection =
    listOf(
        listOf(1),
        listOf(1, 2),
        listOf(1, 2, 3),
        listOf(1, 2, 3, 4),
        listOf(1, 2, 3, 4, 5),
        listOf(1, 2, 3, 4, 5, 5),
        listOf(1, 2, 3, 4, 5, 5, 5),
        listOf(1, 2, 3, 4, 5, 5, 5, 5),
        listOf(1, 2, 3, 4, 5, 5, 5, 5, 5),
    )

// HSLuv zone colors: L=62, S=100, ordered by hue from 260° down through 320°, a 300° arc. The
// first is the muted Zone 1 (S=10). A profile with n zones gets n hues spread evenly over the
// arc, so the colors shift with the zone count: seven zones step by 50°, nine by 37.5°. This
// list holds every hue some count from one to nine uses.
internal val hsluvZoneColors =
    listOf(
        Color(0xFF9395A1), // h=260° s=10
        Color(0xFF00A3C6), // h=222.5°
        Color(0xFF00A4C0), // h=217.1°
        Color(0xFF00A5B8), // h=210°
        Color(0xFF00A6AE), // h=200°
        Color(0xFF00A8A0), // h=185°
        Color(0xFF00A996), // h=174.3°
        Color(0xFF00AA86), // h=160°
        Color(0xFF00AB72), // h=147.5°
        Color(0xFF00AC5F), // h=140°
        Color(0xFF00AE39), // h=131.4°
        Color(0xFF71A500), // h=110°
        Color(0xFF979C00), // h=88.6°
        Color(0xFFA39900), // h=80°
        Color(0xFFAC9500), // h=72.5°
        Color(0xFFBB9000), // h=60°
        Color(0xFFCE8700), // h=45.7°
        Color(0xFFE17C00), // h=35°
        Color(0xFFFF632F), // h=20°
        Color(0xFFFF5F68), // h=10°
        Color(0xFFFF5C7F), // h=2.9°
        Color(0xFFFF598E), // h=357.5°
        Color(0xFFFF41DF), // h=320°
    )

internal val hsluvZoneSelection =
    listOf(
        listOf(0),
        listOf(0, 22),
        listOf(0, 11, 22),
        listOf(0, 7, 15, 22),
        listOf(0, 5, 11, 17, 22),
        listOf(0, 4, 9, 13, 18, 22),
        listOf(0, 3, 7, 11, 15, 19, 22),
        listOf(0, 2, 6, 10, 12, 16, 20, 22),
        listOf(0, 1, 5, 8, 11, 14, 17, 21, 22),
    )

// The seven- and five-zone rows by name, for the grade bands and the palette previews.
internal val hsluvPowerColors = listOf(0, 3, 7, 11, 15, 19, 22).map { hsluvZoneColors[it] }
internal val hsluvHrColors = listOf(0, 5, 11, 17, 22).map { hsluvZoneColors[it] }

// Readable palettes: HSLuv-corrected to |Lc| ≥ 45 against the datafield
// background. Dark variants target #000000 (night mode); Light variants
// target #FFFFFF (day mode). Pre-computed via scripts/apca_hsluv.py.
// HR palettes are index subsets of their power palette.
internal val karooZoneColorsReadableDark =
    listOf(
        Color(0xFF2998F5), // blue, was #2386D9
        Color(0xFF60EEB2), // mint green
        Color(0xFF00B988), // green
        Color(0xFFFFF500), // yellow
        Color(0xFFFDC84C), // amber
        Color(0xFFFB8C65), // salmon
        Color(0xFFFE5D2C), // orange, was #FE581F
        Color(0xFFFE5A5A), // red, was #D60404
        Color(0xFFFF26E3), // purple, was #B700A2
    )
internal val karooPowerColorsReadableDark =
    listOf(1, 2, 3, 5, 6, 7, 8).map { karooZoneColorsReadableDark[it] }
internal val karooHrColorsReadableDark =
    listOf(1, 2, 3, 5, 7).map { karooZoneColorsReadableDark[it] }

internal val barberfishZoneColorsReadableDark =
    listOf(
        Color(0xFF269AEB), // blue, was #1A74B3
        Color(0xFF359FCC), // azure, was #3298C4
        Color(0xFF5CC066), // flat green
        Color(0xFFB2D40F), // yellow-green
        Color(0xFFF5E313), // yellow
        Color(0xFFEC990C), // orange
        Color(0xFFF26A08), // red-orange, was #EA6607
        Color(0xFFFE5A5B), // red, was #D7040A
        Color(0xFFC06FFE), // purple, was #7404A8
    )
internal val barberfishPowerColorsReadableDark =
    listOf(2, 3, 4, 5, 6, 7, 8).map { barberfishZoneColorsReadableDark[it] }
internal val barberfishHrColorsReadableDark =
    listOf(0, 1, 2, 3, 5).map { barberfishPowerColorsReadableDark[it] }

internal val wahooZoneColorsReadableDark =
    listOf(
        Color(0xFFB3B3B3), // grey
        Color(0xFF47A0B6), // teal, was #307080
        Color(0xFF5FDFFF), // cyan
        Color(0xFF4ECD00), // green
        Color(0xFFFFC500), // yellow
        Color(0xFFFB8B04), // orange
        Color(0xFFFF5959), // red, was #DD0000
    )
internal val wahooPowerColorsReadableDark = wahooZoneColorsReadableDark.take(7)
internal val wahooHrColorsReadableDark =
    listOf(0, 2, 3, 4, 6).map { wahooZoneColorsReadableDark[it] }
internal val wahooLegacyPowerColorsReadableDark =
    listOf(
        Color(0xFFE6E6E8), // Zone 1 – Recovery Miles    (grey)
        Color(0xFF7692E1), // Zone 2 – Foundation Miles  (navy), was #213665
        Color(0xFF479CD3), // Zone 3 – Endurance Miles   (blue), was #4394C9
        Color(0xFF6ED65D), // Zone 4 – Tempo             (green)
        Color(0xFFF9EB4D), // Zone 5 – Steady State      (yellow)
        Color(0xFFEC6F2E), // Zone 6 – Climbing Repeats  (orange), was #E96D2D
        Color(0xFFF6635D), // Zone 7 – Power Intervals   (red), was #E43226
    )
internal val wahooLegacyHrColorsReadableDark =
    listOf(0, 1, 3, 5, 6).map { wahooLegacyPowerColorsReadableDark[it] }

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
internal val intervalsHrColorsReadableDark = intervalsPowerColorsReadableDark.take(5)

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
internal val zwiftHrColorsReadableDark =
    listOf(1, 2, 3, 4, 5).map { zwiftPowerColorsReadableDark[it] }

internal val karooZoneColorsReadableLight =
    listOf(
        Color(0xFF2386D9), // blue
        Color(0xFF4BBE8E), // mint green, was #60EEB2
        Color(0xFF00B988), // green
        Color(0xFFB7AF00), // yellow, was #FFF500
        Color(0xFFD4A426), // amber, was #FDC84C
        Color(0xFFFB8C65), // salmon
        Color(0xFFFE581F), // orange
        Color(0xFFD60404), // red
        Color(0xFFB700A2), // purple
    )
internal val karooPowerColorsReadableLight =
    listOf(1, 2, 3, 5, 6, 7, 8).map { karooZoneColorsReadableLight[it] }
internal val karooHrColorsReadableLight =
    listOf(1, 2, 3, 5, 7).map { karooZoneColorsReadableLight[it] }

internal val barberfishZoneColorsReadableLight =
    listOf(
        Color(0xFF1A74B3), // blue
        Color(0xFF3298C4), // azure
        Color(0xFF5CBF66), // flat green, was #5CC066
        Color(0xFF9AB70B), // yellow-green, was #B2D40F
        Color(0xFFBCAD0C), // yellow, was #F5E313
        Color(0xFFEB990C), // orange, was #EC990C
        Color(0xFFEA6607), // red-orange
        Color(0xFFD7040A), // red
        Color(0xFF7404A8), // purple
    )
internal val barberfishPowerColorsReadableLight =
    listOf(2, 3, 4, 5, 6, 7, 8).map { barberfishZoneColorsReadableLight[it] }
internal val barberfishHrColorsReadableLight =
    listOf(0, 1, 2, 3, 5).map { barberfishPowerColorsReadableLight[it] }

internal val wahooZoneColorsReadableLight =
    listOf(
        Color(0xFFABABAB), // grey, was #B3B3B3
        Color(0xFF307080), // teal
        Color(0xFF00BADA), // cyan, was #5FDFFF
        Color(0xFF4AC200), // green, was #4ECD00
        Color(0xFFD5A400), // yellow, was #FFC500
        Color(0xFFFB8B04), // orange
        Color(0xFFDD0000), // red
    )
internal val wahooPowerColorsReadableLight = wahooZoneColorsReadableLight.take(7)
internal val wahooHrColorsReadableLight =
    listOf(0, 2, 3, 4, 6).map { wahooZoneColorsReadableLight[it] }
internal val wahooLegacyPowerColorsReadableLight =
    listOf(
        Color(0xFFABABB2), // Zone 1 – Recovery Miles    (grey), was #E6E6E8
        Color(0xFF213665), // Zone 2 – Foundation Miles  (navy)
        Color(0xFF4394C9), // Zone 3 – Endurance Miles   (blue)
        Color(0xFF62BF52), // Zone 4 – Tempo             (green), was #6ED65D
        Color(0xFFB9AE37), // Zone 5 – Steady State      (yellow), was #F9EB4D
        Color(0xFFE96D2D), // Zone 6 – Climbing Repeats  (orange)
        Color(0xFFE43226), // Zone 7 – Power Intervals   (red)
    )
internal val wahooLegacyHrColorsReadableLight =
    listOf(0, 1, 3, 5, 6).map { wahooLegacyPowerColorsReadableLight[it] }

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
internal val intervalsHrColorsReadableLight = intervalsPowerColorsReadableLight.take(5)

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
internal val zwiftHrColorsReadableLight =
    listOf(1, 2, 3, 4, 5).map { zwiftPowerColorsReadableLight[it] }

// The palette's colors, low to high. When readable = true, isNightMode picks between the
// dark-bg-corrected (#000000) and light-bg-corrected (#FFFFFF) variant of the palette.
// readable = false ignores isNightMode and returns the original fill palette — BACKGROUND mode
// renders this color as the cell fill and lets bestTextOnBackground handle text contrast on top.
private fun zonePaletteColors(
    palette: ZonePalette,
    readable: Boolean,
    isNightMode: Boolean,
): List<Color> {
    val (fill, dark, light) =
        when (palette) {
            ZonePalette.KAROO ->
                Triple(karooZoneColors, karooZoneColorsReadableDark, karooZoneColorsReadableLight)
            ZonePalette.BARBERFISH ->
                Triple(
                    barberfishZoneColors,
                    barberfishZoneColorsReadableDark,
                    barberfishZoneColorsReadableLight,
                )
            ZonePalette.WAHOO_GEN3 ->
                Triple(wahooZoneColors, wahooZoneColorsReadableDark, wahooZoneColorsReadableLight)
            ZonePalette.WAHOO_LEGACY ->
                Triple(
                    wahooLegacyPowerColors,
                    wahooLegacyPowerColorsReadableDark,
                    wahooLegacyPowerColorsReadableLight,
                )
            ZonePalette.INTERVALS ->
                Triple(
                    intervalsPowerColors,
                    intervalsPowerColorsReadableDark,
                    intervalsPowerColorsReadableLight,
                )
            ZonePalette.ZWIFT ->
                Triple(
                    zwiftPowerColors,
                    zwiftPowerColorsReadableDark,
                    zwiftPowerColorsReadableLight,
                )
            ZonePalette.HSLUV -> Triple(hsluvZoneColors, hsluvZoneColors, hsluvZoneColors)
        }
    return when {
        !readable -> fill
        isNightMode -> dark
        else -> light
    }
}

internal fun zoneSelection(palette: ZonePalette, isHr: Boolean): List<List<Int>> =
    when (palette) {
        ZonePalette.KAROO -> karooZoneSelection
        ZonePalette.BARBERFISH -> barberfishZoneSelection
        ZonePalette.WAHOO_GEN3 -> wahooZoneSelection
        ZonePalette.WAHOO_LEGACY -> if (isHr) wahooLegacyHrSelection else wahooLegacyPowerSelection
        ZonePalette.INTERVALS -> intervalsZoneSelection
        ZonePalette.ZWIFT -> if (isHr) zwiftHrSelection else zwiftPowerSelection
        ZonePalette.HSLUV -> hsluvZoneSelection
    }

// Each clamp warned about once per process: zoneColor runs on every render.
private val warnedClamps = ConcurrentHashMap.newKeySet<List<Any>>()

private fun warnOnce(key: List<Any>, message: () -> String) {
    if (warnedClamps.add(key)) Timber.tag(LogComponent.FIELD.key).w(message())
}

// The color of a zone in a profile with [FieldColor.Zone.total] zones. A profile with more
// zones than the Karoo allows takes the last row, and a zone past the row's end takes its top
// color. Both fallbacks are warned about: the field shows a colour the zone does not have.
fun zoneColor(
    zone: FieldColor.Zone,
    readable: Boolean = true,
    isNightMode: Boolean = true,
): Color {
    if (zone.total !in 1..MAX_ZONES) {
        warnOnce(listOf("zones", zone.palette, zone.isHr, zone.total)) {
            "zone count outside the palette zones=${zone.total} max=$MAX_ZONES hr=${zone.isHr}"
        }
    }
    val row = zoneSelection(zone.palette, zone.isHr)[zone.total.coerceIn(1, MAX_ZONES) - 1]
    if (zone.zone - 1 !in row.indices) {
        // The count, not the zone itself: the zone a heart rate is in is a heart rate reading.
        warnOnce(listOf("zone", zone.palette, zone.isHr, zone.total, row.size)) {
            "zone has no colour zones=${zone.total} colors=${row.size} hr=${zone.isHr}"
        }
    }
    return zonePaletteColors(zone.palette, readable, isNightMode)[
        row[(zone.zone - 1).coerceIn(0, row.lastIndex)]]
}

// Zone boundary math using the SDK-provided zone lists (respects the user's
// configured zones on their Karoo device, rather than hardcoded % thresholds).

fun powerZone(watts: Double, zones: List<UserProfile.Zone>): Int {
    if (zones.isEmpty()) return 1
    return zones.indexOfFirst { watts <= it.max }.let { if (it < 0) zones.size else it + 1 }
}

// Upper bound for a zone number shown by the zone fields: the profile's own zone count, or
// [default] when the profile lists no zones.
internal fun zoneLimit(zones: List<UserProfile.Zone>, default: Int): Int =
    zones.size.takeIf { it > 0 } ?: default

fun hrZone(bpm: Double, zones: List<UserProfile.Zone>): Int {
    if (zones.isEmpty()) return 1
    return zones.indexOfFirst { bpm <= it.max }.let { if (it < 0) zones.size else it + 1 }
}
