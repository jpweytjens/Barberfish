package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.extension.ZoneColorMode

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
