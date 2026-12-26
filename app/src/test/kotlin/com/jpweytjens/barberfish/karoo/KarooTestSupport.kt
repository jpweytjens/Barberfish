package com.jpweytjens.barberfish.karoo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import androidx.datastore.preferences.core.edit
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.RouteFixtures
import com.jpweytjens.barberfish.datatype.shared.SensorMemory
import com.jpweytjens.barberfish.datatype.shared.VIEW_UPDATE_INTERVAL_MS
import com.jpweytjens.barberfish.extension.BarberfishExtension
import com.jpweytjens.barberfish.extension.GradeMapConfig
import com.jpweytjens.barberfish.extension.KarooFilesConfig
import com.jpweytjens.barberfish.extension.dataStore
import com.jpweytjens.barberfish.extension.saveGradeMapConfig
import com.jpweytjens.barberfish.extension.saveKarooFilesConfig
import com.jpweytjens.barberfish.route.LatLng
import fi.nikosavola.karooext.testing.FakeKarooHost
import fi.nikosavola.karooext.testing.FakeKarooSystem
import fi.nikosavola.karooext.testing.MapRecorder
import fi.nikosavola.karooext.testing.ViewRecorder
import fi.nikosavola.karooext.testing.ViewUpdate
import fi.nikosavola.karooext.testing.decodePolyline
import fi.nikosavola.karooext.testing.inflate
import fi.nikosavola.karooext.testing.robolectric.FakeKarooRule
import fi.nikosavola.karooext.testing.robolectric.RobolectricPump
import io.hammerhead.karooext.models.ActiveRideProfile
import io.hammerhead.karooext.models.DataPoint
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.HidePolyline
import io.hammerhead.karooext.models.HideSymbols
import io.hammerhead.karooext.models.OnNavigationState
import io.hammerhead.karooext.models.RideState
import io.hammerhead.karooext.models.ShowPolyline
import io.hammerhead.karooext.models.ShowSymbols
import io.hammerhead.karooext.models.Symbol
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.ViewConfig
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.runBlocking

private const val CASING_SUFFIX = "-casing"

/** A cell wide enough for a numeric field. */
internal val FIELD_CONFIG = ViewConfig(gridSize = 60 to 15, viewSize = 480 to 200, textSize = 30)

/** A double-height cell, the size the sparkline fields and the HUD strip render into. */
internal val TALL_FIELD_CONFIG =
    ViewConfig(gridSize = 60 to 30, viewSize = 480 to 200, textSize = 30)

internal fun dataPoint(typeId: String, vararg values: Pair<String, Double>) =
    DataPoint(typeId, values.toMap())

/** The remaining-distance sample the ride app sends while a route is loaded. */
internal fun FakeKarooSystem.setDistanceRemaining(meters: Double, onRoute: Boolean = true) =
    setDataPoint(
        dataPoint(
            DataType.Type.DISTANCE_TO_DESTINATION,
            DataType.Field.DISTANCE_TO_DESTINATION to meters,
            DataType.Field.ON_ROUTE to if (onRoute) 1.0 else 0.0,
        )
    )

/** The stream-state text a field shows when it has no value, or null once it has one. */
internal fun View.fieldStateText(): String? =
    findViewById<TextView>(R.id.stream_state_tv)
        ?.takeIf { it.visibility == View.VISIBLE }
        ?.text
        ?.toString()

/** The value bitmap a field has drawn, for pixel comparison between readings. */
internal fun View.fieldValue(): Bitmap =
    (findViewById<ImageView>(R.id.field_value).drawable as BitmapDrawable).bitmap

internal fun View.fieldValueVisible(): Boolean =
    findViewById<ImageView>(R.id.field_value).visibility == View.VISIBLE

internal fun View.sparklineValue(): Bitmap =
    (findViewById<ImageView>(R.id.sparkline_image).drawable as BitmapDrawable).bitmap

internal fun View.headerVisible(): Boolean =
    findViewById<View>(R.id.field_header).visibility == View.VISIBLE

/** Starts a view and inflates its first frame, the way the ride app draws one placed field. */
/**
 * The first drawn frame of a numeric field or the HUD. Both send an empty placeholder frame first,
 * to cover the Karoo's own text, and draw their first state in the frame after it. The test clock
 * stands still until moved, so it is moved past the SDK's 900 ms floor between two updates, as a
 * device's clock would be by the time the first state is sent.
 */
internal fun ViewRecorder.awaitDrawnFrame(
    timeoutMs: Long,
    stateTimeoutMs: Long = timeoutMs,
): RemoteViews {
    awaitFrame(timeoutMs)
    RobolectricPump.advanceBy(VIEW_UPDATE_INTERVAL_MS.milliseconds)
    val placeholder = items.indexOfFirst { it is ViewUpdate.Frame }
    return awaitFrame(stateTimeoutMs, after = placeholder + 1)
}

// The first state waits a real second, the test clock moves only when the test thread does: a
// thread stalled past that second moves it too late, the SDK drops the state as too soon, and
// nothing resends a steady one. A fresh view gets another chance.
private const val DRAW_ATTEMPTS = 3
private const val FIRST_STATE_TIMEOUT_MS = 5_000L

/** An open view and the first frame it drew. */
internal data class DrawnView(val view: ViewRecorder, val firstFrame: RemoteViews)

/**
 * Starts a view and waits for its first drawn frame, as [awaitDrawnFrame] does, restarting the view
 * when its first state was dropped. The returned [DrawnView.view] is the one that drew.
 */
internal fun FakeKarooHost.startDrawnView(
    typeId: String,
    config: ViewConfig,
    timeoutMs: Long,
): DrawnView {
    repeat(DRAW_ATTEMPTS - 1) {
        val view = startView(typeId, config)
        try {
            return DrawnView(view, view.awaitDrawnFrame(timeoutMs, FIRST_STATE_TIMEOUT_MS))
        } catch (_: IllegalStateException) {
            stopView(view)
        }
    }
    val view = startView(typeId, config)
    return DrawnView(view, view.awaitDrawnFrame(timeoutMs))
}

internal fun FakeKarooHost.renderField(
    context: Context,
    typeId: String,
    config: ViewConfig = FIELD_CONFIG,
): View = startDrawnView(typeId, config, 15_000).firstFrame.inflate(context, config)

/**
 * Waits for an open view to draw a frame that satisfies [expected] and returns it inflated. A
 * re-emission of the old state can land before the new one, so the first frame after a change
 * proves nothing.
 */
internal fun ViewRecorder.awaitRendered(
    karoo: FakeKarooRule,
    config: ViewConfig = FIELD_CONFIG,
    expected: (View) -> Boolean,
): View = karoo.awaitValue { frames.last().inflate(karoo.app, config).takeIf(expected) }

/**
 * Starts the extension and waits for the consumers it holds for its whole life: one ride profile
 * consumer for profile discovery, one ride state consumer for the sensor memory, and one of each
 * for the debug log's Karoo context. They register after connecting, in any order, so a consumer
 * count taken before all five land would never come back down.
 */
internal fun FakeKarooRule.startBarberfish(): FakeKarooHost {
    val host = host<BarberfishExtension>()
    awaitValue {
        val params = system.consumerParams
        true.takeIf {
            params.count { it is RideState.Params } == 2 &&
                params.count { it is ActiveRideProfile.Params } == 2 &&
                params.count { it is UserProfile.Params } == 1
        }
    }
    return host
}

internal fun FakeKarooRule.save(config: GradeMapConfig) = runBlocking {
    app.saveGradeMapConfig(config)
}

internal fun FakeKarooRule.save(config: KarooFilesConfig) = runBlocking {
    app.saveKarooFilesConfig(config)
}

internal fun FakeKarooRule.awaitTrue(condition: () -> Boolean) = awaitValue {
    true.takeIf { condition() }
}

/**
 * The extension keeps one process-wide DataStore and one sensor memory, which Robolectric reuses
 * across tests.
 */
internal fun clearBarberfishSettings(context: Context) {
    runBlocking { context.dataStore.edit { it.clear() } }
    SensorMemory.live.clear()
}

/** Routes run east along the equator, so longitude maps straight to metres from the start. */
internal fun metresEast(lng: Double): Double = lng * RouteFixtures.M_PER_DEG

internal fun lngAt(metres: Double): Double = metres / RouteFixtures.M_PER_DEG

/** A 4 km route: flat, a steady 8% climb from 1 to 2 km, then flat again. */
internal fun climbRoute(): TestRoute {
    val elevation =
        RouteFixtures.encodeElevation(
            listOf(0f to 100f, 1_000f to 100f, 2_000f to 180f, 3_000f to 180f, 4_000f to 180f)
        )
    return TestRoute(RouteFixtures.straight(lengthM = 4_000.0, stepM = 100.0), elevation, 4_000.0)
}

/** The same road, flat all the way: one colour run where the climb route has five. */
internal fun flatRoute(): TestRoute =
    TestRoute(
        RouteFixtures.straight(lengthM = 4_000.0, stepM = 100.0),
        RouteFixtures.flatElevation(4_000.0),
        4_000.0,
    )

internal class TestRoute(
    private val points: List<LatLng>,
    private val elevationPolyline: String,
    private val lengthM: Double,
) {
    /** The sticky state the ride app sends while following this route. */
    fun navigating(rejoinPolyline: String? = null, rejoinDistance: Double? = null) =
        OnNavigationState.NavigationState.NavigatingRoute(
            routePolyline = RouteFixtures.encoded(points),
            routeDistance = lengthM,
            routeElevationPolyline = elevationPolyline,
            rejoinPolyline = rejoinPolyline,
            rejoinDistance = rejoinDistance,
            name = "Test route",
            reversed = false,
            breadcrumb = false,
            pois = emptyList(),
            climbs = emptyList(),
        )
}

/** Metres east of the start where this polyline begins and ends. */
internal fun ShowPolyline.spanM(): ClosedFloatingPointRange<Double> {
    val points = decodePolyline(encodedPolyline)
    return metresEast(points.first().second)..metresEast(points.last().second)
}

internal fun MapRecorder.visibleFills(): Map<String, ShowPolyline> =
    visiblePolylines().filterKeys { !it.endsWith(CASING_SUFFIX) }

internal fun MapRecorder.visibleChevrons(): List<Symbol.Icon> =
    visibleSymbols().values.filterIsInstance<Symbol.Icon>()

/**
 * Waits for the first draw of a route. A restack sends the casings, settles for 500 ms, then sends
 * the fills, so the wait is on a fill and a quiet period longer than one settle.
 */
internal fun MapRecorder.awaitDrawn(karoo: FakeKarooRule) {
    karoo.awaitValue { visibleFills().takeIf { it.isNotEmpty() } }
    awaitQuiet(quietMs = 800, timeoutMs = 15_000)
}

/**
 * Layer ids still on the map after the sessions ran in order. The ride app keeps drawn layers
 * across map sessions, but each recorder only knows its own, so replay them together.
 */
internal fun paintedAfter(vararg sessions: MapRecorder): Pair<Set<String>, Set<String>> {
    val polylines = linkedSetOf<String>()
    val symbols = linkedSetOf<String>()
    sessions
        .flatMap { it.items }
        .forEach { effect ->
            when (effect) {
                is ShowPolyline -> polylines += effect.id
                is HidePolyline -> polylines -= effect.id
                is ShowSymbols -> symbols += effect.symbols.map { it.id }
                is HideSymbols -> symbols -= effect.symbolIds.toSet()
            }
        }
    return polylines to symbols
}
