package com.jpweytjens.barberfish.datatype.shared

import io.hammerhead.karooext.models.UserProfile
import kotlin.math.roundToLong

private const val MS_TO_MPH = 2.237
private const val MS_TO_KMH = 3.6
private const val METERS_PER_MILE = 1609.344
private const val METERS_PER_KM = 1000.0
private const val METERS_TO_FEET = 3.28084
private const val KMH_TO_MPH = 0.621371

// NaN and the infinities pass through: roundToLong rejects NaN, and neither has a rounded form.
private fun roundToHundredths(value: Double): Double =
    if (value.isFinite()) (value * 100.0).roundToLong() / 100.0 else value

private fun roundToTenths(value: Double): Double =
    if (value.isFinite()) (value * 10.0).roundToLong() / 10.0 else value

/** One distance unit in metres, by the rider's unit system: a mile or a kilometre. */
fun distanceUnitM(profile: UserProfile): Double =
    when (profile.preferredUnit.distance) {
        UserProfile.PreferredUnit.UnitType.IMPERIAL -> METERS_PER_MILE
        else -> METERS_PER_KM
    }

// The SDK provides UpdateNumericConfig(formatDataTypeId) to auto-format standard
// numeric fields, but custom Glance views render themselves, so we convert manually.
// SDK has no .speed sub-property on PreferredUnit; .distance drives the system choice.
enum class UnitConversion {
    NONE,
    TIME,
    SPEED,
    DISTANCE,
    ELEVATION;

    // For conversions that don't vary by unit system (TIME, NONE)
    fun apply(raw: Double): Double =
        when (this) {
            NONE -> raw
            TIME -> raw / 1000.0
            else -> error("$this requires a UserProfile")
        }

    fun apply(raw: Double, profile: UserProfile): Double =
        when (this) {
            NONE -> raw
            TIME -> raw / 1000.0
            SPEED ->
                when (profile.preferredUnit.distance) { // m/s → km/h or mph
                    UserProfile.PreferredUnit.UnitType.IMPERIAL -> raw * MS_TO_MPH
                    else -> raw * MS_TO_KMH
                }
            DISTANCE ->
                when (profile.preferredUnit.distance) { // m → km or mi
                    UserProfile.PreferredUnit.UnitType.IMPERIAL -> raw / METERS_PER_MILE
                    else -> raw / METERS_PER_KM
                }
            ELEVATION ->
                when (profile.preferredUnit.elevation) { // m → m or ft
                    UserProfile.PreferredUnit.UnitType.IMPERIAL -> raw * METERS_TO_FEET
                    else -> raw
                }
        }

    /**
     * Convert a stored metric display value to the user's display units (km/h → mph, km → mi). A
     * speed comes back at one decimal on either unit system, the precision the speed fields show,
     * so a speed threshold is the same number wherever it is read.
     */
    fun toDisplay(metricValue: Double, profile: UserProfile): Double =
        when (this) {
            SPEED ->
                roundToTenths(
                    when (profile.preferredUnit.distance) {
                        UserProfile.PreferredUnit.UnitType.IMPERIAL -> metricValue * KMH_TO_MPH
                        else -> metricValue
                    }
                )
            DISTANCE ->
                when (profile.preferredUnit.distance) {
                    UserProfile.PreferredUnit.UnitType.IMPERIAL ->
                        roundToHundredths(metricValue * KMH_TO_MPH)
                    else -> metricValue
                }
            else -> metricValue
        }

    /**
     * Convert a user-entered display value back to metric (mph → km/h, mi → km). A speed counts to
     * one decimal: further typed digits are rounded away before converting.
     */
    fun fromDisplay(displayValue: Double, profile: UserProfile): Double =
        when (this) {
            SPEED -> {
                val entered = roundToTenths(displayValue)
                when (profile.preferredUnit.distance) {
                    UserProfile.PreferredUnit.UnitType.IMPERIAL ->
                        roundToHundredths(entered / KMH_TO_MPH)
                    else -> entered
                }
            }
            DISTANCE ->
                when (profile.preferredUnit.distance) {
                    UserProfile.PreferredUnit.UnitType.IMPERIAL ->
                        roundToHundredths(displayValue / KMH_TO_MPH)
                    else -> displayValue
                }
            else -> displayValue
        }

    fun unit(profile: UserProfile): String =
        when (this) {
            NONE -> ""
            TIME -> "s"
            SPEED ->
                if (profile.preferredUnit.distance == UserProfile.PreferredUnit.UnitType.IMPERIAL)
                    "mph"
                else "km/h"
            DISTANCE ->
                if (profile.preferredUnit.distance == UserProfile.PreferredUnit.UnitType.IMPERIAL)
                    "mi"
                else "km"
            ELEVATION ->
                if (profile.preferredUnit.elevation == UserProfile.PreferredUnit.UnitType.IMPERIAL)
                    "ft"
                else "m"
        }
}
