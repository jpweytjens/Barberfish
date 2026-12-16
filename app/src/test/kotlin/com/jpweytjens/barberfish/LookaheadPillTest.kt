package com.jpweytjens.barberfish

import android.content.Context
import android.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.datatype.shared.BarberfishYellow
import com.jpweytjens.barberfish.datatype.shared.KAROO_DESTINATION_PURPLE
import com.jpweytjens.barberfish.datatype.shared.KAROO_REJOIN_RED
import com.jpweytjens.barberfish.datatype.shared.LookaheadPillSpec
import com.jpweytjens.barberfish.datatype.shared.lookaheadPillBitmap
import com.jpweytjens.barberfish.datatype.shared.lookaheadText
import com.jpweytjens.barberfish.datatype.shared.pillContentColor
import fi.nikosavola.karooext.testing.FakeKarooSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LookaheadPillTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `the text is the lookahead as chosen, in the rider's unit`() {
        assertEquals("2 km", lookaheadText(2, FakeKarooSystem.metricProfile()))
        assertEquals("2 mi", lookaheadText(2, FakeKarooSystem.imperialProfile()))
        assertEquals("20 mi", lookaheadText(20, FakeKarooSystem.imperialProfile()))
    }

    @Test
    fun `text is white on red and black on yellow and purple`() {
        assertEquals(Color.WHITE, pillContentColor(KAROO_REJOIN_RED.toArgb()))
        assertEquals(Color.BLACK, pillContentColor(BarberfishYellow.toArgb()))
        assertEquals(Color.BLACK, pillContentColor(KAROO_DESTINATION_PURPLE.toArgb()))
    }

    @Test
    fun `the pill is filled with the dot colour and fits the 66 px strip`() {
        val spec = LookaheadPillSpec("10 km", KAROO_DESTINATION_PURPLE.toArgb(), density = 1.875f)
        val bmp = lookaheadPillBitmap(context, spec)
        assertTrue("height ${bmp.height}", bmp.height in 20..40)
        // Inside the right end cap, past the text: pure fill.
        assertEquals(
            KAROO_DESTINATION_PURPLE.toArgb(),
            bmp.getPixel(bmp.width - 4, bmp.height / 2),
        )
        assertSame(bmp, lookaheadPillBitmap(context, spec))
    }
}
