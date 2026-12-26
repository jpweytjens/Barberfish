package com.jpweytjens.barberfish.datatype.shared

import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.extension.ZoneConfig
import io.hammerhead.karooext.models.UserProfile

// The zone counts most profiles have. They stand in where no profile is at hand: the palette
// previews, and the zone fields when the profile lists no zones.
internal const val DEFAULT_POWER_ZONES = 7
internal const val DEFAULT_HR_ZONES = 5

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

/** The color of a field that shows a zone, from the rider's zone count and chosen palette. */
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
