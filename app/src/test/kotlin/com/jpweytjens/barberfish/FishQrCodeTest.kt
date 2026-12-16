package com.jpweytjens.barberfish

import androidx.compose.ui.graphics.Color
import com.jpweytjens.barberfish.screens.fishColor
import com.jpweytjens.barberfish.screens.fishQrCode
import com.jpweytjens.barberfish.screens.moduleColor
import io.nayuki.qrcodegen.QrCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FishQrCodeTest {
    private val longest = fishQrCode("http://255.255.255.255:8089/abc123")

    @Test
    fun `the longest address gets the same size and error correction as the shortest`() {
        for (qr in listOf(longest, fishQrCode("http://10.0.0.2:8080/abc123"))) {
            assertEquals(37, qr.size)
            assertEquals(QrCode.Ecc.HIGH, qr.errorCorrectionLevel)
        }
    }

    @Test
    fun `the fish leaves the patterns a scanner locates the code by alone`() {
        val size = longest.size
        val near = 0..8
        val far = size - 8 until size
        val alignment = size - 9..size - 5
        val whole = 0 until size
        val reserved =
            listOf(
                near to near,
                far to near,
                near to far,
                alignment to alignment,
                6..6 to whole,
                whole to 6..6,
            )
        for ((columns, rows) in reserved) for (x in columns) for (y in rows) {
            assertNull("fish covers ($x, $y)", fishColor(x, y, size))
        }
    }

    @Test
    fun `modules outside the fish and its outline are the code's own`() {
        for (y in 0 until longest.size) for (x in 0 until longest.size) {
            if (fishColor(x, y, longest.size) == null) {
                val expected = if (longest.getModule(x, y)) Color.Black else Color.White
                assertEquals(expected, longest.moduleColor(x, y))
            }
        }
    }

    @Test
    fun `fish and outline cover few enough modules to leave room for glare`() {
        val size = longest.size
        val covered = (0 until size * size).count { fishColor(it % size, it / size, size) != null }
        // The count the scan tests were run with.
        assertEquals(115, covered)
    }
}
