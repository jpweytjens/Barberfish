package com.jpweytjens.barberfish

import android.util.Log
import com.jpweytjens.barberfish.log.logfmtRecord
import com.jpweytjens.barberfish.log.parseLogfmt
import com.jpweytjens.barberfish.log.startRecordMessage
import com.jpweytjens.barberfish.log.summarize
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The share page's summary, read back from the log file itself. */
class LogSummaryTest {
    private fun at(minute: Int) = LocalDateTime.of(2026, 12, 8, 12, minute)

    private fun record(
        minute: Int,
        priority: Int,
        component: String,
        message: String,
        pid: Int = 7,
        t: Throwable? = null,
    ) = logfmtRecord(at(minute), priority, component, pid, message, t?.stackTraceToString())

    private val start = startRecordMessage("4.0", 14, false, "12", "4.220.0")

    @Test
    fun parse_reads_back_what_format_writes() {
        val message =
            """a "quoted" back\slash, tab	and
newline = here"""
        val fields = parseLogfmt(record(1, Log.WARN, "grademap", message))
        assertEquals("2026-12-08T12:01:00.000", fields["time"])
        assertEquals("warn", fields["level"])
        assertEquals("grademap", fields["component"])
        assertEquals("7", fields["pid"])
        assertEquals(message, fields["message"])
    }

    @Test
    fun parse_reads_back_an_exception() {
        val e = IllegalStateException("boom")
        val fields = parseLogfmt(record(1, Log.ERROR, "app", "failed", t = e))
        assertEquals(e.stackTraceToString(), fields["exception"])
    }

    @Test
    fun summary_counts_starts_levels_and_components() {
        val log =
            listOf(
                    record(0, Log.INFO, "app", start, pid = 1),
                    record(1, Log.INFO, "config", "{}", pid = 1),
                    record(2, Log.DEBUG, "grademap", "drawn", pid = 1),
                    record(3, Log.WARN, "grademap", "could not grade", pid = 1),
                    record(4, Log.INFO, "app", start, pid = 2),
                    record(5, Log.ERROR, "app", "uncaught exception", pid = 2),
                )
                .joinToString("") { it + "\n" }
        val s = summarize(log.toByteArray())
        assertEquals("Barberfish 4.0 (14) stable, Android 12, rideapp 4.220.0", s.start)
        assertEquals("2026-12-08T12:00:00.000", s.firstTime)
        assertEquals("2026-12-08T12:05:00.000", s.lastTime)
        assertEquals(6, s.lines)
        assertEquals(2, s.starts)
        assertEquals(1, s.warnings)
        assertEquals(1, s.errors)
        assertEquals(mapOf("app" to 3, "config" to 1, "grademap" to 2), s.byComponent)
        assertEquals(
            listOf("uncaught exception", "could not grade"),
            s.latestProblems.map { it.message },
        )
    }

    @Test
    fun a_start_record_repeated_by_rollover_counts_once() {
        val startLine = record(0, Log.INFO, "app", start, pid = 1)
        val log = listOf(startLine, record(1, Log.DEBUG, "grademap", "x"), startLine)
        assertEquals(1, summarize(log.joinToString("") { it + "\n" }.toByteArray()).starts)
    }

    @Test
    fun latest_problems_keep_the_five_newest() {
        val log = (0 until 8).joinToString("") { record(it, Log.WARN, "app", "w$it") + "\n" }
        assertEquals(
            listOf("w7", "w6", "w5", "w4", "w3"),
            summarize(log.toByteArray()).latestProblems.map { it.message },
        )
    }

    @Test
    fun empty_log_summarises_to_nothing() {
        val s = summarize(ByteArray(0))
        assertEquals(0, s.lines)
        assertEquals(null, s.start)
        assertEquals(null, s.firstTime)
        assertTrue(s.latestProblems.isEmpty())
    }

    @Test
    fun a_line_that_is_not_logfmt_is_skipped() {
        val log = "garbage without fields\n" + record(1, Log.INFO, "app", "ok") + "\n"
        assertEquals(1, summarize(log.toByteArray()).lines)
    }
}
