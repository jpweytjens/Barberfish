package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.map.gradeChevronDrawable
import org.junit.Assert.assertEquals
import org.junit.Test

class ChevronDrawablesTest {

    @Test
    fun hsluv_takes_the_karoo_yellow() {
        assertEquals(
            gradeChevronDrawable(GradePalette.KAROO),
            gradeChevronDrawable(GradePalette.HSLUV),
        )
    }
}
