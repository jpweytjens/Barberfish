package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.shared.GradeMapLog
import com.jpweytjens.barberfish.log.LogComponent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import timber.log.Timber

/** The grade map's lines in the debug log: written on a change, not on every redraw. */
class GradeMapLogTest {
    private class Captured : Timber.Tree() {
        val lines = mutableListOf<String>()

        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (tag == LogComponent.GRADEMAP.key) lines += message
        }
    }

    private val captured = Captured()
    private val log = GradeMapLog()

    @Before fun plant() = Timber.plant(captured)

    @After fun uproot() = Timber.uproot(captured)

    @Test
    fun progress_is_written_once_per_kilometre() {
        for (m in 10..2_500 step 10) log.progress(m.toDouble())
        assertEquals(listOf("progress=10m", "progress=1000m", "progress=2000m"), captured.lines)
    }

    @Test
    fun progress_is_written_when_a_new_route_starts_over() {
        log.progress(5_200.0)
        log.progress(10.0)
        assertEquals(listOf("progress=5200m", "progress=10m"), captured.lines)
    }

    @Test
    fun draw_is_written_when_a_count_changes_with_the_progress_it_changed_at() {
        log.draw(progressM = 10.0, pieces = 210, ofPieces = 214, batches = 2, hiddenVisits = 3)
        log.draw(progressM = 20.0, pieces = 210, ofPieces = 214, batches = 2, hiddenVisits = 3)
        log.draw(progressM = 30.0, pieces = 208, ofPieces = 214, batches = 2, hiddenVisits = 4)
        assertEquals(
            listOf(
                "draw 210/214 pieces in 2 batches, hidden visits=3 progress=10m",
                "draw 208/214 pieces in 2 batches, hidden visits=4 progress=30m",
            ),
            captured.lines,
        )
    }

    @Test
    fun sent_is_written_only_when_slow() {
        log.sent(effects = 412, tookMs = 99)
        log.sent(effects = 412, tookMs = 100)
        assertEquals(listOf("slow send: 412 effects in 100 ms"), captured.lines)
    }
}
