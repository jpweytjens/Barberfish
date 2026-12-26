package com.jpweytjens.barberfish.karoo

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.datatype.shared.SensorMemory
import fi.nikosavola.karooext.testing.robolectric.FakeKarooRule
import io.hammerhead.karooext.models.RideState
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The extension clears the sensor memory when a ride ends, with no view open. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SensorMemoryRideTest {
    @get:Rule val karoo = FakeKarooRule()

    @Before
    fun clean() = clearBarberfishSettings(ApplicationProvider.getApplicationContext<Application>())

    @Test
    fun a_ride_that_ends_with_no_view_open_clears_the_memory() {
        karoo.system.setRideState(RideState.Recording)
        karoo.startBarberfish()
        SensorMemory.live.setMissing("hr", true)

        karoo.system.setRideState(RideState.Idle)
        karoo.awaitTrue { !SensorMemory.live.isMissing("hr") }
    }
}
