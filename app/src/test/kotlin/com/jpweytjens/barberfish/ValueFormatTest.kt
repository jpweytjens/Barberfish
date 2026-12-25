package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.HUD_DISTANCE_MAX_CHARS
import com.jpweytjens.barberfish.datatype.shared.formatDistance
import com.jpweytjens.barberfish.datatype.shared.formatElevation
import com.jpweytjens.barberfish.datatype.shared.formatFixed
import io.hammerhead.karooext.models.UserProfile
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class ValueFormatTest {
    private fun profile(unit: UserProfile.PreferredUnit.UnitType) =
        UserProfile(
            weight = 70f,
            preferredUnit =
                UserProfile.PreferredUnit(
                    distance = unit,
                    elevation = unit,
                    temperature = unit,
                    weight = unit,
                ),
            maxHr = 190,
            restingHr = 60,
            heartRateZones = emptyList(),
            ftp = 250,
            powerZones = emptyList(),
        )

    private val metric = profile(UserProfile.PreferredUnit.UnitType.METRIC)
    private val imperial = profile(UserProfile.PreferredUnit.UnitType.IMPERIAL)

    @Test
    fun a_distance_has_two_decimals_cut_to_five_characters() {
        val expected =
            mapOf(
                0.0 to "0.00",
                40.0 to "0.04",
                420.0 to "0.42",
                3_700.0 to "3.70",
                42_130.0 to "42.13",
                99_999.0 to "100.0",
                142_190.0 to "142.1", // cut, not rounded to 142.2
                1_234_560.0 to "1234", // no point left at the end
            )
        for ((meters, text) in expected) assertEquals(text, formatDistance(meters, metric))
    }

    @Test
    fun a_distance_in_miles_follows_the_same_rule() {
        assertEquals("0.02", formatDistance(40.0, imperial))
        assertEquals("26.18", formatDistance(42_130.0, imperial))
        assertEquals("124.2", formatDistance(200_000.0, imperial))
    }

    @Test
    fun a_hud_distance_is_cut_to_four_characters() {
        val expected =
            mapOf(40.0 to "0.04", 3_700.0 to "3.70", 42_190.0 to "42.1", 142_190.0 to "142")
        for ((meters, text) in expected) {
            assertEquals(text, formatDistance(meters, metric, HUD_DISTANCE_MAX_CHARS))
        }
    }

    @Test fun a_distance_past_the_end_is_zero() = assertEquals("0.00", formatDistance(-3.0, metric))

    @Test
    fun an_elevation_is_whole() {
        assertEquals("540", formatElevation(539.6, metric))
        assertEquals("1772", formatElevation(540.0, imperial))
    }

    @Test fun one_decimal() = assertEquals("47.2", formatFixed(47.234, 1))

    @Test fun zero_decimals_rounds() = assertEquals("540", formatFixed(539.6, 0))

    @Test fun zero_decimals_truncates_toward_round() = assertEquals("12", formatFixed(12.4, 0))

    @Test fun negative_clamped_to_zero() = assertEquals("0.0", formatFixed(-3.0, 1))

    @Test fun exact_zero() = assertEquals("0", formatFixed(0.0, 0))

    @Test
    fun decimal_point_under_a_comma_locale() {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            assertEquals("47.2", formatFixed(47.234, 1))
        } finally {
            Locale.setDefault(default)
        }
    }
}
