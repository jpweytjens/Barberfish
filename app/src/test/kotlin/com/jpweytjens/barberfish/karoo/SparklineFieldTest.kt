package com.jpweytjens.barberfish.karoo

import android.app.Application
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.BarberfishYellow
import com.jpweytjens.barberfish.datatype.shared.LookaheadPillSpec
import com.jpweytjens.barberfish.datatype.shared.lookaheadPillBitmap
import com.jpweytjens.barberfish.extension.BarberfishExtension
import com.jpweytjens.barberfish.extension.RouteRemainingConfig
import com.jpweytjens.barberfish.extension.SparklineConfig
import com.jpweytjens.barberfish.extension.SparklineTapReceiver
import com.jpweytjens.barberfish.extension.saveFieldSparklineConfig
import com.jpweytjens.barberfish.extension.saveRouteRemainingConfig
import fi.nikosavola.karooext.testing.FakeKarooHost
import fi.nikosavola.karooext.testing.FakeKarooSystem
import fi.nikosavola.karooext.testing.inflate
import fi.nikosavola.karooext.testing.robolectric.FakeKarooRule
import fi.nikosavola.karooext.testing.robolectric.RobolectricPump
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.OnNavigationState
import io.hammerhead.karooext.models.StreamState
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The graphical sparkline fields draw a route profile and honour their own header setting. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], instrumentedPackages = ["io.hammerhead.karooext.internal"])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SparklineFieldTest {
    @get:Rule val karoo = FakeKarooRule()

    private lateinit var host: FakeKarooHost

    @Before
    fun startExtension() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        clearBarberfishSettings(app)
        karoo.system.setUserProfile(FakeKarooSystem.metricProfile())
        karoo.system.setNavigation(OnNavigationState.NavigationState.Idle)
        karoo.system.setStreamState(DataType.Type.DISTANCE_TO_DESTINATION, StreamState.NotAvailable)
        RobolectricPump.advanceBy(1.seconds)
        host = karoo.host<BarberfishExtension>()
    }

    @After
    fun forgetTaps() {
        SparklineTapReceiver.hudTapSignal.value = 0L to 10
        SparklineTapReceiver.fieldTapSignal.value = 0L to 10
    }

    private fun View.pill(): Bitmap? =
        findViewById<ImageView>(R.id.lookahead_pill)
            ?.takeIf { it.visibility == View.VISIBLE }
            ?.let { (it.drawable as? BitmapDrawable)?.bitmap }

    private fun render(typeId: String) =
        host
            .startView(typeId, TALL_FIELD_CONFIG)
            .awaitFrame(20_000)
            .inflate(karoo.app, TALL_FIELD_CONFIG)

    @Test
    fun the_elevation_sparkline_shows_its_header_by_default() {
        assertTrue(render("elevation-sparkline").headerVisible())
    }

    @Test
    fun the_elevation_sparkline_hides_its_header_when_the_setting_says_so() {
        runBlocking { karoo.app.saveFieldSparklineConfig(SparklineConfig(showHeader = false)) }
        assertFalse(render("elevation-sparkline").headerVisible())
    }

    @Test
    fun the_route_remaining_field_honours_its_own_header_setting() {
        assertTrue(render("route-remaining").headerVisible())

        runBlocking { karoo.app.saveRouteRemainingConfig(RouteRemainingConfig(showHeader = false)) }
        assertFalse(render("route-remaining").headerVisible())
    }

    @Test
    fun following_a_route_draws_an_elevation_profile() {
        karoo.system.setNavigation(climbRoute().navigating())
        karoo.system.setDistanceRemaining(4_000.0)
        val bitmap = render("elevation-sparkline").sparklineValue()
        assertTrue(bitmap.width > 0 && bitmap.height > 0)
    }

    @Test
    fun a_route_change_redraws_the_profile() {
        karoo.system.setNavigation(climbRoute().navigating())
        karoo.system.setDistanceRemaining(4_000.0)
        val view = host.startView("elevation-sparkline", TALL_FIELD_CONFIG)
        val climb = view.awaitFrame(20_000).inflate(karoo.app, TALL_FIELD_CONFIG).sparklineValue()

        RobolectricPump.advanceBy(3.seconds)
        karoo.system.setNavigation(flatRoute().navigating())
        karoo.system.setDistanceRemaining(4_000.0)

        // A redraw of the climb can land before the flat route's frame, so the first new frame
        // proves nothing; wait for a strip that differs from the climb's.
        karoo.awaitValue {
            view.frames.last().inflate(karoo.app, TALL_FIELD_CONFIG).sparklineValue().takeUnless {
                it.sameAs(climb)
            }
        }
    }

    private fun View.tappable(): Boolean =
        findViewById<View>(R.id.sparkline_root).hasOnClickListeners()

    @Test
    fun following_a_route_the_profile_takes_a_tap() {
        karoo.system.setNavigation(climbRoute().navigating())
        karoo.system.setDistanceRemaining(4_000.0)
        assertTrue(render("elevation-sparkline").tappable())
    }

    @Test
    fun without_a_route_the_profile_ignores_a_tap() {
        // A tap here would cycle a lookahead nobody can see, and its pill would cover No route.
        val view = render("elevation-sparkline")
        assertEquals("No route", view.findViewById<TextView>(R.id.sparkline_state_tv).text)
        assertFalse(view.tappable())
    }

    @Test
    fun only_a_tap_on_the_field_shows_the_pill_on_the_field() {
        karoo.system.setNavigation(climbRoute().navigating())
        karoo.system.setDistanceRemaining(4_000.0)
        val view = host.startView("elevation-sparkline", TALL_FIELD_CONFIG)
        view.awaitFrame(20_000)

        // A HUD tap to 20 km, then a field tap to 5 km: the field shows the 5 km pill, so it
        // listened to its own tap and not the HUD's.
        SparklineTapReceiver.hudTapSignal.value = System.currentTimeMillis() to 20
        SparklineTapReceiver.fieldTapSignal.value = System.currentTimeMillis() to 5
        RobolectricPump.advanceBy(1.seconds)
        val density = karoo.app.resources.displayMetrics.density
        val expected =
            lookaheadPillBitmap(
                karoo.app,
                LookaheadPillSpec("5km", BarberfishYellow.toArgb(), density),
            )
        karoo.awaitValue {
            view.frames.last().inflate(karoo.app, TALL_FIELD_CONFIG).pill()?.takeIf {
                it.sameAs(expected)
            }
        }
    }

    @Test
    fun an_imperial_rider_reads_the_same_lookahead_in_miles() {
        karoo.system.setUserProfile(FakeKarooSystem.imperialProfile())
        karoo.system.setNavigation(climbRoute().navigating())
        karoo.system.setDistanceRemaining(4_000.0)
        val view = host.startView("elevation-sparkline", TALL_FIELD_CONFIG)
        view.awaitFrame(20_000)

        // 5 is 5 mi, not 5 km converted and rounded down to 3 mi.
        SparklineTapReceiver.fieldTapSignal.value = System.currentTimeMillis() to 5
        RobolectricPump.advanceBy(1.seconds)
        val density = karoo.app.resources.displayMetrics.density
        val expected =
            lookaheadPillBitmap(
                karoo.app,
                LookaheadPillSpec("5mi", BarberfishYellow.toArgb(), density),
            )
        karoo.awaitValue {
            view.frames.last().inflate(karoo.app, TALL_FIELD_CONFIG).pill()?.takeIf {
                it.sameAs(expected)
            }
        }
    }

    @Test
    fun switching_to_miles_widens_the_profile_to_the_same_number_of_miles() {
        karoo.system.setNavigation(climbRoute().navigating())
        karoo.system.setDistanceRemaining(4_000.0)
        val view = host.startView("elevation-sparkline", TALL_FIELD_CONFIG)
        val metric = view.awaitFrame(20_000).inflate(karoo.app, TALL_FIELD_CONFIG).sparklineValue()

        RobolectricPump.advanceBy(3.seconds)
        karoo.system.setUserProfile(FakeKarooSystem.imperialProfile())

        // The stored lookahead is unchanged; only the unit it is read in is. The strip must redraw
        // over the longer window.
        karoo.awaitValue {
            view.frames.last().inflate(karoo.app, TALL_FIELD_CONFIG).sparklineValue().takeUnless {
                it.sameAs(metric)
            }
        }
    }
}
