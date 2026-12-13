package com.jpweytjens.barberfish

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import com.jpweytjens.barberfish.datatype.BarberfishBase
import com.jpweytjens.barberfish.datatype.shared.ViewLog
import com.jpweytjens.barberfish.datatype.shared.remoteViewsToBitmap
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import io.hammerhead.karooext.models.ViewConfig
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue

/**
 * The Karoo theme a doc render is drawn in. The renders read night mode from the context's
 * configuration, so each mode supplies its own context, and is flattened onto the field background
 * of that theme so the PNGs match the site's light and dark grounds.
 */
enum class RenderMode(val suffix: String, val isNight: Boolean) {
    DAY("day", false),
    NIGHT("night", true);

    val ground: Int
        get() = if (isNight) Color.BLACK else Color.WHITE

    fun context(base: Context): Context {
        val configuration =
            Configuration(base.resources.configuration).apply {
                val night =
                    if (isNight) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
            }
        return base.createConfigurationContext(configuration)
    }
}

// 2-col × 4-row cell on the 480-px K3 screen: gridSize (30, 15), value font
// 94 px / 1.875 density = 50 sp (docs/sdk-findings.md § Native header and value sizing).
val cellConfig =
    ViewConfig(
        gridSize = 30 to 15,
        viewSize = 240 to 160,
        textSize = 50,
        alignment = ViewConfig.Alignment.RIGHT,
        boundariesEnabled = false,
        preview = true,
    )

// The HUD is a full-width strip; give it the whole screen width.
val hudConfig = cellConfig.copy(gridSize = 60 to 15, viewSize = 480 to 160)

class Sample<T>(val type: BarberfishBase<T>, val state: T)

fun <T> renderSample(
    sample: Sample<T>,
    config: ViewConfig,
    design: DataFieldDesignConfig,
    context: Context,
): Bitmap {
    var bitmap: Bitmap? = null
    InstrumentationRegistry.getInstrumentation().runOnMainSync {
        val rv =
            sample.type.renderState(
                sample.state,
                design,
                config,
                context,
                ViewLog(sample.type.typeId),
            )
        bitmap = remoteViewsToBitmap(rv, config.viewSize.first, config.viewSize.second, context)
    }
    return bitmap ?: error("render produced no bitmap for ${sample.type.typeId}")
}

fun flattenOnto(rendered: Bitmap, ground: Int): Bitmap {
    val flattened = Bitmap.createBitmap(rendered.width, rendered.height, Bitmap.Config.ARGB_8888)
    Canvas(flattened).apply {
        drawColor(ground)
        drawBitmap(rendered, 0f, 0f, null)
    }
    return flattened
}

fun hasNonGroundPixel(bitmap: Bitmap, ground: Int): Boolean {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    return pixels.any { it != ground }
}

/** Flattens [rendered] onto the mode's ground and writes `<name>_<mode>.png` to [outDir]. */
fun writeBitmap(rendered: Bitmap, name: String, mode: RenderMode, outDir: File) {
    val flattened = flattenOnto(rendered, mode.ground)
    assertTrue("$name rendered blank", hasNonGroundPixel(flattened, mode.ground))
    FileOutputStream(File(outDir, "${name}_${mode.suffix}.png")).use {
        flattened.compress(Bitmap.CompressFormat.PNG, 100, it)
    }
}

/** Renders [sample] in [mode] and writes it as `<name>_<mode>.png` to [outDir]. */
fun <T> writeRender(
    sample: Sample<T>,
    name: String,
    mode: RenderMode,
    config: ViewConfig,
    design: DataFieldDesignConfig,
    context: Context,
    outDir: File,
) {
    writeBitmap(renderSample(sample, config, design, mode.context(context)), name, mode, outDir)
}
