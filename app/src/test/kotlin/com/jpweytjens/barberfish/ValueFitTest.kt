package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.formatTime
import com.jpweytjens.barberfish.datatype.hudSlotWidthPx
import com.jpweytjens.barberfish.datatype.shared.ViewSizeConfig
import com.jpweytjens.barberfish.datatype.shared.fontSizeForCell
import com.jpweytjens.barberfish.datatype.shared.toViewSizeConfig
import com.jpweytjens.barberfish.datatype.shared.valuePaint
import com.jpweytjens.barberfish.datatype.shared.withDesign
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.LabelSize
import com.jpweytjens.barberfish.extension.TimeFormat
import com.jpweytjens.barberfish.karoo.FIELD_CONFIG
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Karoo 3 screen: 480 px wide at density 1.875.
private const val SCREEN_WIDTH_PX = 480
private const val DENSITY = 1.875f

/**
 * A value sized by [fontSizeForCell] fits its cell when drawn with [valuePaint] at that size: the
 * sizing measures with the paint the value is drawn with. A sizing paint narrower than the drawing
 * paint would draw values wider than their cell.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ValueFitTest {

    // The value width of a cell, as BarberfishView takes it: a field's share of the screen, or a
    // HUD slot, less the horizontal padding on both sides.
    private fun fieldWidthPx(config: ViewSizeConfig) =
        SCREEN_WIDTH_PX * config.colSpan / 60f - 2 * (config.paddingH.value * DENSITY).toInt()

    private fun slotWidthPx(config: ViewSizeConfig, slots: Int) =
        hudSlotWidthPx(SCREEN_WIDTH_PX, slots, DENSITY) -
            2 * (config.paddingH.value * DENSITY).toInt()

    private val cells: List<Pair<ViewSizeConfig, Float>> = run {
        val oneColumn = FIELD_CONFIG.toViewSizeConfig()
        val twoColumns = ViewSizeConfig.STANDARD
        listOf(
            oneColumn to fieldWidthPx(oneColumn),
            twoColumns to fieldWidthPx(twoColumns),
            twoColumns.withDesign(DataFieldDesignConfig(labelSize = LabelSize.SMALL)) to
                fieldWidthPx(twoColumns),
            twoColumns.withDesign(DataFieldDesignConfig(labelSize = LabelSize.LARGE)) to
                fieldWidthPx(twoColumns),
            ViewSizeConfig.HUD_THREE to slotWidthPx(ViewSizeConfig.HUD_THREE, 3),
            ViewSizeConfig.HUD_FOUR to slotWidthPx(ViewSizeConfig.HUD_FOUR, 4),
        )
    }

    private val values =
        listOf("0", "9", "23.4", "-12.5%", "188", "1234", "12345.6", "23:59") +
            TimeFormat.entries.flatMap { format ->
                listOf(59L, 3_905L, 36_000L).map { formatTime(it, format) }
            }

    @Test
    fun the_paint_measures_glyph_widths() {
        val paint = valuePaint(ViewSizeConfig.STANDARD.valueFontSizeBase * DENSITY)
        val one = paint.measureText("1")
        assertTrue("'1' is ${one}px", one > 1f)
        assertTrue(paint.measureText("1234") > 3 * one)
        assertTrue(paint.measureText("8") != paint.measureText(":"))
    }

    @Test
    fun a_value_sized_for_its_cell_fits_it_as_drawn() {
        for ((config, widthPx) in cells) {
            for (value in values) {
                val (sp, _) =
                    fontSizeForCell(
                        value,
                        config.valueFontSizeBase,
                        widthPx,
                        DENSITY,
                        wrapThresholdSp = config.wrapThresholdSp,
                    )
                val drawn = valuePaint(sp * DENSITY).measureText(value)
                assertTrue(
                    "'$value' at $sp sp (base ${config.valueFontSizeBase}) is ${drawn}px, " +
                        "wider than ${widthPx}px",
                    drawn <= widthPx,
                )
            }
        }
    }
}
