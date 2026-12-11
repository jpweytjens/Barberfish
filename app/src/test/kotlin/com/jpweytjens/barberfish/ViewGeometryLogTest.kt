package com.jpweytjens.barberfish

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.jpweytjens.barberfish.datatype.barberfishFieldRemoteViews
import com.jpweytjens.barberfish.datatype.shared.FieldColor
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.ValueSizeLog
import com.jpweytjens.barberfish.datatype.shared.toViewSizeConfig
import com.jpweytjens.barberfish.extension.BarberfishExtension
import com.jpweytjens.barberfish.extension.ZoneColorMode
import com.jpweytjens.barberfish.karoo.FIELD_CONFIG
import com.jpweytjens.barberfish.karoo.awaitDrawnFrame
import com.jpweytjens.barberfish.karoo.awaitRendered
import com.jpweytjens.barberfish.karoo.awaitTrue
import com.jpweytjens.barberfish.karoo.clearBarberfishSettings
import com.jpweytjens.barberfish.karoo.fieldValue
import com.jpweytjens.barberfish.karoo.fieldValueVisible
import com.jpweytjens.barberfish.log.LogComponent
import fi.nikosavola.karooext.testing.robolectric.FakeKarooRule
import fi.nikosavola.karooext.testing.robolectric.RobolectricPump
import io.hammerhead.karooext.models.DataPoint
import io.hammerhead.karooext.models.DataType
import kotlin.time.Duration.Companion.seconds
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
import timber.log.Timber

/** Each field's size in the log: the cell it started in, and the value size it draws at. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], instrumentedPackages = ["io.hammerhead.karooext.internal"])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ViewGeometryLogTest {
    @get:Rule val karoo = FakeKarooRule()

    private class Captured : Timber.Tree() {
        val lines = mutableListOf<Pair<String?, String>>()

        @Synchronized
        override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
            lines += tag to message
        }

        @Synchronized
        fun field(prefix: String) = lines.filter {
            it.first == LogComponent.FIELD.key && it.second.startsWith(prefix)
        }
    }

    private val captured = Captured()
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before fun plant() = Timber.plant(captured)

    @After fun uproot() = Timber.uprootAll()

    @Test
    fun starting_a_view_logs_its_cell_once() {
        clearBarberfishSettings(app)
        RobolectricPump.advanceBy(1.seconds)
        karoo.host<BarberfishExtension>().startView("distance", FIELD_CONFIG)
        karoo.awaitTrue { captured.field("view started type=distance ").isNotEmpty() }
        RobolectricPump.advanceBy(1.seconds)
        val started = captured.field("view started type=distance ")
        assertEquals(1, started.size)
        assertEquals(
            "view started type=distance cell=480x200px density=1.0 text_size=30 grid=60x15 " +
                "preview=false",
            started.single().second,
        )
    }

    private fun render(text: String, sizes: ValueSizeLog) {
        val sizeConfig = FIELD_CONFIG.toViewSizeConfig().copy(cellWidthPxOverride = 120f)
        barberfishFieldRemoteViews(
            FieldState(text, "Speed", FieldColor.Default),
            FIELD_CONFIG.alignment,
            ZoneColorMode.TEXT,
            sizeConfig,
            preview = false,
            opaque = false,
            context = app,
            onValueSize = sizes::record,
        )
    }

    @Test
    fun value_size_is_logged_when_it_changes() {
        val sizes = ValueSizeLog("speed")
        render("12.3", sizes)
        render("12.3", sizes)
        assertEquals(1, captured.field("value size type=speed ").size)
        render("123456.7", sizes)
        val logged = captured.field("value size type=speed ")
        assertEquals(2, logged.size)
        val (first, second) = logged.map { it.second.substringAfter("sp=").toInt() }
        assertTrue(logged.toString(), second < first)
    }

    @Test
    fun two_views_of_one_field_at_different_sizes_each_log_their_size_once() {
        clearBarberfishSettings(app)
        RobolectricPump.advanceBy(1.seconds)
        val host = karoo.host<BarberfishExtension>()
        val large = FIELD_CONFIG.copy(textSize = 60)
        val views = listOf(FIELD_CONFIG, large).map { it to host.startView("distance", it) }
        fun distance(meters: Double) =
            karoo.system.setDataPoint(
                DataPoint(DataType.Type.DISTANCE, mapOf(DataType.Field.DISTANCE to meters))
            )

        distance(1_000.0)
        var shown = views.map { (config, view) ->
            view.awaitDrawnFrame(15_000)
            view.awaitRendered(karoo, config) { it.fieldValueVisible() }.fieldValue()
        }
        // Each view renders again at its own size, so a memory they shared would alternate.
        repeat(2) { round ->
            RobolectricPump.advanceBy(1.seconds)
            distance(2_000.0 + round * 1_000.0)
            shown =
                views.zip(shown).map { (pair, before) ->
                    val (config, view) = pair
                    view
                        .awaitRendered(karoo, config) {
                            it.fieldValueVisible() && !it.fieldValue().sameAs(before)
                        }
                        .fieldValue()
                }
        }
        RobolectricPump.advanceBy(1.seconds)

        val logged = captured.field("value size type=distance ")
        assertEquals(logged.toString(), 2, logged.size)
        assertFalse(logged.toString(), logged[0].second == logged[1].second)
    }
}
