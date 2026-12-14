package com.jpweytjens.barberfish

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.jpweytjens.barberfish.datatype.shared.fieldFillArgb
import org.junit.Assert.assertEquals
import org.junit.Test

class FieldFillTest {
    @Test
    fun a_zone_background_wins_over_the_fill() {
        assertEquals(
            Color.Red.toArgb(),
            fieldFillArgb(Color.Red, isNightMode = true, opaque = true),
        )
    }

    @Test
    fun an_opaque_view_at_night_is_black() {
        assertEquals(
            android.graphics.Color.BLACK,
            fieldFillArgb(null, isNightMode = true, opaque = true),
        )
    }

    @Test
    fun an_opaque_view_by_day_is_white() {
        assertEquals(
            android.graphics.Color.WHITE,
            fieldFillArgb(null, isNightMode = false, opaque = true),
        )
    }

    @Test
    fun a_config_preview_stays_transparent() {
        assertEquals(
            android.graphics.Color.TRANSPARENT,
            fieldFillArgb(null, isNightMode = true, opaque = false),
        )
    }
}
