package com.jpweytjens.barberfish.karoo

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.datatype.EffortField
import com.jpweytjens.barberfish.extension.BarberfishExtension
import fi.nikosavola.karooext.testing.FakeKarooHost
import fi.nikosavola.karooext.testing.FakeKarooSystem
import fi.nikosavola.karooext.testing.robolectric.FakeKarooRule
import fi.nikosavola.karooext.testing.robolectric.RobolectricPump
import io.hammerhead.karooext.models.DataPoint
import io.hammerhead.karooext.models.DataType
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Ride Remaining as the Karoo draws it, from the route's distance and ascent to its pixels. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RideRemainingTest {
    @get:Rule val karoo = FakeKarooRule()

    private lateinit var host: FakeKarooHost

    @Before
    fun startExtension() {
        clearBarberfishSettings(ApplicationProvider.getApplicationContext<Application>())
        karoo.system.setUserProfile(FakeKarooSystem.metricProfile())
        host = karoo.host<BarberfishExtension>()
    }

    private fun value(distanceM: Double, ascentM: Double): Bitmap {
        point(
            DataType.Type.DISTANCE_TO_DESTINATION,
            DataType.Field.DISTANCE_TO_DESTINATION,
            distanceM,
        )
        point(DataType.Type.ELEVATION_REMAINING, DataType.Field.ASCENT_REMAINING, ascentM)
        RobolectricPump.advanceBy(1.seconds)
        return host.renderField(karoo.app, EffortField.TYPE_ID, FIELD_CONFIG).fieldValue()
    }

    private fun point(typeId: String, fieldId: String, value: Double) =
        karoo.system.setDataPoint(DataPoint(typeId, mapOf(fieldId to value)))

    /** The leftmost drawn pixel in [rows]: the row's icon. */
    private fun Bitmap.leftInk(rows: IntRange): Int =
        (0 until width).first { x -> rows.any { y -> Color.alpha(getPixel(x, y)) > 128 } }

    @Test
    fun the_icons_stay_put_through_a_ride() {
        val start = value(142_130.0, 2450.0)
        val finish = value(40.0, 0.0)
        val top = 0 until start.height / 2 - 2
        val bottom = start.height / 2 + 2 until start.height
        assertEquals(start.leftInk(top), finish.leftInk(top))
        assertEquals(start.leftInk(bottom), finish.leftInk(bottom))
    }
}
