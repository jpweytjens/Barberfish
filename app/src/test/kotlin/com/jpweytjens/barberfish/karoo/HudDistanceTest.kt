package com.jpweytjens.barberfish.karoo

import android.app.Application
import android.graphics.Bitmap
import android.view.View
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.extension.BarberfishExtension
import com.jpweytjens.barberfish.extension.HUDConfig
import com.jpweytjens.barberfish.extension.HUDScope
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.updateHUDConfig
import fi.nikosavola.karooext.testing.FakeKarooHost
import fi.nikosavola.karooext.testing.FakeKarooSystem
import fi.nikosavola.karooext.testing.robolectric.FakeKarooRule
import fi.nikosavola.karooext.testing.robolectric.RobolectricPump
import io.hammerhead.karooext.models.DataPoint
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.OnNavigationState
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Both HUD distances drop their second decimal from 10 km up, so they keep their size. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HudDistanceTest {
    @get:Rule val karoo = FakeKarooRule()

    private lateinit var host: FakeKarooHost

    @Before
    fun startExtension() {
        clearBarberfishSettings(ApplicationProvider.getApplicationContext<Application>())
        karoo.system.setUserProfile(FakeKarooSystem.metricProfile())
        karoo.system.setNavigation(OnNavigationState.NavigationState.Idle)
        host = karoo.host<BarberfishExtension>()
    }

    private fun drawn(field: HUDSlotField, meters: Double): Bitmap {
        karoo.system.setDataPoint(
            DataPoint(DataType.Type.DISTANCE, mapOf(DataType.Field.DISTANCE to meters))
        )
        karoo.system.setDistanceRemaining(meters)
        val slot = HUDSlotConfig(field = field)
        runBlocking {
            karoo.app.updateHUDConfig(HUDScope.Shared) {
                HUDConfig(slots = HUDSlots(3, slot, slot, slot, slot))
            }
        }
        RobolectricPump.advanceBy(1.seconds)
        return host
            .renderField(karoo.app, "three-column", TALL_FIELD_CONFIG)
            .findViewById<View>(R.id.hud_slot_left)
            .fieldValue()
    }

    @Test
    fun the_second_decimal_shows_below_10_km_only() {
        for (field in listOf(HUDSlotField.Distance, HUDSlotField.DistanceRemaining)) {
            assertTrue("$field", drawn(field, 42_110.0).sameAs(drawn(field, 42_180.0)))
            assertFalse("$field", drawn(field, 3_710.0).sameAs(drawn(field, 3_780.0)))
        }
    }
}
