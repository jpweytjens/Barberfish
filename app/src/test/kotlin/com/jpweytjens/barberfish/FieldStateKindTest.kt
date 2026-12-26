package com.jpweytjens.barberfish

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.datatype.BarberfishDataType
import com.jpweytjens.barberfish.datatype.ETAKind
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.SpeedField
import com.jpweytjens.barberfish.datatype.TimeKind
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.FieldStateKind
import com.jpweytjens.barberfish.datatype.shared.HUDState
import com.jpweytjens.barberfish.datatype.shared.SlotState
import com.jpweytjens.barberfish.datatype.shared.kind
import com.jpweytjens.barberfish.datatype.typeId
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.barberfishDataTypes
import com.jpweytjens.barberfish.extension.streamSpeedFieldConfig
import com.jpweytjens.barberfish.karoo.FIELD_CONFIG
import com.jpweytjens.barberfish.karoo.TALL_FIELD_CONFIG
import com.jpweytjens.barberfish.log.LogComponent
import com.jpweytjens.barberfish.log.ViewLog
import fi.nikosavola.karooext.testing.FakeKarooSystem
import io.hammerhead.karooext.KarooSystemService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import timber.log.Timber

/** What a field shows, by kind, and the log line each time the kind changes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FieldStateKindTest {
    private class Captured : Timber.Tree() {
        val lines = mutableListOf<String>()

        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (tag == LogComponent.FIELD.key && message.startsWith("state ")) lines += message
        }
    }

    private val captured = Captured()
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val karooSystem = KarooSystemService(app)

    @Before fun plant() = Timber.plant(captured)

    @After fun uproot() = Timber.uprootAll()

    private fun value(text: String) = FieldState(text, "Speed", FieldColor.Default)

    @Test
    fun each_state_has_its_own_kind() {
        val kinds =
            mapOf(
                value("12.3") to FieldStateKind.VALUE,
                value("") to FieldStateKind.BLANK,
                value("--") to FieldStateKind.BLANK,
                FieldState("12.3", color = FieldColor.Error) to FieldStateKind.ERROR,
                FieldState.searching() to FieldStateKind.SEARCHING,
                FieldState.notAvailable() to FieldStateKind.NOT_AVAILABLE,
                FieldState.idle() to FieldStateKind.NO_DATA,
                FieldState.noLapsYet() to FieldStateKind.NO_LAPS_YET,
                FieldState.noSensor() to FieldStateKind.NO_SENSOR,
                FieldState.noRoute() to FieldStateKind.NO_ROUTE,
                FieldState.offRoute() to FieldStateKind.OFF_ROUTE,
                FieldState.noGps() to FieldStateKind.NO_GPS,
                FieldState.needs30sPower() to FieldStateKind.NEEDS_30S_POWER,
            )
        kinds.forEach { (state, kind) -> assertEquals(state.primary, kind, state.kind()) }
        assertEquals(FieldStateKind.entries.toSet(), kinds.values.toSet())
    }

    @Test
    fun a_field_logs_each_change_of_kind_and_never_its_value() {
        val field = BarberfishDataType(karooSystem, SpeedField) { it.streamSpeedFieldConfig() }
        val log = ViewLog(field.typeId)
        for (state in listOf(value("12.3"), value("12.4"), FieldState.searching(), value("12.5"))) {
            field.renderState(state, DataFieldDesignConfig(), FIELD_CONFIG, app, log)
        }
        assertEquals(
            listOf("VALUE", "SEARCHING", "VALUE").map {
                "state type=${field.typeId} slot=- kind=$it"
            },
            captured.lines,
        )
        assertTrue(captured.lines.none { it.contains("12.") })
    }

    @Test
    fun a_hud_logs_each_slot_on_its_own() {
        val hud = HUDField(karooSystem, HUDField.TYPE_ID)
        fun state(second: FieldState) =
            HUDState(
                columns = 4,
                left = SlotState(value("1"), ZoneColorMode.TEXT),
                middle = SlotState(second, ZoneColorMode.TEXT),
                right = SlotState(value("3"), ZoneColorMode.TEXT),
                fourth = SlotState(value("4"), ZoneColorMode.TEXT),
                profile = FakeKarooSystem.metricProfile(),
            )
        val log = ViewLog(hud.typeId)
        hud.renderState(state(value("2")), DataFieldDesignConfig(), TALL_FIELD_CONFIG, app, log)
        captured.lines.clear()
        hud.renderState(
            state(FieldState.searching()),
            DataFieldDesignConfig(),
            TALL_FIELD_CONFIG,
            app,
            log,
        )
        assertEquals(listOf("state type=${hud.typeId} slot=2 kind=SEARCHING"), captured.lines)
    }

    @Test
    fun a_hud_names_the_field_each_slot_shows() {
        val hud = HUDField(karooSystem, HUDField.TYPE_ID)
        fun state(second: HUDSlotField) =
            HUDState(
                columns = 3,
                left = SlotState(value("1"), ZoneColorMode.TEXT, HUDSlotField.Speed),
                middle = SlotState(value("2"), ZoneColorMode.TEXT, second),
                right = SlotState(value("3"), ZoneColorMode.TEXT, HUDSlotField.Cadence),
                fourth = SlotState(value("4"), ZoneColorMode.TEXT),
                profile = FakeKarooSystem.metricProfile(),
            )
        val log = ViewLog(hud.typeId)
        hud.renderState(
            state(HUDSlotField.Power),
            DataFieldDesignConfig(),
            TALL_FIELD_CONFIG,
            app,
            log,
        )
        assertEquals(
            "state type=${hud.typeId} slot=2 field=power kind=VALUE",
            captured.lines[1],
        )
        captured.lines.clear()
        // A profile switch: slot 2 now shows heart rate, still a value.
        hud.renderState(
            state(HUDSlotField.HR),
            DataFieldDesignConfig(),
            TALL_FIELD_CONFIG,
            app,
            log,
        )
        assertEquals(listOf("state type=${hud.typeId} slot=2 field=hr kind=VALUE"), captured.lines)
    }

    @Test
    fun every_hud_slot_field_is_named_by_a_field_of_its_own() {
        val fields =
            listOf(
                HUDSlotField.Speed,
                HUDSlotField.HR,
                HUDSlotField.Power,
                HUDSlotField.Cadence,
                HUDSlotField.AvgPower,
                HUDSlotField.NP,
                HUDSlotField.LapPower,
                HUDSlotField.LastLapPower,
                HUDSlotField.PowerZone,
                HUDSlotField.MaxPower,
                HUDSlotField.AvgHR,
                HUDSlotField.LapAvgHR,
                HUDSlotField.LastLapAvgHR,
                HUDSlotField.HRMaxPercent,
                HUDSlotField.MaxHR,
                HUDSlotField.HRZone,
                HUDSlotField.Grade,
                HUDSlotField.Distance,
                HUDSlotField.DistanceRemaining,
                HUDSlotField.ElevationRemaining,
                HUDSlotField.DescentRemaining,
                HUDSlotField.AvgSpeed(includePaused = true),
                HUDSlotField.AvgSpeed(includePaused = false),
            ) + TimeKind.entries.map(HUDSlotField::Time) + ETAKind.entries.map(HUDSlotField::ETA)
        val typeIds = barberfishDataTypes(karooSystem).map { it.typeId }
        for (field in fields) assertTrue("$field is ${field.typeId}", field.typeId in typeIds)
        assertEquals(fields.size, fields.map { it.typeId }.toSet().size)
    }
}
