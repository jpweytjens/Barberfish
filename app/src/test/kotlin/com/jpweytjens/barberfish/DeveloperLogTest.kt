package com.jpweytjens.barberfish

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.extension.ConfigSnapshot
import com.jpweytjens.barberfish.extension.streamConfigSnapshot
import com.jpweytjens.barberfish.log.DeveloperLog
import com.jpweytjens.barberfish.log.FileTree
import com.jpweytjens.barberfish.log.LogFile
import com.jpweytjens.barberfish.log.Versions
import com.jpweytjens.barberfish.log.configRecordMessage
import com.jpweytjens.barberfish.log.karooModel
import io.hammerhead.karooext.models.HardwareType
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The log's own records: start, config, and what switching it off and on does. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeveloperLogTest {
    @get:Rule val folder = TemporaryFolder()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val s0: ConfigSnapshot = runBlocking { app.streamConfigSnapshot().first() }
    private val s1 = s0.copy(activeProfileId = "p-2")

    private val file by lazy { LogFile(File(folder.root, "log")) }
    private val tree by lazy { FileTree(file, debugBuild = false, pid = 7) }
    private val log by lazy { DeveloperLog(tree, "debug log started: test") }

    private fun count(text: String): Int {
        tree.flush()
        return Regex(Regex.escape(text)).findAll(String(file.joined())).count()
    }

    @Test
    fun profile_names_never_appear_in_config_record() {
        val s = s0.copy(discoveredProfiles = mapOf("p-1" to "Gravel with Anna", "p-2" to "Commute"))
        val m = configRecordMessage(s)
        assertFalse(m.contains("Gravel with Anna"))
        assertFalse(m.contains("Commute"))
        assertTrue(m.contains("p-1") && m.contains("p-2"))
    }

    @Test
    fun header_written_on_each_enable() {
        log.onConfig(true, s0)
        log.onConfig(false, s0)
        log.onConfig(true, s0)
        assertEquals(1, count("debug log started"))
        assertEquals(1, count("component=config"))
    }

    @Test
    fun config_record_only_on_change() {
        log.onConfig(true, s0)
        log.onConfig(true, s0)
        log.onConfig(true, s1)
        assertEquals(1, count("debug log started"))
        assertEquals(2, count("component=config"))
    }

    @Test
    fun switching_off_deletes_the_log() {
        log.onConfig(true, s0)
        log.onConfig(false, s0)
        tree.flush()
        assertEquals(0L, file.size())
    }

    @Test
    fun starting_off_deletes_a_leftover_log() {
        file.append("left over from before the app was stopped")
        log.onConfig(false, s0)
        tree.flush()
        assertEquals(0L, file.size())
    }

    @Test
    fun nothing_written_while_off() {
        log.onConfig(false, s0)
        log.onConfig(false, s1)
        tree.flush()
        assertEquals(0L, file.size())
    }

    @Test
    fun the_crash_handler_needs_only_the_tree() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        var passedOn: Throwable? = null
        Thread.setDefaultUncaughtExceptionHandler { _, e -> passedOn = e }
        try {
            tree.enabled = true
            // No DeveloperLog, so no versions: a crash before they are read is still written.
            DeveloperLog.installCrashHandler(tree)
            val crash = IllegalStateException("boom")
            Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(
                Thread.currentThread(),
                crash,
            )
            assertEquals(1, count("uncaught exception"))
            assertEquals(crash, passedOn)
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(previous)
        }
    }

    @Test
    fun start_message_carries_the_utc_offset() {
        val v = Versions("4.0", 14, "stable", "1.671.2582", "12", "4.220.0", "+01:00")
        assertEquals("+01:00", Versions.fromStartMessage(v.startMessage())?.utcOffset)
    }

    @Test
    fun karoo_model_names() {
        assertEquals("K2", karooModel(HardwareType.K2))
        assertEquals("K3", karooModel(HardwareType.KAROO))
        assertEquals("unknown", karooModel(HardwareType.UNKNOWN))
    }
}
