package com.jpweytjens.barberfish.karoo

import android.app.Application
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.color.ZonePalette
import com.jpweytjens.barberfish.color.zoneColor
import com.jpweytjens.barberfish.datatype.BarberfishBase
import com.jpweytjens.barberfish.datatype.BarberfishDataType
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.maxHRField
import com.jpweytjens.barberfish.datatype.shared.Field
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.slots
import com.jpweytjens.barberfish.extension.HUDConfig
import com.jpweytjens.barberfish.extension.HUDFieldConfigs
import com.jpweytjens.barberfish.extension.HUDScope
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.MaxHRFieldConfig
import com.jpweytjens.barberfish.extension.SparklineMode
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
import com.jpweytjens.barberfish.log.ViewLog
import de.timklge.headwind.client.HeadwindClient
import fi.nikosavola.karooext.testing.FakeKarooSystem
import fi.nikosavola.karooext.testing.robolectric.FakeKarooRule
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.ViewConfig
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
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
    fun max_hr_takes_its_zone_color() {
        maxHr(163.9)
        watch("max-hr", HUDSlotConfig(HUDSlotField.MaxHR))
            .assertShow(maxHrState("163", FieldColor.Zone(4, 5, isHr = true), ZoneColorMode.TEXT))
    }

    private fun BarberfishBase<*>.newestView(config: ViewConfig): MutableStateFlow<RemoteViews?> =
        MutableStateFlow<RemoteViews?>(null).also { latest ->
            scope.launch { views(app, config, ViewLog(typeId)).collect { latest.value = it } }
        }

    /** The background of a field, or of the first slot of a HUD. Call it on the test's thread. */
    private fun RemoteViews.background(): Int? {
        val root = apply(app, FrameLayout(app)).findViewById<View>(R.id.field_root)
        return (root?.background as? ColorDrawable)?.color
    }

    @Test
    fun a_palette_change_repaints_and_does_not_restart_the_field() {
        maxHr(163.9)
        val starts = AtomicInteger()
        val counted =
            object : Field<ZoneColorMode> by maxHRField {
                override fun live(
                    context: Context,
                    karooSystem: KarooSystemService,
                    config: ZoneColorMode,
                    profile: UserProfile,
                ) =
                    maxHRField.live(context, karooSystem, config, profile).onStart {
                        starts.incrementAndGet()
                    }
            }
        val slot = HUDSlotConfig(HUDSlotField.MaxHR, colorMode = ZoneColorMode.BACKGROUND)
        runBlocking {
            app.updateHUDConfig(HUDScope.Shared) {
                // The strip waits for a navigation state, which this test does not send.
                HUDConfig(
                    slots = HUDSlots(3, slot, slot, slot, slot),
                    strip = it.strip.copy(mode = SparklineMode.OFF),
                )
            }
        }
        val hud = barberfishDataTypes(karooSystem).filterIsInstance<HUDField>().first()
        val shown =
            mapOf(
                "field" to
                    BarberfishDataType(karooSystem, counted) { flowOf(ZoneColorMode.BACKGROUND) }
                        .newestView(FIELD_CONFIG),
                "slot" to hud.newestView(FIELD_CONFIG),
                // The tall HUD draws its own views, to add the profile strip.
                "slot over a strip" to hud.newestView(TALL_FIELD_CONFIG),
            )
        fun assertFilledBy(palette: ZonePalette) {
            val zone4 = zoneColor(FieldColor.Zone(4, 5, isHr = true), palette, forText = false)
            for ((name, view) in shown) {
                runCatching { karoo.awaitTrue { view.value?.background() == zone4.toArgb() } }
                assertEquals("$name $palette", zone4.toArgb(), view.value?.background())
            }
        }
        assertFilledBy(ZonePalette.KAROO)

        // The power palette differs, so a mix-up of the two would show.
        runBlocking {
            app.saveZoneConfig(
                ZoneConfig(hrPalette = ZonePalette.HSLUV, powerPalette = ZonePalette.ZWIFT)
            )
        }
        assertFilledBy(ZonePalette.HSLUV)
        assertEquals("starts of the field", 1, starts.get())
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
                FieldColor.Zone(3, 7, isHr = false),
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
                    configs = HUDFieldConfigs(speed = SpeedFieldConfig(smoothing, threshold)),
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
    fun a_slot_with_few_samples_repeats_them_beside_a_longer_one() {
        val time = HUDSlotConfig(HUDSlotField.Time())
        val hr = HUDSlotConfig(HUDSlotField.HR)
        val states =
            HUDField.previewStates(
                HUDSlots(3, time, hr, hr, hr),
                TimeConfig(),
                FakeKarooSystem.metricProfile(),
            )
        assertEquals(samples(hr), states.map { it.middle.field })
        val times = samples(time)
        assertEquals(List(states.size) { times[it % times.size] }, states.map { it.left.field })
    }

    @Test
    fun max_hr_samples_are_the_preview_rides() {
        val expected =
            listOf(152 to 4, 155 to 4, 161 to 4, 170 to 4, 182 to 5, 191 to 5, 191 to 5).map {
                (bpm, zone) ->
                maxHrState(
                    "$bpm",
                    FieldColor.Zone(zone, 5, isHr = true),
                    ZoneColorMode.TEXT,
                )
            }
        assertEquals(expected, samples(HUDSlotConfig(HUDSlotField.MaxHR)))
    }
}
