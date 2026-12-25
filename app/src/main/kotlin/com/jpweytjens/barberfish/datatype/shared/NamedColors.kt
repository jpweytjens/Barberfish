package com.jpweytjens.barberfish.datatype.shared

import androidx.compose.ui.graphics.Color

// UI grey palette (Design Guide scale: 100=lightest, 600=darkest)
internal val Grey100 = Color(0xFFF4F4F4)
internal val Grey200 = Color(0xFFDDDDDD)
internal val Grey400 = Color(0xFF979797)
internal val Grey500 = Color(0xFF7D7D7D)

// FieldColor.Muted greys, APCA-tuned against the datafield background (#000000 night,
// #FFFFFF day). MutedTextGrey is one value for both modes: |Lc| ~51 on each. MutedFillGrey
// is the BACKGROUND-mode fill; bestTextOnBackground picks white on it at ~81 Lc.
internal val MutedTextGrey = Color(0xFFA0A0A0)
internal val MutedFillGrey = Color(0xFF6E6E6E)

// Named palette colors
internal val ICON_TINT_TEAL = Color(0xFF31E09A) // native connected icon green, dark mode
internal val ICON_TINT_TEAL_DAY = Color(0xFF129A5E) // native connected icon green, light mode
internal val CLIMBER_BLUE = Color(0xFF2086d8)
internal val KAROO_REJOIN_RED = Color(0xFFfc292b)
internal val KAROO_DESTINATION_PURPLE = Color(0xFFddacfa)
internal val TextDark = Color(0xFF1B2D2D)
internal val BarberfishYellow = Color(0xFFFBE401)
internal val KAROO_ROUTE_YELLOW = Color(0xFFFFFF00) // the map's route line, measured on-device
internal val FlatGrey = Color(0xFFC4C4C4) // Barberfish neutral band; the map overlay's flat colour
internal val RerouteRed = Color(0xFFF80000) // the map's rerouting line red, measured on-device
internal val OceanBlue = Color(0xFF2A679A)
internal val BackButtonTint = Color(0xFFA0B4BE)

// RdYlGn color map (single threshold) — neutral center is mode-aware (see thresholdColorConfig)
internal val RDYLGN_RED = Color(0xFFD73027)
internal val RDYLGN_GREEN = Color(0xFF1A9850)

// Danger zone color map (min/max mode) — light amber so the whitish gradient reads clearly
internal val DANGER_ORANGE = Color(0xFFFFA726)

// Text-mode readable variants: HSLuv lightness moved until APCA |Lc| >= 45 against the
// theme background (same pipeline as the zone palettes; scripts/palettes.py
// adjust_for_readability). Colors that already pass keep the brand value: orange passes
// on dark, red and green pass on light. Fill mode keeps the brand colors everywhere —
// its overlay text is APCA-picked per cell instead.
internal val RDYLGN_RED_READABLE_DARK = Color(0xFFF5645F)
internal val RDYLGN_GREEN_READABLE_DARK = Color(0xFF1EAA5A)
internal val DANGER_ORANGE_READABLE_LIGHT = Color(0xFFED9800)

// Sparkline palette — used by ElevationSparkline rendering. Call sites pass to Paint.color
// via .toArgb() since android.graphics.Paint expects an Int, not a Compose Color.
internal val SPARKLINE_PAST_OUTLINE = Color(0xFF646464) // grey for past stroke + past POI fill
internal val SPARKLINE_PAST_CLIMB = Color(0xFF42759E) // CLIMBER_BLUE pre-blended with PAST_OUTLINE
internal val SPARKLINE_SILHOUETTE_NIGHT =
    Color(0x0FFFFFFF) // ~6% white — subtle ahead-fill in night mode
internal val SPARKLINE_SILHOUETTE_DAY =
    Color(0x0F000000) // ~6% black — subtle ahead-fill in day mode
internal val SPARKLINE_PAST_OVERLAY_NIGHT =
    Color(0x8C000000) // dims grade fills under past region (night)
internal val SPARKLINE_PAST_OVERLAY_DAY =
    Color(0xC8B4B4B4) // dims grade fills under past region (day)
internal val SPARKLINE_POI_FILL_NIGHT = Color(0xFFFFFFFF) // ahead-of-position POI fill (night)
internal val SPARKLINE_POI_FILL_DAY = Color(0xFF000000) // ahead-of-position POI fill (day)
