package com.jpweytjens.barberfish.color

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.jpweytjens.barberfish.extension.ZoneConfig
import kotlin.math.sqrt

sealed interface FieldColor {

    data object Default : FieldColor

    // zone: 1-based zone number, total: number of zones in the rider's profile.
    // The palette, and its variant (tuned for TEXT mode, as designed for BACKGROUND mode), are
    // decided at render time in toColorConfig, not stored here.
    data class Zone(
        val zone: Int,
        val total: Int,
        val isHr: Boolean,
    ) : FieldColor

    // factor: -1.0 (fully red) to 0.0 (neutral, at threshold) to +1.0 (fully green) — RdYlGn map.
    // The neutral at factor=0 is mode-aware (see thresholdColorConfig):
    // text mode blends into the default text color; background mode blends into the cell.
    data class Threshold(val factor: Float) : FieldColor

    // outsideFactor: 0→1, how far outside a boundary (0 = at/inside boundary, 1 = far outside)
    // borderProximity: 0→1, how close to a boundary from inside (0 = center/far-safe, 1 = at edge)
    // hasSafeZone: if true (both min+max set), inside colors green; if false (one-sided), white
    data class DangerZone(
        val outsideFactor: Float,
        val borderProximity: Float,
        val hasSafeZone: Boolean,
    ) : FieldColor

    data object Error : FieldColor // null value in a live stream — #FF5252 red in field_value

    data object Muted : FieldColor // last known value, or old data — #7D7D7D grey

    data object StreamState :
        FieldColor // SDK non-Streaming state — white ibm-plex-sans-condensed in stream_state_tv

    // percent: grade as a percentage (e.g. 5.0 = 5%). The grade palette is applied at render time.
    data class Grade(val percent: Double) : FieldColor
}

private val ERROR_RED = Color(0xFFFF5252)

// sqrt curve pushes color out quickly: at 10% of range, ~31% saturation; at 1%, ~10%
// Text neutral matches the default text color so "at threshold" looks like a default cell.
private fun thresholdTextColor(factor: Float, isNightMode: Boolean): Color {
    val neutral = if (isNightMode) Color.White else Color.Black
    val green = if (isNightMode) RDYLGN_GREEN_TEXT_ON_DARK else RDYLGN_GREEN
    val red = if (isNightMode) RDYLGN_RED_TEXT_ON_DARK else RDYLGN_RED
    return if (factor >= 0f) lerp(neutral, green, sqrt(factor))
    else lerp(neutral, red, sqrt(-factor))
}

// Background neutral matches the Karoo cell color so "at threshold" blends into neighbors.
private fun thresholdBackgroundColor(factor: Float, isNightMode: Boolean): Color {
    val neutral = if (isNightMode) Color.Black else Color.White
    return if (factor >= 0f) lerp(neutral, RDYLGN_GREEN, sqrt(factor))
    else lerp(neutral, RDYLGN_RED, sqrt(-factor))
}

private fun thresholdColorConfig(
    factor: Float,
    colorMode: ZoneColorMode,
    isNightMode: Boolean,
    liveIcon: Boolean = true,
): ColorConfig {
    val defaultText = if (isNightMode) Color.White else Color.Black
    val liveTint =
        if (!liveIcon) defaultText else if (isNightMode) ICON_TINT_TEAL else ICON_TINT_TEAL_DAY
    return when (colorMode) {
        ZoneColorMode.BACKGROUND -> {
            val bg = thresholdBackgroundColor(factor, isNightMode)
            val onBgText = bestTextOnBackground(bg)
            ColorConfig(
                valueText = onBgText,
                headerText = onBgText,
                iconTint = onBgText,
                background = bg,
            )
        }
        ZoneColorMode.TEXT ->
            ColorConfig(
                valueText = thresholdTextColor(factor, isNightMode),
                headerText = defaultText,
                iconTint = liveTint,
                background = null,
            )
        ZoneColorMode.NONE ->
            ColorConfig(
                valueText = defaultText,
                headerText = defaultText,
                iconTint = liveTint,
                background = null,
            )
    }
}

// outsideFactor > 0: ORANGE → RED (outside boundary)
// outsideFactor == 0, hasSafeZone: GREEN → ORANGE (inside, approaching boundary)
// outsideFactor == 0, !hasSafeZone: WHITE → ORANGE (one-sided safe zone)
// sqrt applied throughout for perceptual uniformity
private fun dangerZoneColor(
    outsideFactor: Float,
    borderProximity: Float,
    hasSafeZone: Boolean,
): Color =
    when {
        outsideFactor > 0f -> lerp(DANGER_ORANGE, RDYLGN_RED, sqrt(outsideFactor))
        hasSafeZone -> lerp(RDYLGN_GREEN, DANGER_ORANGE, sqrt(borderProximity))
        else -> lerp(Color.White, DANGER_ORANGE, sqrt(borderProximity))
    }

// Text-mode variant of dangerZoneColor with endpoints tuned per theme. The one-sided
// neutral follows the theme text color (white on dark, black on light) — a fixed White
// start would be invisible as text on the day background.
private fun dangerZoneTextColor(
    outsideFactor: Float,
    borderProximity: Float,
    hasSafeZone: Boolean,
    isNightMode: Boolean,
): Color {
    val red = if (isNightMode) RDYLGN_RED_TEXT_ON_DARK else RDYLGN_RED
    val green = if (isNightMode) RDYLGN_GREEN_TEXT_ON_DARK else RDYLGN_GREEN
    val orange = if (isNightMode) DANGER_ORANGE else DANGER_ORANGE_TEXT_ON_LIGHT
    val neutral = if (isNightMode) Color.White else Color.Black
    return when {
        outsideFactor > 0f -> lerp(orange, red, sqrt(outsideFactor))
        hasSafeZone -> lerp(green, orange, sqrt(borderProximity))
        else -> lerp(neutral, orange, sqrt(borderProximity))
    }
}

internal fun gradeColor(
    percent: Double,
    palette: GradePalette,
    forText: Boolean = true,
    isNightMode: Boolean = true,
): Color? {
    if (percent < gradeFloor(palette, forText, isNightMode)) return null
    return gradeBands(palette, forText, isNightMode)
        .firstOrNull {
            (it.lo == null || percent >= it.lo) && (it.hi == null || percent < it.hi)
        }
        ?.color
}

data class ColorConfig(
    val valueText: Color,
    val headerText: Color,
    val iconTint: Color,
    val background: Color?, // null = transparent cell
)

// Error never fills the cell — colored text is enough. Muted fills MutedFillGrey in
// BACKGROUND mode (only reached when colorMode == BACKGROUND, see toColorConfig).
// FieldColor.Threshold is handled separately in toColorConfig (mode-aware neutral).
// Fills use the brand palette; the APCA picker in toColorConfig handles text contrast.
internal fun FieldColor.toBackgroundColor(palettes: ZoneConfig): Color? =
    when (this) {
        is FieldColor.Default,
        is FieldColor.Error,
        is FieldColor.StreamState,
        is FieldColor.Threshold -> null
        is FieldColor.Muted -> MutedFillGrey
        is FieldColor.DangerZone -> dangerZoneColor(outsideFactor, borderProximity, hasSafeZone)
        is FieldColor.Zone -> zoneColor(this, palettes.zonePalette(isHr), forText = false)
        is FieldColor.Grade -> gradeColor(percent, palettes.gradePalette, forText = false)
    }

// Text mode draws the palette color directly on the datafield bg, so use
// the HSLuv-corrected variant — the text-on-dark one on #000000 in night mode,
// the text-on-light one on #FFFFFF in day mode.
internal fun FieldColor.toColor(isNightMode: Boolean, palettes: ZoneConfig): Color? =
    when (this) {
        is FieldColor.Default -> null
        is FieldColor.Error -> ERROR_RED
        is FieldColor.Muted -> MutedTextGrey
        is FieldColor.StreamState -> null
        is FieldColor.Threshold -> null
        is FieldColor.DangerZone ->
            dangerZoneTextColor(outsideFactor, borderProximity, hasSafeZone, isNightMode)
        is FieldColor.Zone ->
            zoneColor(this, palettes.zonePalette(isHr), forText = true, isNightMode = isNightMode)
        is FieldColor.Grade ->
            gradeColor(percent, palettes.gradePalette, forText = true, isNightMode = isNightMode)
    }

private fun ZoneConfig.zonePalette(isHr: Boolean): ZonePalette =
    if (isHr) hrPalette else powerPalette

internal fun FieldColor.toColorConfig(
    colorMode: ZoneColorMode,
    isNightMode: Boolean,
    liveIcon: Boolean = true,
    palettes: ZoneConfig = ZoneConfig(),
): ColorConfig {
    if (this is FieldColor.Threshold)
        return thresholdColorConfig(factor, colorMode, isNightMode, liveIcon)
    val defaultText = if (isNightMode) Color.White else Color.Black
    val bg = if (colorMode == ZoneColorMode.BACKGROUND) toBackgroundColor(palettes) else null
    // On a colored fill, pick whichever of white/black gives higher APCA contrast.
    val onBgText: Color? = bg?.let { bestTextOnBackground(it) }
    val valueColor: Color =
        when {
            // Error always uses its own text color regardless of colorMode.
            // Muted uses grey text in TEXT/NONE, but in BACKGROUND it fills the cell
            // (bg != null) so it falls through to the APCA-picked onBgText below.
            // StreamState goes to stream_state_tv; valueText set to theme default.
            this is FieldColor.Error -> toColor(isNightMode, palettes) ?: defaultText
            this is FieldColor.Muted && bg == null -> toColor(isNightMode, palettes) ?: defaultText
            this is FieldColor.StreamState -> defaultText
            colorMode == ZoneColorMode.TEXT -> toColor(isNightMode, palettes) ?: defaultText
            onBgText != null -> onBgText
            else -> defaultText
        }
    return ColorConfig(
        valueText = valueColor,
        headerText = onBgText ?: defaultText,
        iconTint =
            when {
                this is FieldColor.StreamState -> defaultText
                onBgText != null -> onBgText
                !liveIcon -> defaultText
                else -> if (isNightMode) ICON_TINT_TEAL else ICON_TINT_TEAL_DAY
            },
        background = bg,
    )
}

/**
 * The background of a field's root: its zone [background] when it has one, else, for an [opaque]
 * view, the page background (black at night, white by day). The Karoo draws its own text under a
 * non-graphical field, and only an opaque view hides it. Config-screen previews stay transparent.
 */
internal fun fieldFillArgb(background: Color?, isNightMode: Boolean, opaque: Boolean): Int =
    when {
        background != null -> background.toArgb()
        !opaque -> Color.Transparent.toArgb()
        isNightMode -> Color.Black.toArgb()
        else -> Color.White.toArgb()
    }
