package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.log.LogFile
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** The two-file log: current fills to its cap, then becomes previous. */
class LogFileTest {
    @get:Rule val folder = TemporaryFolder()

    private fun dir() = File(folder.root, "log")

    private fun read(name: String) = File(dir(), name).takeIf { it.exists() }?.readText()

    @Test
    fun appends_lines_to_current() {
        val log = LogFile(dir())
        log.append("a")
        log.append("b")
        assertEquals("a\nb\n", read(LogFile.CURRENT))
        assertEquals(null, read(LogFile.PREVIOUS))
    }

    @Test
    fun rolls_over_at_cap() {
        val log = LogFile(dir(), capBytes = 10)
        log.append("aaaa")
        log.append("bbbb")
        log.append("cccc")
        assertEquals("aaaa\nbbbb\n", read(LogFile.PREVIOUS))
        assertEquals("cccc\n", read(LogFile.CURRENT))
    }

    @Test
    fun burst_past_cap_keeps_whole_lines() {
        val log = LogFile(dir(), capBytes = 64)
        val lines = (0 until 100).map { "line-%02d".format(it) }
        lines.forEach(log::append)
        assertEquals(setOf(LogFile.CURRENT, LogFile.PREVIOUS), dir().list()?.toSet())
        val joined = String(log.joined()).lines().filter { it.isNotEmpty() }
        assertEquals(lines.takeLast(joined.size), joined)
        assertTrue(File(dir(), LogFile.CURRENT).length() <= 64)
        assertTrue(File(dir(), LogFile.PREVIOUS).length() <= 64)
    }

    @Test
    fun joined_without_previous_is_current_only() {
        val log = LogFile(dir())
        log.append("only")
        assertEquals("only\n", String(log.joined()))
    }

    @Test
    fun joined_is_empty_when_nothing_written() {
        val log = LogFile(dir())
        assertEquals(0L, log.size())
        assertTrue(log.joined().isEmpty())
    }

    @Test
    fun delete_removes_both_files() {
        val log = LogFile(dir(), capBytes = 10)
        listOf("aaaa", "bbbb", "cccc").forEach(log::append)
        log.delete()
        assertFalse(File(dir(), LogFile.CURRENT).exists())
        assertFalse(File(dir(), LogFile.PREVIOUS).exists())
        assertEquals(0L, log.size())
    }
}
