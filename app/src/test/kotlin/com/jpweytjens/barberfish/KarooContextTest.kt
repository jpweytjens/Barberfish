package com.jpweytjens.barberfish

import android.app.Application
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.extension.streamConfigSnapshot
import com.jpweytjens.barberfish.log.DeveloperLog
import com.jpweytjens.barberfish.log.FileTree
import com.jpweytjens.barberfish.log.LogComponent
import com.jpweytjens.barberfish.log.LogFile
import com.jpweytjens.barberfish.log.karooContext
import com.jpweytjens.barberfish.log.karooContexts
import com.jpweytjens.barberfish.log.logKarooContext
import io.hammerhead.karooext.models.ActiveRideProfile
import io.hammerhead.karooext.models.RideProfile
import io.hammerhead.karooext.models.RideState
import io.hammerhead.karooext.models.UserProfile
import java.io.File
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import timber.log.Timber

/** The Karoo settings and state the debug log records, and only when they change. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KarooContextTest {
    @get:Rule val folder = TemporaryFolder()

    @After fun uproot() = Timber.uprootAll()

    private val metric =
        UserProfile.PreferredUnit(
            UserProfile.PreferredUnit.UnitType.METRIC,
            UserProfile.PreferredUnit.UnitType.METRIC,
            UserProfile.PreferredUnit.UnitType.METRIC,
            UserProfile.PreferredUnit.UnitType.METRIC,
        )

    // Every private number distinct, so an assertion that it is absent means something.
    private val user =
        UserProfile(
            weight = 81.3f,
            preferredUnit = metric,
            maxHr = 191,
            restingHr = 48,
            heartRateZones = (0 until 7).map { UserProfile.Zone(100 + it * 11, 143 + it * 11) },
            ftp = 287,
            powerZones = (0 until 5).map { UserProfile.Zone(it * 60, 157 + it * 60) },
        )

    private val profile =
        ActiveRideProfile(
            RideProfile(
                id = "p-1",
                name = "Gravel with Anna",
                pages = emptyList(),
                indoor = false,
                defaultActivityType = "",
                routingPreference = "",
            )
        )

    private fun configuration(locale: Locale, night: Boolean = false) =
        Configuration().apply {
            setLocale(locale)
            uiMode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        }

    @Test
    fun message_counts_zones_and_leaves_out_the_riders_numbers() {
        val m = karooContext(user, profile, RideState.Idle, configuration(Locale.UK)).message()
        assertTrue(m, m.contains("hr_zones=7"))
        assertTrue(m, m.contains("power_zones=5"))
        assertTrue(m, m.contains("profile=p-1"))
        assertTrue(m, m.contains("units=metric"))
        for (private in listOf("81.3", "287", "143", "157", "191", "48", "Gravel with Anna")) {
            assertFalse("$private in $m", m.contains(private))
        }
    }

    @Test
    fun spanish_writes_a_decimal_comma() {
        val m =
            karooContext(
                    user,
                    profile,
                    RideState.Idle,
                    configuration(Locale.forLanguageTag("es-ES")),
                )
                .message()
        assertTrue(m, m.contains("locale=es-ES"))
        assertTrue(m, m.contains("decimal=,"))
    }

    @Test
    fun night_and_ride_state_are_named() {
        val m =
            karooContext(
                    user,
                    profile,
                    RideState.Paused(auto = true),
                    configuration(Locale.UK, true),
                )
                .message()
        assertTrue(m, m.contains("night=true"))
        assertTrue(m, m.contains("ride_state=auto_paused"))
    }

    private fun tree(capBytes: Long = 1L shl 20): Pair<FileTree, LogFile> {
        val file = LogFile(File(folder.root, "log"), capBytes)
        return FileTree(file, debugBuild = false, pid = 7) to file
    }

    private fun contextLines(file: LogFile): List<String> =
        String(file.joined()).lines().filter { "component=karoo" in it }

    @Test
    fun a_line_per_change_and_none_for_a_repeat() = runTest {
        val (tree, file) = tree()
        tree.enabled = true
        val users = MutableStateFlow(user)
        val profiles = MutableStateFlow(profile)
        val rideStates = MutableStateFlow<RideState>(RideState.Idle)
        val configurations = MutableStateFlow(configuration(Locale.UK))
        val job =
            launch(UnconfinedTestDispatcher(testScheduler)) {
                logKarooContext(karooContexts(users, profiles, rideStates, configurations), tree)
            }
        rideStates.value = RideState.Recording
        // The same settings sent again, as the Karoo does on every reconnect.
        users.value = user.copy()
        configurations.value = configuration(Locale.UK)
        configurations.value = configuration(Locale.UK, night = true)
        tree.flush()
        val lines = contextLines(file)
        assertEquals(3, lines.size)
        assertTrue(lines[1], "ride_state=recording" in lines[1])
        assertTrue(lines[2], "night=true" in lines[2])
        job.cancel()
    }

    @Test
    fun a_context_sent_before_the_log_is_on_is_written_once_it_is() = runTest {
        val (tree, file) = tree()
        val contexts =
            MutableStateFlow(karooContext(user, profile, RideState.Idle, configuration(Locale.UK)))
        val job =
            launch(UnconfinedTestDispatcher(testScheduler)) { logKarooContext(contexts, tree) }
        tree.enabled = true
        tree.flush()
        assertEquals(1, contextLines(file).size)
        job.cancel()
    }

    @Test
    fun every_file_of_the_log_opens_with_the_karoo_context() = runTest {
        val (tree, file) = tree(capBytes = 2_000)
        tree.enabled = true
        Timber.plant(tree)
        val contexts =
            MutableStateFlow(karooContext(user, profile, RideState.Idle, configuration(Locale.UK)))
        val job =
            launch(UnconfinedTestDispatcher(testScheduler)) { logKarooContext(contexts, tree) }
        // Enough grade map lines to roll the log over several times, pushing the first file out.
        repeat(200) { Timber.tag(LogComponent.GRADEMAP.key).d("progress=${it * 10}m") }
        tree.flush()
        val first = String(file.joined()).lines().first { it.isNotBlank() }
        assertTrue(first, "component=karoo" in first)
        job.cancel()
    }

    @Test
    fun switching_the_log_on_writes_the_start_record_before_the_karoo_context() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val snapshot = runBlocking { app.streamConfigSnapshot().first() }
        val (tree, file) = tree()
        // The context is ready before the log is on, as it is on the Karoo once connected.
        val contexts =
            MutableStateFlow(karooContext(user, profile, RideState.Idle, configuration(Locale.UK)))
        val job =
            launch(UnconfinedTestDispatcher(testScheduler)) { logKarooContext(contexts, tree) }
        DeveloperLog(tree, "debug log started: test").onConfig(true, snapshot)
        tree.flush()
        val first = String(file.joined()).lines().first { it.isNotBlank() }
        assertTrue(first, "debug log started" in first)
        assertEquals(1, contextLines(file).size)
        job.cancel()
    }
}
