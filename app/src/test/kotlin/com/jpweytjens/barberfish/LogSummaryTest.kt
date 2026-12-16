package com.jpweytjens.barberfish

import android.util.Log
import com.jpweytjens.barberfish.log.START_RECORD_PREFIX
import com.jpweytjens.barberfish.log.UNKNOWN_VERSION
import com.jpweytjens.barberfish.log.Versions
import com.jpweytjens.barberfish.log.logfmtRecord
import com.jpweytjens.barberfish.log.parseLogfmt
import com.jpweytjens.barberfish.log.repeated
import com.jpweytjens.barberfish.log.summarize
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The share page's summary, read back from the log file itself. */
class LogSummaryTest {
    private fun at(minute: Int) = Instant.parse("2026-12-08T12:00:00Z").plusSeconds(60L * minute)

    private fun record(
        minute: Int,
        priority: Int,
        component: String,
        message: String,
        pid: Int = 7,
        t: Throwable? = null,
    ) = logfmtRecord(at(minute), priority, component, pid, message, t?.stackTraceToString())

    private val versions = Versions("4.0", 14, "stable", "1.671.2582", "12", "4.220.0", "+01:00")
    private val start = versions.startMessage()

    @Test
    fun parse_reads_back_what_format_writes() {
        val message =
            """a "quoted" back\slash, tab	and
newline = here"""
        val fields = parseLogfmt(record(1, Log.WARN, "grademap", message))
        assertEquals("2026-12-08T12:01:00.000Z", fields["time"])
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
    fun parse_skips_what_is_not_a_field() {
        assertEquals(mapOf("b" to "1"), parseLogfmt("word =x a\"b=c  b=1 "))
        assertEquals(mapOf("a" to "=b", "c" to ""), parseLogfmt("a==b c="))
        assertEquals(mapOf("a" to "x", "b" to "2"), parseLogfmt("a=x\"y b=2"))
    }

    @Test
    fun parse_reads_on_after_a_quote_that_never_closes() {
        assertEquals(mapOf("a" to "", "b" to "2"), parseLogfmt("a=\"cut off b=2"))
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
        assertEquals(listOf(versions), s.versions)
        assertEquals("2026-12-08T12:00:00.000Z", s.firstTime)
        assertEquals("2026-12-08T12:05:00.000Z", s.lastTime)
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
    fun repeated_header_is_not_a_start_and_not_the_first_time() {
        // After two rollovers only the repeat of the start record is left, at the top.
        val log =
            listOf(
                    repeated(record(0, Log.INFO, "app", start, pid = 1)),
                    repeated(record(0, Log.INFO, "config", "{}", pid = 1)),
                    record(30, Log.DEBUG, "grademap", "drawn", pid = 1),
                    record(31, Log.DEBUG, "grademap", "drawn", pid = 1),
                )
                .joinToString("") { it + "\n" }
        val s = summarize(log.toByteArray())
        assertEquals(listOf(versions), s.versions)
        assertEquals("2026-12-08T12:30:00.000Z", s.firstTime)
        assertEquals(0, s.starts)
        assertEquals(2, s.lines)
        assertEquals(mapOf("grademap" to 2), s.byComponent)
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
    fun an_update_lists_both_versions_oldest_first() {
        val newer = versions.copy(barberfish = "4.1", build = 15)
        val log =
            listOf(
                    record(0, Log.INFO, "app", start, pid = 1),
                    record(1, Log.DEBUG, "grademap", "drawn", pid = 1),
                    record(2, Log.INFO, "app", newer.startMessage(), pid = 2),
                    repeated(record(2, Log.INFO, "app", newer.startMessage(), pid = 2)),
                )
                .joinToString("") { it + "\n" }
        assertEquals(listOf(versions, newer), summarize(log.toByteArray()).versions)
    }

    @Test
    fun versions_read_back_from_the_start_message() {
        val odd =
            Versions("4.1-beta2", 15, "beta", "unknown", "8.1", "a \"quoted\" = value", "-03:30")
        assertEquals(odd, Versions.fromStartMessage(odd.startMessage()))
        assertEquals(null, Versions.fromStartMessage("Karoo connected: K3"))
    }

    @Test
    fun a_start_record_without_an_offset_reads_as_unknown() {
        val older = START_RECORD_PREFIX + "barberfish=4.0 build=14 channel=stable"
        assertEquals(UNKNOWN_VERSION, Versions.fromStartMessage(older)?.utcOffset)
    }

    @Test
    fun empty_log_summarises_to_nothing() {
        val s = summarize(ByteArray(0))
        assertEquals(0, s.lines)
        assertEquals(emptyList<Versions>(), s.versions)
        assertEquals(null, s.firstTime)
        assertTrue(s.latestProblems.isEmpty())
    }

    @Test
    fun a_line_that_is_not_logfmt_is_skipped() {
        val log = "garbage without fields\n" + record(1, Log.INFO, "app", "ok") + "\n"
        assertEquals(1, summarize(log.toByteArray()).lines)
    }
}
