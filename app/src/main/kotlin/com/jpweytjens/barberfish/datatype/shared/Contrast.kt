package com.jpweytjens.barberfish.datatype.shared

import androidx.compose.ui.graphics.Color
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
