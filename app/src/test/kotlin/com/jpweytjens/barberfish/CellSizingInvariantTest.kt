package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.CellSizing
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the invariant that `valueBitmapHeightDp` for every named CellSizing is large enough to hold
 * the cap height of digits rendered at `valueFontSizeBase`.
 *
 * `renderValueBitmap` (ValueBitmap.kt) draws text with the baseline near the bottom of a bitmap
 * sized `valueBitmapHeightDp * density`. The visible cap height of digits at font size
 * `valueFontSizeBase * density` is ~`0.74 * valueFontSizeBase * density` (see
 * `valueBitmapHeightPx`). If `valueBitmapHeightDp < 0.74 * valueFontSizeBase`, the top of the digit
 * caps is clipped before reaching the RemoteViews layout.
 */
class CellSizingInvariantTest {

    private fun assertFits(name: String, sizing: CellSizing) {
        val required = (0.74f * sizing.valueFontSizeBase).toInt()
        assertTrue(
            "$name: valueBitmapHeightDp=${sizing.valueBitmapHeightDp} must be >= $required " +
                "(0.74 * valueFontSizeBase=${sizing.valueFontSizeBase}) to fit the digit cap height",
            sizing.valueBitmapHeightDp >= required,
        )
    }

    @Test
    fun standard_bitmap_fits_value_font() {
        assertFits("STANDARD", CellSizing.STANDARD)
    }

    @Test
    fun hud_three_bitmap_fits_value_font() {
        assertFits("HUD_THREE", CellSizing.HUD_THREE)
    }

    @Test
    fun hud_four_bitmap_fits_value_font() {
        assertFits("HUD_FOUR", CellSizing.HUD_FOUR)
    }
}
