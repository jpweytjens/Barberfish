package com.jpweytjens.barberfish

import android.app.Application
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.datatype.barberfishFieldRemoteViews
import com.jpweytjens.barberfish.datatype.shared.FieldColor
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.MovingTimeAndDistance
import com.jpweytjens.barberfish.datatype.shared.ValueSizeLog
import com.jpweytjens.barberfish.datatype.shared.ZonePalette
import com.jpweytjens.barberfish.datatype.shared.toViewSizeConfig
import com.jpweytjens.barberfish.datatype.shared.zoneColor
import com.jpweytjens.barberfish.extension.ZoneColorMode
import com.jpweytjens.barberfish.extension.warningImplausibleSpeed
import com.jpweytjens.barberfish.karoo.FIELD_CONFIG
import com.jpweytjens.barberfish.log.LogComponent
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Warnings at the moment a field renders or computes something wrong, once per occurrence. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SanityWarningsTest {
    private class Captured : timber.log.Timber.Tree() {
        val warnings = mutableListOf<Pair<String?, String>>()

        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            if (priority == Log.WARN) warnings += tag to message
        }
    }

    private val captured = Captured()
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before fun plant() = timber.log.Timber.plant(captured)

    @After fun uproot() = timber.log.Timber.uprootAll()

    @Test
    fun a_value_wider_than_its_cell_at_the_smallest_size_warns_once() {
        val sizes = ValueSizeLog("speed")
        val tiny = FIELD_CONFIG.toViewSizeConfig().copy(cellWidthPxOverride = 4f)
        repeat(2) {
            barberfishFieldRemoteViews(
                FieldState("123456.7", "Speed", FieldColor.Default),
                FIELD_CONFIG.alignment,
                ZoneColorMode.TEXT,
                tiny,
                preview = false,
                context = app,
                onValueSize = sizes::record,
            )
        }
        assertEquals(1, captured.warnings.size)
        val (tag, message) = captured.warnings.single()
        assertEquals(LogComponent.FIELD.key, tag)
        assertEquals("value does not fit type=speed slot=- sp=1", message)
    }

    @Test
    fun a_zone_past_its_palette_row_warns_once() {
        // Zone 7 of a profile whose zones the palette colours with a row of 5.
        val zone = FieldColor.Zone(zone = 7, total = 5, palette = ZonePalette.KAROO, isHr = true)
        repeat(3) { zoneColor(zone) }
        // Zone 6 of the same profile is the same fault: no second warning, and no zone in it.
        zoneColor(zone.copy(zone = 6))
        assertEquals(
            listOf(LogComponent.FIELD.key to "zone has no colour zones=5 colors=5 hr=true"),
            captured.warnings,
        )
    }

    @Test
    fun more_zones_than_the_palette_has_rows_warns_once() {
        val zone =
            FieldColor.Zone(zone = 1, total = 10, palette = ZonePalette.BARBERFISH, isHr = false)
        repeat(3) { zoneColor(zone) }
        assertEquals(
            listOf(
                LogComponent.FIELD.key to "zone count outside the palette zones=10 max=9 hr=false"
            ),
            captured.warnings,
        )
    }

    @Test
    fun an_implausible_moving_average_warns_once_per_crossing() {
        val pairs =
            listOf(
                MovingTimeAndDistance(1_000.0, 1_062.0),
                MovingTimeAndDistance(2_000.0, 2_124.0),
                // 36.7 m/s, back under the limit.
                MovingTimeAndDistance(60_000.0, 2_200.0),
                // 44.3 m/s, over it again.
                MovingTimeAndDistance(61_000.0, 2_700.0),
                null,
            )
        val passed = runBlocking {
            flowOf(*pairs.toTypedArray()).warningImplausibleSpeed().toList()
        }
        assertEquals(pairs, passed)
        assertEquals(
            listOf(
                LogComponent.RIDE.key to
                    "implausible avg speed avg_speed_kmh=3823 moving_time_s=1 " +
                        "moving_distance_m=1062",
                LogComponent.RIDE.key to
                    "implausible avg speed avg_speed_kmh=159 moving_time_s=61 " +
                        "moving_distance_m=2700",
            ),
            captured.warnings,
        )
    }
}
