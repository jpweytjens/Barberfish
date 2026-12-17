package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.extension.ZoneColorMode
import com.jpweytjens.barberfish.extension.ZoneConfig
import io.hammerhead.karooext.models.UserProfile

data class FieldState(
    val primary: String,
    val label: String = "",
    val color: FieldColor,
    val iconRes: Int? = null,
    val secondaryIconRes: Int? = null,
    // Optional second value row, rendered stacked below `primary` (Remaining effort).
    val secondary: String? = null,
    val colorMode: ZoneColorMode = ZoneColorMode.TEXT,
    // false drops the icon's teal "connected" tint to the theme foreground. Native gates
    // the ride-clock fields' icon green on the ride having started; everything else is
    // stream-driven and stays true.
    val liveIcon: Boolean = true,
    // true only for the "No sensor" state: the source sensor is not paired at all. The HUD
    // drops such a slot's column. Searching and idle states keep theirs.
    val noSensor: Boolean = false,
    // The wind field's arrow: degrees clockwise from up, up being the rider's direction of
    // travel (0 tailwind, 180 headwind). Null for every other field and for calm.
    val windArrowDeg: Float? = null,
    // The Wind HUD slot with Show speed: the ride speed drawn above the wind number. Null
    // otherwise.
    val speedRow: String? = null,
) {
    companion object {
        fun searching(label: String = "", iconRes: Int? = null) =
            FieldState("Searching…", label, FieldColor.StreamState, iconRes = iconRes)

        fun notAvailable(label: String = "", iconRes: Int? = null) =
            FieldState("Not available", label, FieldColor.StreamState, iconRes = iconRes)

        fun idle(label: String = "", iconRes: Int? = null) =
            FieldState("No data", label, FieldColor.StreamState, iconRes = iconRes)

        fun noLapsYet(label: String = "", iconRes: Int? = null) =
            FieldState("No laps yet", label, FieldColor.StreamState, iconRes = iconRes)

        // Each replaces the generic "Not available" where the field knows why
        // its data is absent, matching the native fields' vocabulary.
        fun noSensor(label: String = "", iconRes: Int? = null) =
            FieldState(
                "No sensor",
                label,
                FieldColor.StreamState,
                iconRes = iconRes,
                noSensor = true,
            )

        fun noRoute(label: String = "", iconRes: Int? = null) =
            FieldState("No route", label, FieldColor.StreamState, iconRes = iconRes)

        fun offRoute(label: String = "", iconRes: Int? = null) =
            FieldState("Off route", label, FieldColor.StreamState, iconRes = iconRes)

        fun noGps(label: String = "", iconRes: Int? = null) =
            FieldState("No GPS signal", label, FieldColor.StreamState, iconRes = iconRes)

        fun needs30sPower(label: String = "", iconRes: Int? = null) =
            FieldState("Needs 30s power data", label, FieldColor.StreamState, iconRes = iconRes)
    }
}

sealed interface FieldColor {

    data object Default : FieldColor

    // zone: 1-based zone number, total: number of zones in the rider's profile.
    // The palette variant (readable for TEXT mode, brand for BACKGROUND mode) is
    // decided at render time in toColorConfig, not stored here.
    data class Zone(
        val zone: Int,
        val total: Int,
        val palette: ZonePalette,
        val isHr: Boolean,
    ) : FieldColor

    // factor: -1.0 (fully red) to 0.0 (neutral, at threshold) to +1.0 (fully green) — RdYlGn map.
    // The neutral at factor=0 is mode-aware (see thresholdColorConfig in FieldColors.kt):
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

    data object Muted : FieldColor // reserved — #7D7D7D grey

    data object StreamState :
        FieldColor // SDK non-Streaming state — white ibm-plex-sans-condensed in stream_state_tv

    // percent: grade as a percentage (e.g. 5.0 = 5%). Coloring based on gradient palette.
    data class Grade(val percent: Double, val palette: GradePalette) : FieldColor
}

fun zoneFieldColor(
    zone: Int,
    colorMode: ZoneColorMode,
    profile: UserProfile,
    zones: ZoneConfig,
    isHr: Boolean,
): FieldColor =
    if (colorMode == ZoneColorMode.NONE) FieldColor.Default
    else
        FieldColor.Zone(
            zone,
            if (isHr) zoneLimit(profile.heartRateZones, DEFAULT_HR_ZONES)
            else zoneLimit(profile.powerZones, DEFAULT_POWER_ZONES),
            if (isHr) zones.hrPalette else zones.powerPalette,
            isHr = isHr,
        )
