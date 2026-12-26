package com.jpweytjens.barberfish.karoo

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.datatype.BarberfishDataType
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.HUDState
import com.jpweytjens.barberfish.datatype.shared.slots
import com.jpweytjens.barberfish.datatype.shared.visibleColumns
import com.jpweytjens.barberfish.datatype.typeId
import com.jpweytjens.barberfish.extension.HUDConfig
import com.jpweytjens.barberfish.extension.HUDScope
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.MaxHRFieldConfig
import com.jpweytjens.barberfish.extension.barberfishDataTypes
import com.jpweytjens.barberfish.extension.saveMaxHRFieldConfig
import com.jpweytjens.barberfish.extension.updateHUDConfig
import fi.nikosavola.karooext.testing.FakeKarooSystem
import fi.nikosavola.karooext.testing.robolectric.FakeKarooRule
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.RideState
import io.hammerhead.karooext.models.StreamState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * What a field shows once the sensor behind it is out of reach: a total keeps its last number in
 * grey until the ride or lap it belongs to is over, a live value does not.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HeldTotalsTest {
    @get:Rule val karoo = FakeKarooRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val karooSystem = KarooSystemService(app)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /** A stream of the Karoo, and the number in it that a field shows. */
    private class Source(val typeId: String, val fieldId: String)

    private val maxHr = Source(DataType.Type.MAX_HR, DataType.Field.MAX_HR)
    private val lapPower = Source(DataType.Type.POWER_LAP, DataType.Field.AVERAGE_POWER)
    private val heartRate = Source(DataType.Type.HEART_RATE, DataType.Field.HEART_RATE)

    private val totals =
        mapOf(
            HUDSlotField.MaxHR to maxHr,
            HUDSlotField.AvgHR to Source(DataType.Type.AVERAGE_HR, DataType.Field.AVG_HR),
            HUDSlotField.LapAvgHR to Source(DataType.Type.AVERAGE_LAP_HR, DataType.Field.AVG_HR),
            HUDSlotField.MaxPower to Source(DataType.Type.MAX_POWER, DataType.Field.MAX_POWER),
            HUDSlotField.AvgPower to
                Source(DataType.Type.AVERAGE_POWER, DataType.Field.AVERAGE_POWER),
            HUDSlotField.NP to
                Source(DataType.Type.NORMALIZED_POWER, DataType.Field.NORMALIZED_POWER),
            HUDSlotField.LapPower to lapPower,
        )

    @Before
    fun connect() {
        clearBarberfishSettings(app)
        karoo.system.setUserProfile(FakeKarooSystem.metricProfile())
        karoo.system.setRideState(RideState.Recording)
        karoo.startBarberfish()
        karooSystem.connect()
        lap(5)
    }

    @After
    fun disconnect() {
        scope.cancel()
        karooSystem.disconnect()
    }

    private fun Source.sends(value: Double) =
        karoo.system.setDataPoint(dataPoint(typeId, fieldId to value))

    private fun Source.turns(state: StreamState) = karoo.system.setStreamState(typeId, state)

    private fun lap(number: Int) =
        karoo.system.setDataPoint(
            dataPoint(DataType.Type.LAP_NUMBER, DataType.Field.LAP_NUMBER to number.toDouble())
        )

    /** An open view: its newest state, until it is closed. */
    private inner class Open<T>(states: Flow<T>) {
        private val latest = MutableStateFlow<T?>(null)
        private val job: Job = scope.launch { states.collect { latest.value = it } }

        fun close() = runBlocking { job.cancelAndJoin() }

        /**
         * Waits for [read] to give [expected]. The assertion names what differs if it never does.
         */
        fun <R> awaitShows(expected: R, read: (T) -> R) {
            runCatching { karoo.awaitTrue { latest.value?.let(read) == expected } }
            assertEquals(expected, latest.value?.let(read))
        }
    }

    private fun open(field: HUDSlotField): Open<FieldState> =
        Open(
            barberfishDataTypes(karooSystem)
                .filterIsInstance<BarberfishDataType<*>>()
                .single { it.typeId == field.typeId }
                .liveFlow(app)
        )

    private fun openHud(vararg fields: HUDSlotField): Open<HUDState> {
        val (left, middle, right) = fields.map { HUDSlotConfig(it) }
        runBlocking {
            app.updateHUDConfig(HUDScope.Shared) {
                HUDConfig(slots = HUDSlots(3, left, middle, right, right))
            }
        }
        val hud = barberfishDataTypes(karooSystem).filterIsInstance<HUDField>().first()
        return Open(hud.liveFlow(app))
    }

    private fun Open<FieldState>.awaitLive(text: String) =
        awaitShows(text to false) { it.primary to (it.color == FieldColor.Muted) }

    private fun Open<FieldState>.awaitGrey(text: String) =
        awaitShows(text to FieldColor.Muted) { it.primary to it.color }

    private fun Open<FieldState>.awaitText(text: String) =
        awaitShows(text to FieldColor.StreamState) { it.primary to it.color }

    @Test
    fun every_total_keeps_its_last_number_in_grey_and_comes_back_live() {
        for ((field, source) in totals) {
            source.sends(172.0)
            val view = open(field)
            view.awaitLive("172")

            for (state in
                listOf(StreamState.Searching, StreamState.NotAvailable, StreamState.Idle)) {
                source.turns(state)
                view.awaitGrey("172")
            }
            source.sends(173.0)
            view.awaitLive("173")
            view.close()
        }
    }

    @Test
    fun a_total_with_nothing_to_keep_says_why() {
        for ((field, source) in totals) {
            source.turns(StreamState.Searching)
            val view = open(field)
            view.awaitText("Searching…")
            source.turns(StreamState.NotAvailable)
            view.awaitText("No sensor")
            view.close()
        }
    }

    @Test
    fun a_live_value_is_not_kept() {
        heartRate.sends(142.0)
        val view = open(HUDSlotField.HR)
        view.awaitLive("142")
        heartRate.turns(StreamState.Searching)
        view.awaitText("Searching…")
    }

    @Test
    fun a_hud_drops_the_live_column_and_keeps_the_total_in_grey() {
        heartRate.sends(142.0)
        maxHr.sends(172.0)
        karoo.system.setDataPoint(
            dataPoint(DataType.Type.DISTANCE, DataType.Field.DISTANCE to 3_000.0)
        )
        val hud = openHud(HUDSlotField.HR, HUDSlotField.MaxHR, HUDSlotField.Distance)
        hud.awaitShows("172") { it.slots[1].field.primary }

        heartRate.turns(StreamState.NotAvailable)
        maxHr.turns(StreamState.NotAvailable)
        hud.awaitShows(listOf(1, 2)) { it.visibleColumns() }
        hud.awaitShows("172" to FieldColor.Muted) {
            it.slots[1].field.primary to it.slots[1].field.color
        }
    }

    @Test
    fun a_view_reopened_during_the_dropout_still_shows_the_number() {
        for ((field, source) in
            listOf(HUDSlotField.MaxHR to maxHr, HUDSlotField.LapPower to lapPower)) {
            source.sends(172.0)
            val view = open(field)
            view.awaitLive("172")
            view.close()

            source.turns(StreamState.Searching)
            open(field).awaitGrey("172")
        }
    }

    @Test
    fun a_new_color_mode_during_the_dropout_keeps_the_number() {
        maxHr.sends(172.0)
        val view = open(HUDSlotField.MaxHR)
        view.awaitLive("172")
        maxHr.turns(StreamState.Searching)
        view.awaitGrey("172")

        runBlocking { app.saveMaxHRFieldConfig(MaxHRFieldConfig(ZoneColorMode.BACKGROUND)) }
        view.awaitShows(Triple("172", FieldColor.Muted, ZoneColorMode.BACKGROUND)) {
            Triple(it.primary, it.color, it.colorMode)
        }
    }

    @Test
    fun a_lap_total_goes_when_its_lap_is_over() {
        lapPower.sends(210.0)
        val view = open(HUDSlotField.LapPower)
        view.awaitLive("210")
        lapPower.turns(StreamState.Searching)
        view.awaitGrey("210")

        lap(6)
        view.awaitText("Searching…")
    }

    @Test
    fun the_last_sample_of_a_lap_is_not_kept_for_the_next() {
        lapPower.sends(210.0)
        val view = open(HUDSlotField.LapPower)
        view.awaitLive("210")

        lap(6)
        // Nothing on screen says the field has seen the new lap, so give it time to.
        Thread.sleep(300)
        // The dropout only, with no sample of lap 6 before it.
        lapPower.turns(StreamState.Searching)
        view.awaitText("Searching…")
    }

    @Test
    fun a_ride_total_outlives_its_lap() {
        maxHr.sends(172.0)
        val view = open(HUDSlotField.MaxHR)
        view.awaitLive("172")
        lap(6)
        maxHr.turns(StreamState.Searching)
        view.awaitGrey("172")
    }

    @Test
    fun a_lap_total_is_live_without_a_lap_number() {
        karoo.system.setStreamState(DataType.Type.LAP_NUMBER, StreamState.NotAvailable)
        lapPower.sends(210.0)
        open(HUDSlotField.LapPower).awaitLive("210")
    }

    @Test
    fun a_sample_from_before_the_lap_number_is_kept_for_its_lap() {
        karoo.system.setStreamState(DataType.Type.LAP_NUMBER, StreamState.Searching)
        lapPower.sends(210.0)
        val view = open(HUDSlotField.LapPower)
        view.awaitLive("210")

        lap(5)
        // Nothing on screen says the field has seen the lap, so give it time to.
        Thread.sleep(300)
        lapPower.turns(StreamState.Searching)
        view.awaitGrey("210")
    }

    @Test
    fun a_field_on_screen_drops_its_number_when_the_ride_ends() {
        maxHr.sends(172.0)
        val view = open(HUDSlotField.MaxHR)
        view.awaitLive("172")
        maxHr.turns(StreamState.Searching)
        view.awaitGrey("172")

        karoo.system.setRideState(RideState.Idle)
        view.awaitText("Searching…")
    }

    @Test
    fun a_total_that_arrives_after_the_ride_does_not_reach_the_next() {
        maxHr.sends(172.0)
        val view = open(HUDSlotField.MaxHR)
        view.awaitLive("172")
        karoo.system.setRideState(RideState.Idle)
        maxHr.sends(173.0)
        view.awaitLive("173")

        karoo.system.setRideState(RideState.Recording)
        maxHr.turns(StreamState.Searching)
        view.awaitText("Searching…")
    }
}
