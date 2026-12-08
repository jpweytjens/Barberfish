package com.jpweytjens.barberfish

import android.util.Log
import com.jpweytjens.barberfish.log.FileTree
import com.jpweytjens.barberfish.log.LogComponent
import com.jpweytjens.barberfish.log.LogFile
import com.jpweytjens.barberfish.log.parseLogfmt
import com.jpweytjens.barberfish.log.reachesFile
import java.io.File
import java.time.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import timber.log.Timber

/** Which lines reach the debug log, and how they are written. */
class FileTreeTest {
    @get:Rule val folder = TemporaryFolder()

    private fun tree(debugBuild: Boolean): Pair<FileTree, LogFile> {
        val file = LogFile(File(folder.root, "log"))
        val tree =
            FileTree(file, debugBuild, pid = 7, clock = { LocalDateTime.of(2026, 12, 8, 12, 0) })
        Timber.plant(tree)
        return tree to file
    }

    private fun text(file: LogFile) = String(file.joined())

    @After fun uproot() = Timber.uprootAll()

    @Test
    fun release_keeps_only_tagged_debug_and_up() {
        assertTrue(reachesFile("grademap", Log.DEBUG, debugBuild = false))
        assertFalse(reachesFile("grademap", Log.VERBOSE, debugBuild = false))
        assertFalse(reachesFile(null, Log.ERROR, debugBuild = false))
        assertFalse(reachesFile("somethingelse", Log.ERROR, debugBuild = false))
    }

    @Test
    fun debug_keeps_everything() {
        assertTrue(reachesFile(null, Log.VERBOSE, debugBuild = true))
        assertTrue(reachesFile("somethingelse", Log.VERBOSE, debugBuild = true))
    }

    @Test
    fun disabled_tree_writes_nothing() {
        val (tree, file) = tree(debugBuild = true)
        Timber.tag("grademap").d("x")
        tree.flush()
        assertEquals(0L, file.size())
    }

    @Test
    fun tagged_line_is_written_with_its_component() {
        val (tree, file) = tree(debugBuild = false)
        tree.enabled = true
        Timber.tag("grademap").d("drawn")
        tree.flush()
        assertEquals(
            "time=2026-12-08T12:00:00.000 level=debug component=grademap pid=7 message=drawn\n",
            text(file),
        )
    }

    @Test
    fun untagged_line_in_release_build_is_dropped() {
        val (tree, file) = tree(debugBuild = false)
        tree.enabled = true
        Timber.e("x")
        tree.flush()
        assertEquals(0L, file.size())
    }

    @Test
    fun untagged_line_in_debug_build_is_other() {
        val (tree, file) = tree(debugBuild = true)
        tree.enabled = true
        Timber.d("x")
        tree.flush()
        assertTrue(text(file).contains("component=other"))
    }

    @Test
    fun coordinates_scrubbed_before_writing() {
        val (tree, file) = tree(debugBuild = false)
        tree.enabled = true
        Timber.tag("grademap").d("loc=50.84567,3.61234")
        tree.flush()
        assertFalse(text(file).contains("50.84567"))
        assertTrue(text(file).contains("[coordinates removed]"))
    }

    @Test
    fun exception_is_written_once_in_its_own_key() {
        val (tree, file) = tree(debugBuild = false)
        tree.enabled = true
        Timber.tag("app").w(IllegalStateException("boom"), "failed")
        tree.flush()
        val line = text(file)
        assertTrue(line.contains("message=failed exception="))
        assertEquals(1, Regex("IllegalStateException: boom").findAll(line).count())
    }

    @Test
    fun coordinates_split_by_a_newline_or_tab_are_scrubbed() {
        val (tree, file) = tree(debugBuild = false)
        tree.enabled = true
        Timber.tag("grademap").d("from\n50.84567\n3.61234")
        Timber.tag("grademap").d("lat\tlng\n50.84567\t3.61234")
        tree.flush()
        assertFalse(text(file).contains("50.84567"))
    }

    @Test
    fun a_scrubbed_bare_pair_stays_one_value() {
        val (tree, file) = tree(debugBuild = false)
        tree.enabled = true
        Timber.tag("grademap").d("50.84567,3.61234")
        tree.flush()
        assertEquals("[coordinates removed]", parseLogfmt(text(file).trim())["message"])
    }

    @Test
    fun header_survives_two_rollovers() {
        val file = LogFile(File(folder.root, "log"), capBytes = 1024)
        val tree = FileTree(file, debugBuild = false, pid = 7)
        tree.enabled = true
        tree.writeHeader(LogComponent.APP, Log.INFO, "debug log started: test")
        tree.writeHeader(LogComponent.CONFIG, Log.INFO, "{\"settings\":1}")
        repeat(200) { tree.write(LogComponent.GRADEMAP, Log.DEBUG, "line $it") }
        tree.flush()
        val joined = String(file.joined())
        assertTrue(joined.contains("debug log started: test"))
        assertTrue(joined.contains("settings"))
        val top = parseLogfmt(joined.lines().first())
        assertEquals("debug log started: test", top["message"])
        assertEquals("true", top["repeat"])
    }

    @Test
    fun read_waits_for_queued_writes() {
        val (tree, _) = tree(debugBuild = false)
        tree.enabled = true
        repeat(2000) { tree.write(LogComponent.GRADEMAP, Log.DEBUG, "line $it") }
        assertTrue(String(tree.read()).contains("message=\"line 1999\""))
    }

    @Test
    fun clear_forgets_the_header() {
        val file = LogFile(File(folder.root, "log"), capBytes = 1024)
        val tree = FileTree(file, debugBuild = false, pid = 7)
        tree.enabled = true
        tree.writeHeader(LogComponent.APP, Log.INFO, "debug log started: old")
        tree.clear()
        repeat(200) { tree.write(LogComponent.GRADEMAP, Log.DEBUG, "line $it") }
        tree.flush()
        assertFalse(String(file.joined()).contains("debug log started: old"))
    }

    @Test
    fun clear_deletes_the_log() {
        val (tree, file) = tree(debugBuild = false)
        tree.enabled = true
        Timber.tag("app").i("x")
        tree.clear()
        tree.flush()
        assertEquals(0L, file.size())
    }
}
