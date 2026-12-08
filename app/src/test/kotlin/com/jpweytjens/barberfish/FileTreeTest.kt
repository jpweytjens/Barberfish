package com.jpweytjens.barberfish

import android.util.Log
import com.jpweytjens.barberfish.log.FileTree
import com.jpweytjens.barberfish.log.LogFile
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
    fun clear_deletes_the_log() {
        val (tree, file) = tree(debugBuild = false)
        tree.enabled = true
        Timber.tag("app").i("x")
        tree.clear()
        tree.flush()
        assertEquals(0L, file.size())
    }
}
