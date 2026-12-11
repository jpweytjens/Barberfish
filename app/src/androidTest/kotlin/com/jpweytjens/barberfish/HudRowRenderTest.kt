package com.jpweytjens.barberfish

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.widget.RemoteViews
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.shared.remoteViewsToBitmap
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.aidl.IHandler
import io.hammerhead.karooext.internal.Emitter
import io.hammerhead.karooext.internal.ViewEmitter
import io.hammerhead.karooext.models.ViewConfig
import io.hammerhead.karooext.models.ViewEvent
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders the HUD and the compact HUD through their own view start, profile strip included, in the
 * cells a K3 gives them on the map page, and writes the pair side by side for adb pull:
 *
 * adb pull /sdcard/Android/data/com.jpweytjens.barberfish/files/hud_rows
 *
 * Drive with the manual `am instrument` flow (see scripts/render_previews.sh), never
 * `connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class HudRowRenderTest {
    // Cells logged on a K3 (density 1.875) for one HUD row on the map page, in a ride:
    // graphical 115.2 dp tall, non-graphical 102.4 dp, both 478 px wide and 18 grid rows.
    private val graphical = hudConfig(heightPx = 216)
    private val compact = hudConfig(heightPx = 192)

    private fun hudConfig(heightPx: Int) =
        ViewConfig(
            gridSize = 60 to 18,
            viewSize = 478 to heightPx,
            textSize = 77,
            alignment = ViewConfig.Alignment.RIGHT,
            boundariesEnabled = false,
            preview = true,
        )

    @Test
    fun theCompactHudKeepsItsProfileStrip() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context =
            instrumentation.targetContext.let {
                val night =
                    Configuration(it.resources.configuration).apply {
                        uiMode =
                            (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                                Configuration.UI_MODE_NIGHT_YES
                    }
                it.createConfigurationContext(night)
            }
        val karooSystem = KarooSystemService(context)
        val connected = CountDownLatch(1)
        karooSystem.connect { connected.countDown() }
        assertTrue("Karoo system did not connect", connected.await(15, TimeUnit.SECONDS))
        val moving = MutableStateFlow(null)
        val hud = HUDField(karooSystem, moving, HUDField.TYPE_ID)
        val compactHud = HUDField(karooSystem, moving, HUDField.COMPACT_TYPE_ID)

        val hudFrames = CopyOnWriteArrayList<RemoteViews>()
        val compactFrames = CopyOnWriteArrayList<RemoteViews>()
        val hudEmitter = ViewEmitter(context.packageName, recorder(hudFrames), IgnoredEvents())
        val compactEmitter =
            ViewEmitter(context.packageName, recorder(compactFrames), IgnoredEvents())
        // Started together, the two preview cycles show the same values when captured.
        hud.startView(context, graphical, hudEmitter)
        compactHud.startView(context, compact, compactEmitter)
        // The placeholder goes out at once; the first drawn frame, strip included, about 2.5 s on.
        Thread.sleep(FIRST_FRAME_WAIT_MS)
        hudEmitter.cancel()
        compactEmitter.cancel()
        assertTrue("HUD drew no frame after its placeholder", hudFrames.size >= 2)
        assertTrue("Compact HUD drew no frame after its placeholder", compactFrames.size >= 2)

        lateinit var hudBitmap: Bitmap
        lateinit var compactBitmap: Bitmap
        instrumentation.runOnMainSync {
            hudBitmap = draw(hudFrames.last(), graphical, context)
            compactBitmap = draw(compactFrames.last(), compact, context)
        }
        val outDir = File(context.getExternalFilesDir(null), "hud_rows").apply { mkdirs() }
        write(hudBitmap, File(outDir, "hud.png"))
        write(compactBitmap, File(outDir, "hud_compact.png"))
        write(sideBySide(hudBitmap, compactBitmap), File(outDir, "hud_vs_compact.png"))

        val stripPx = context.resources.getDimensionPixelSize(R.dimen.hud_sparkline_height)
        val hudStrip = litFraction(hudBitmap, stripPx)
        val compactStrip = litFraction(compactBitmap, stripPx)
        assertTrue(
            "Compact HUD strip is $compactStrip lit against $hudStrip for the HUD",
            compactStrip >= hudStrip / 2,
        )
    }

    private fun recorder(frames: MutableList<RemoteViews>): IHandler =
        object : IHandler.Stub() {
            override fun onNext(bundle: Bundle) {
                bundle.classLoader = RemoteViews::class.java.classLoader
                // The one-argument form: the K3 runs API 32.
                @Suppress("DEPRECATION")
                bundle.getParcelable<RemoteViews>(VIEW_KEY)?.let(frames::add)
            }

            override fun onError(message: String?) = Unit

            override fun onComplete() = Unit
        }

    /** View events (the header setting) are not drawn here; only the cancel hook matters. */
    private class IgnoredEvents : Emitter<ViewEvent> {
        private var cancellable: (() -> Unit)? = null

        override fun onNext(t: ViewEvent) = Unit

        override fun onError(t: Throwable) = Unit

        override fun onComplete() = Unit

        override fun setCancellable(cancellable: () -> Unit) {
            this.cancellable = cancellable
        }

        override fun cancel() {
            cancellable?.invoke()
        }
    }

    private fun draw(
        rv: RemoteViews,
        config: ViewConfig,
        context: android.content.Context,
    ): Bitmap {
        val rendered =
            remoteViewsToBitmap(rv, config.viewSize.first, config.viewSize.second, context)
        // Flattened onto the dark page, as the Karoo shows it.
        return Bitmap.createBitmap(rendered.width, rendered.height, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).apply {
                drawColor(Color.BLACK)
                drawBitmap(rendered, 0f, 0f, null)
            }
        }
    }

    /** Share of the bottom [stripPx] rows that is not black: the drawn part of the strip. */
    private fun litFraction(bitmap: Bitmap, stripPx: Int): Float {
        val top = bitmap.height - stripPx
        var lit = 0
        for (y in top until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val c = bitmap.getPixel(x, y)
                if (Color.red(c) + Color.green(c) + Color.blue(c) > LIT_THRESHOLD) lit++
            }
        }
        return lit.toFloat() / (stripPx * bitmap.width)
    }

    /** The HUD over the compact HUD, top-aligned, with a gap, so the row heights compare. */
    private fun sideBySide(top: Bitmap, bottom: Bitmap): Bitmap =
        Bitmap.createBitmap(
                maxOf(top.width, bottom.width),
                top.height + GAP_PX + bottom.height,
                Bitmap.Config.ARGB_8888,
            )
            .apply {
                Canvas(this).apply {
                    drawColor(Color.DKGRAY)
                    drawBitmap(top, 0f, 0f, null)
                    drawBitmap(bottom, 0f, (top.height + GAP_PX).toFloat(), null)
                }
            }

    private fun write(bitmap: Bitmap, file: File) {
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        const val VIEW_KEY = "view"
        const val FIRST_FRAME_WAIT_MS = 8_000L
        const val LIT_THRESHOLD = 60
        const val GAP_PX = 8
    }
}
