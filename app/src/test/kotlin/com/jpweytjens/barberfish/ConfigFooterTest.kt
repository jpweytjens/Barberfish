package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.screens.footerQuip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConfigFooterTest {

    @Test
    fun `no quip before the fifth leap`() {
        (1..4).forEach { assertNull(footerQuip(it)) }
    }

    @Test
    fun `every fifth leap cycles through the quips in order`() {
        assertEquals("Barberfish clean hammerheads. This one cleans yours.", footerQuip(5))
        assertEquals("No hammerheads were harmed.", footerQuip(10))
        assertEquals("Made a long way from any sea.", footerQuip(15))
        assertEquals("Cleaning station open.", footerQuip(20))
        assertEquals(footerQuip(5), footerQuip(25))
    }

    @Test
    fun `no quip between fifths`() {
        assertNull(footerQuip(6))
        assertNull(footerQuip(0))
    }
}
