package com.jpweytjens.barberfish

import android.content.res.Configuration
import com.jpweytjens.barberfish.log.LogComponent
import com.jpweytjens.barberfish.log.karooContext
import com.jpweytjens.barberfish.log.karooContexts
import com.jpweytjens.barberfish.log.logKarooContext
import io.hammerhead.karooext.models.ActiveRideProfile
import io.hammerhead.karooext.models.RideProfile
import io.hammerhead.karooext.models.RideState
import io.hammerhead.karooext.models.UserProfile
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import timber.log.Timber

/** The Karoo settings and state the debug log records, and only when they change. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KarooContextTest {
    private class Captured : Timber.Tree() {
        val lines = mutableListOf<Pair<String?, String>>()

        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            lines += tag to message
        }
    }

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

    @Test
    fun a_line_per_change_and_none_for_a_repeat() = runTest {
        val captured = Captured()
        Timber.plant(captured)
        val users = MutableStateFlow(user)
        val profiles = MutableStateFlow(profile)
        val rideStates = MutableStateFlow<RideState>(RideState.Idle)
        val configurations = MutableStateFlow(configuration(Locale.UK))
        val job =
            launch(UnconfinedTestDispatcher(testScheduler)) {
                logKarooContext(karooContexts(users, profiles, rideStates, configurations))
            }
        assertEquals(1, captured.lines.size)
        rideStates.value = RideState.Recording
        assertEquals(2, captured.lines.size)
        // The same settings sent again, as the Karoo does on every reconnect.
        users.value = user.copy()
        configurations.value = configuration(Locale.UK)
        assertEquals(2, captured.lines.size)
        configurations.value = configuration(Locale.UK, night = true)
        assertEquals(3, captured.lines.size)
        assertTrue(captured.lines.all { it.first == LogComponent.KAROO.key })
        job.cancel()
    }
}
