package com.jpweytjens.barberfish

import android.graphics.Bitmap
import android.graphics.Color
import com.jpweytjens.barberfish.datatype.shared.ASCENT_MARKER
import com.jpweytjens.barberfish.datatype.shared.WIDEST_DISTANCE
import com.jpweytjens.barberfish.datatype.shared.formatDistance
import com.jpweytjens.barberfish.datatype.shared.renderTwoRowValueBitmap
import com.jpweytjens.barberfish.datatype.shared.valuePaint
import fi.nikosavola.karooext.testing.FakeKarooSystem
import io.hammerhead.karooext.models.ViewConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val HEIGHT_PX = 68
private const val CELL_PX = 224f

/** Where the two icons of a stacked field land, read from its drawn pixels. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TwoRowIconColumnTest {

    private fun icon(color: Int) =
        Bitmap.createBitmap(HEIGHT_PX, HEIGHT_PX, Bitmap.Config.ARGB_8888).apply {
            eraseColor(color)
        }

    private fun render(
        distance: String,
        climb: String,
        cellPx: Float = CELL_PX,
        alignment: ViewConfig.Alignment = ViewConfig.Alignment.RIGHT,
        columnText: String = WIDEST_DISTANCE,
    ) =
        renderTwoRowValueBitmap(
            row1 = distance,
            row2 = ASCENT_MARKER + climb,
            bitmapHeightPx = HEIGHT_PX,
            cellWidthPx = cellPx,
            color = Color.GREEN,
            alignment = alignment,
            row1Icon = icon(Color.RED),
            row2Icon = icon(Color.BLUE),
            columnText = columnText,
        )

    private fun Bitmap.columnsOf(color: Int) =
        (0 until width).filter { x -> (0 until height).any { y -> getPixel(x, y) == color } }

    private fun Bitmap.rowsOf(color: Int) =
        (0 until height).filter { y -> (0 until width).any { x -> getPixel(x, y) == color } }

    private fun Bitmap.iconLefts() = columnsOf(Color.RED).first() to columnsOf(Color.BLUE).first()

    @Test
    fun the_icons_line_up_and_stay_put_as_the_numbers_get_shorter() {
        val rides = listOf("142.1" to "2450", "42.13" to "1240", "3.70" to "21", "0.04" to "0")
        for (alignment in ViewConfig.Alignment.entries) {
            val lefts = rides.map { (d, c) -> render(d, c, alignment = alignment).iconLefts() }
            for ((route, arrow) in lefts) assertEquals("$alignment", route, arrow)
            assertEquals("$alignment $lefts", 1, lefts.toSet().size)
        }
    }

    @Test
    fun a_wider_number_moves_both_icons() {
        val (usual, _) = render("142.1", "2450").iconLefts()
        val (route, arrow) = render("142.1", "118000").iconLefts()
        assertEquals(route, arrow)
        assertTrue("$route is not left of $usual", route < usual)
    }

    @Test
    fun the_column_never_shrinks_the_numbers() {
        // Wide enough for 3.70 with its icon, too narrow for the whole column.
        val bare = render("3.70", "21", cellPx = 110f, columnText = "")
        val column = render("3.70", "21", cellPx = 110f)
        assertEquals(bare.rowsOf(Color.GREEN), column.rowsOf(Color.GREEN))
        assertEquals(bare.columnsOf(Color.GREEN), column.columnsOf(Color.GREEN))
        assertEquals(column.iconLefts().first, column.iconLefts().second)
        assertEquals(0, column.iconLefts().first)
    }

    @Test
    fun no_distance_is_wider_than_the_widest_distance() {
        val paint = valuePaint(44f)
        val room = paint.measureText(WIDEST_DISTANCE)
        for (km in listOf(0.0, 3.7, 42.13, 88.88, 142.13, 888.88, 1234.5)) {
            val text = formatDistance(km * 1000, FakeKarooSystem.metricProfile())
            assertTrue("$text is wider", paint.measureText(text) <= room)
        }
    }
}
