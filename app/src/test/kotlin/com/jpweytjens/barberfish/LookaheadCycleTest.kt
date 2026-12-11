package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.extension.LOOKAHEAD_KM_OPTIONS
import com.jpweytjens.barberfish.extension.nextLookahead
import org.junit.Assert.assertEquals
import org.junit.Test

class LookaheadCycleTest {

    @Test
    fun tapping_visits_every_option_in_order_and_wraps() {
        val visited =
            generateSequence(LOOKAHEAD_KM_OPTIONS.first(), ::nextLookahead)
                .take(LOOKAHEAD_KM_OPTIONS.size + 1)
                .toList()
        assertEquals(LOOKAHEAD_KM_OPTIONS + LOOKAHEAD_KM_OPTIONS.first(), visited)
    }

    @Test
    fun a_stored_value_that_is_not_an_option_restarts_at_the_first() {
        assertEquals(LOOKAHEAD_KM_OPTIONS.first(), nextLookahead(7))
    }
}
