package com.jpweytjens.barberfish.karoo

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.color.ZonePalette
import com.jpweytjens.barberfish.datatype.BarberfishDataType
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.slots
import com.jpweytjens.barberfish.extension.HUDConfig
import com.jpweytjens.barberfish.extension.HUDScope
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.MaxHRFieldConfig
import com.jpweytjens.barberfish.extension.SpeedFieldConfig
import com.jpweytjens.barberfish.extension.SpeedSmoothingStream
import com.jpweytjens.barberfish.extension.SpeedThresholdConfig
import com.jpweytjens.barberfish.extension.TimeConfig
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.barberfishDataTypes
import com.jpweytjens.barberfish.extension.saveMaxHRFieldConfig
import com.jpweytjens.barberfish.extension.saveSpeedFieldConfig
import com.jpweytjens.barberfish.extension.saveZoneConfig
import com.jpweytjens.barberfish.extension.updateHUDConfig
import de.timklge.headwind.client.HeadwindClient
import fi.nikosavola.karooext.testing.FakeKarooSystem
import fi.nikosavola.karooext.testing.robolectric.FakeKarooRule
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * What a field shows for each state of its source, on its own and in a HUD slot with the same
 * settings. The two must agree.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FieldAndSlotStatesTest {
    @get:Rule val karoo = FakeKarooRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val karooSystem = KarooSystemService(app)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Before
    fun connect() {
        clearBarberfishSettings(app)
        karoo.system.setUserProfile(FakeKarooSystem.metricProfile())
        karooSystem.connect()
    }

    @After
    fun disconnect() {
        scope.cancel()
        karooSystem.disconnect()
    }

    private fun Flow<FieldState>.latest() =
        MutableStateFlow<FieldState?>(null).also { latest ->
            scope.launch { collect { latest.value = it } }
        }

    /** The newest state of the field on its own and of a HUD slot set to it, by name. */
    private fun watch(
        typeId: String,
        slot: HUDSlotConfig,
    ): Map<String, MutableStateFlow<FieldState?>> {
        runBlocking {
            app.updateHUDConfig(HUDScope.Shared) {
                HUDConfig(slots = HUDSlots(3, slot, slot, slot, slot))
            }
        }
        val types = barberfishDataTypes(karooSystem)
        val field = types.filterIsInstance<BarberfishDataType<*>>().single { it.typeId == typeId }
        val hud = types.filterIsInstance<HUDField>().first()
        return mapOf(
            "field" to field.liveFlow(app).latest(),
            "slot" to hud.liveFlow(app).map { it.slots.first().field }.latest(),
        )
    }

    private fun Map<String, MutableStateFlow<FieldState?>>.assertShow(expected: FieldState) =
        forEach { (name, latest) ->
            // The await only waits; the assertion after it names what differs.
            runCatching { karoo.awaitTrue { latest.value == expected } }
            assertEquals(name, expected, latest.value)
        }

    private fun point(typeId: String, fieldId: String, value: Double) =
        karoo.system.setDataPoint(dataPoint(typeId, fieldId to value))

    private fun maxHr(value: Double) = point(DataType.Type.MAX_HR, DataType.Field.MAX_HR, value)

    private fun maxHrState(bpm: String, color: FieldColor, colorMode: ZoneColorMode) =
        FieldState(
            bpm,
            "Max HR",
            color,
            iconRes = R.drawable.ic_col_hr,
            colorMode = colorMode,
        )

    @Test
    fun max_hr_shows_each_stream_state() {
        karoo.system.setStreamState(DataType.Type.MAX_HR, StreamState.Searching)
        val shown = watch("max-hr", HUDSlotConfig(HUDSlotField.MaxHR))
        val icon = R.drawable.ic_col_hr
        shown.assertShow(FieldState.searching("Max HR", icon))

        karoo.system.setStreamState(DataType.Type.MAX_HR, StreamState.NotAvailable)
        shown.assertShow(FieldState.noSensor("Max HR", icon))

        karoo.system.setStreamState(DataType.Type.MAX_HR, StreamState.Idle)
        shown.assertShow(FieldState.idle("Max HR", icon))

        maxHr(0.0)
        shown.assertShow(FieldState.notAvailable("Max HR", icon))

        point(DataType.Type.MAX_HR, "something-else", 150.0)
        shown.assertShow(FieldState.notAvailable("Max HR", icon))
    }

    @Test
    fun max_hr_takes_its_zone_color_and_follows_the_palette() {
        maxHr(163.9)
        val shown = watch("max-hr", HUDSlotConfig(HUDSlotField.MaxHR))
        fun zone(palette: ZonePalette) =
            maxHrState("163", FieldColor.Zone(4, 5, palette, isHr = true), ZoneColorMode.TEXT)
        shown.assertShow(zone(ZonePalette.KAROO))

        runBlocking { app.saveZoneConfig(ZoneConfig(hrPalette = ZonePalette.HSLUV)) }
        shown.assertShow(zone(ZonePalette.HSLUV))
    }

    @Test
    fun max_power_shows_its_state_and_its_power_zone() {
        karoo.system.setStreamState(DataType.Type.MAX_POWER, StreamState.NotAvailable)
        val shown = watch("max-power", HUDSlotConfig(HUDSlotField.MaxPower))
        val icon = R.drawable.ic_col_power
        shown.assertShow(FieldState.noSensor("Max Power", icon))

        point(DataType.Type.MAX_POWER, DataType.Field.MAX_POWER, 0.0)
        shown.assertShow(FieldState.notAvailable("Max Power", icon))

        point(DataType.Type.MAX_POWER, DataType.Field.MAX_POWER, 200.9)
        shown.assertShow(
            FieldState(
                "200",
                "Max Power",
                FieldColor.Zone(3, 7, ZonePalette.KAROO, isHr = false),
                iconRes = icon,
            )
        )
    }

    @Test
    fun max_hr_without_a_color_mode_is_plain() {
        runBlocking { app.saveMaxHRFieldConfig(MaxHRFieldConfig(ZoneColorMode.NONE)) }
        maxHr(163.9)
        watch("max-hr", HUDSlotConfig(HUDSlotField.MaxHR, colorMode = ZoneColorMode.NONE))
            .assertShow(maxHrState("163", FieldColor.Default, ZoneColorMode.NONE))
    }

    @Test
    fun speed_shows_each_stream_state() {
        karoo.system.setStreamState(DataType.Type.SPEED, StreamState.Searching)
        val shown = watch("speed", HUDSlotConfig(HUDSlotField.Speed))
        val icon = R.drawable.ic_col_speed
        shown.assertShow(FieldState.searching("Speed", icon))

        karoo.system.setStreamState(DataType.Type.SPEED, StreamState.NotAvailable)
        shown.assertShow(FieldState.notAvailable("Speed", icon))

        karoo.system.setStreamState(DataType.Type.SPEED, StreamState.Idle)
        shown.assertShow(FieldState.idle("Speed", icon))

        point(DataType.Type.SPEED, DataType.Field.SPEED, 10.0)
        shown.assertShow(FieldState("36.0", "Speed", FieldColor.Default, iconRes = icon))

        karoo.system.setUserProfile(FakeKarooSystem.imperialProfile())
        shown.assertShow(FieldState("22.4", "Speed", FieldColor.Default, iconRes = icon))
    }

    @Test
    fun a_smoothed_speed_names_its_window_and_takes_its_threshold() {
        val smoothing = SpeedSmoothingStream.S3
        val threshold = SpeedThresholdConfig(thresholdKph = 30.0)
        runBlocking { app.saveSpeedFieldConfig(SpeedFieldConfig(smoothing, threshold)) }
        point(smoothing.typeId, smoothing.fieldId, 10.0)
        watch(
                "speed",
                HUDSlotConfig(
                    HUDSlotField.Speed,
                    speedSmoothing = smoothing,
                    speedThreshold = threshold,
                ),
            )
            // 36 km/h is past the range above a 30 km/h target.
            .assertShow(
                FieldState(
                    "36.0",
                    "${smoothing.label} Speed",
                    FieldColor.Threshold(1f),
                    iconRes = R.drawable.ic_col_speed,
                )
            )
    }

    @Test
    fun wind_without_headwind_reads_no_wind_data() {
        // Robolectric answers every bind with the fake Karoo, so an absent app has to be declared.
        shadowOf(app).declareActionUnbindable(HeadwindClient.SERVICE_ACTION)
        watch("wind", HUDSlotConfig(HUDSlotField.Wind))
            .assertShow(
                FieldState(
                    "No wind data",
                    "Wind",
                    FieldColor.StreamState,
                    iconRes = R.drawable.ic_air,
                    noSensor = true,
                )
            )
    }

    /** The preview states of a HUD slot, in order. */
    private fun samples(slot: HUDSlotConfig): List<FieldState> =
        HUDField.previewStates(
                HUDSlots(3, slot, slot, slot, slot),
                TimeConfig(),
                FakeKarooSystem.metricProfile(),
                ZoneConfig(),
            )
            .map { it.slots.first().field }

    @Test
    fun samples_start_the_same_on_a_field_and_in_a_slot() {
        val slots =
            mapOf(
                "max-hr" to HUDSlotField.MaxHR,
                "max-power" to HUDSlotField.MaxPower,
                "speed" to HUDSlotField.Speed,
                "wind" to HUDSlotField.Wind,
            )
        for ((typeId, slotField) in slots) {
            val field =
                barberfishDataTypes(karooSystem).filterIsInstance<BarberfishDataType<*>>().single {
                    it.typeId == typeId
                }
            mapOf(typeId to field.previewFlow(app).latest())
                .assertShow(samples(HUDSlotConfig(slotField)).first())
        }
    }

    @Test
    fun max_hr_samples_are_the_preview_rides() {
        val expected =
            listOf(152 to 4, 155 to 4, 161 to 4, 170 to 4, 182 to 5, 191 to 5, 191 to 5).map {
                (bpm, zone) ->
                maxHrState(
                    "$bpm",
                    FieldColor.Zone(zone, 5, ZonePalette.KAROO, isHr = true),
                    ZoneColorMode.TEXT,
                )
            }
        assertEquals(expected, samples(HUDSlotConfig(HUDSlotField.MaxHR)))
    }
}
