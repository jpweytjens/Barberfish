package com.jpweytjens.barberfish

import android.util.Log
import com.jpweytjens.barberfish.datatype.shared.FieldColor
import com.jpweytjens.barberfish.datatype.shared.ZonePalette
import com.jpweytjens.barberfish.datatype.shared.zoneColor
import com.jpweytjens.barberfish.log.LogComponent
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

    @Before fun plant() = timber.log.Timber.plant(captured)

    @After fun uproot() = timber.log.Timber.uprootAll()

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
}
