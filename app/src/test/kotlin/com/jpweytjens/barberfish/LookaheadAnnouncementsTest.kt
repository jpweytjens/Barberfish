package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.lookaheadAnnouncements
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LookaheadAnnouncementsTest {

    // Taps are placed from 10 s of virtual time on: a tap time of 0 means "no tap yet".
    private val tapAt = 10_000L

    /** Collects from [startAt] on, recording each emission with its virtual time. */
    private fun TestScope.announcements(
        taps: MutableStateFlow<Pair<Long, Int>>,
        startAt: Long,
    ): MutableList<Pair<Long, Int?>> {
        val seen = mutableListOf<Pair<Long, Int?>>()
        advanceTimeBy(startAt - testScheduler.currentTime)
        backgroundScope.launch {
            lookaheadAnnouncements(taps) { testScheduler.currentTime }
                .collect { seen += testScheduler.currentTime to it }
        }
        runCurrent()
        return seen
    }

    // advanceUntilIdle skips backgroundScope, so move virtual time past every 2 s window by hand.
    private fun TestScope.settle() {
        advanceTimeBy(5_000)
        runCurrent()
    }

    @Test
    fun `a tap shows its km for 2 s then hides`() = runTest {
        val taps = MutableStateFlow(tapAt to 10)
        val seen = announcements(taps, startAt = tapAt)
        settle()
        assertEquals(listOf(tapAt to 10, tapAt + 2_000 to null), seen)
    }

    @Test
    fun `a view starting 500 ms after a tap shows the rest`() = runTest {
        val taps = MutableStateFlow(tapAt to 10)
        val seen = announcements(taps, startAt = tapAt + 500)
        settle()
        assertEquals(listOf(tapAt + 500 to 10, tapAt + 2_000 to null), seen)
    }

    @Test
    fun `a tap older than 2 s shows nothing`() = runTest {
        val taps = MutableStateFlow(tapAt to 10)
        val seen = announcements(taps, startAt = tapAt + 2_500)
        settle()
        assertEquals(listOf<Pair<Long, Int?>>(tapAt + 2_500 to null), seen)
    }

    @Test
    fun `a second tap restarts the 2 s`() = runTest {
        val taps = MutableStateFlow(tapAt to 10)
        val seen = announcements(taps, startAt = tapAt)
        advanceTimeBy(1_000)
        taps.value = tapAt + 1_000 to 20
        settle()
        assertEquals(listOf(tapAt to 10, tapAt + 1_000 to 20, tapAt + 3_000 to null), seen)
    }

    @Test
    fun `a clock set back after a tap shows the pill no longer than 2 s`() = runTest {
        // Tapped at 10 s on the wall clock; the clock then goes back an hour (a GPS time fix)
        // before a view starts listening.
        val taps = MutableStateFlow(tapAt to 10)
        val seen = mutableListOf<Pair<Long, Int?>>()
        advanceTimeBy(tapAt)
        backgroundScope.launch {
            lookaheadAnnouncements(taps) { testScheduler.currentTime - 3_600_000 }
                .collect { seen += testScheduler.currentTime to it }
        }
        settle()
        assertEquals(listOf(tapAt to 10, tapAt + 2_000 to null), seen)
    }

    @Test
    fun `no tap yet shows nothing`() = runTest {
        val taps = MutableStateFlow(0L to 10)
        val seen = announcements(taps, startAt = tapAt)
        settle()
        assertEquals(listOf<Pair<Long, Int?>>(tapAt to null), seen)
    }
}
