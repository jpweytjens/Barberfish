package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.VIEW_UPDATE_INTERVAL_MS
import com.jpweytjens.barberfish.datatype.shared.throttleLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The SDK drops a view update that comes within 900 ms of the one before, so a field must space its
 * updates without losing the last one: a drop followed by a steady state leaves it stale.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ThrottleLatestTest {

    /** [inputs] as (time in ms, value) pairs, emitted at those times. */
    private fun timed(vararg inputs: Pair<Long, String>): Flow<String> = flow {
        var now = 0L
        for ((at, value) in inputs) {
            delay(at - now)
            now = at
            emit(value)
        }
    }

    private suspend fun TestScope.sent(inputs: Flow<String>): List<Pair<Long, String>> =
        inputs.throttleLatest(VIEW_UPDATE_INTERVAL_MS).map { currentTime to it }.toList()

    @Test
    fun the_first_state_goes_out_at_once() = runTest {
        assertEquals(listOf(0L to "Searching…"), sent(timed(0L to "Searching…")))
    }

    @Test
    fun a_burst_ends_on_its_last_state() = runTest {
        // The ride screen opening: searching, then the first values in quick succession.
        val burst = timed(0L to "Searching…", 100L to "6.5", 200L to "6.6", 300L to "6.7")

        assertEquals(listOf(0L to "Searching…", 1000L to "6.7"), sent(burst))
    }

    @Test
    fun states_already_a_second_apart_pass_without_delay() = runTest {
        val spaced = timed(0L to "a", 1500L to "b", 3000L to "c")

        assertEquals(listOf(0L to "a", 1500L to "b", 3000L to "c"), sent(spaced))
    }

    @Test
    fun no_two_updates_come_closer_than_the_interval() = runTest {
        // A power field updating every 300 ms for six seconds.
        val fast = timed(*(0 until 20).map { it * 300L to "$it" }.toTypedArray())

        val out = sent(fast)

        val gaps = out.zipWithNext { a, b -> b.first - a.first }
        assertTrue("$gaps", gaps.all { it >= VIEW_UPDATE_INTERVAL_MS })
        assertEquals("19", out.last().second)
    }
}
