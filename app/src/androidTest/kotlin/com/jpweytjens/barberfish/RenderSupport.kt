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
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.ViewConfig
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue

/** A metric rider without zones, for renders that need the units but no zone colors. */
internal val metricRider =
    UserProfile(
        weight = 70f,
        preferredUnit =
            UserProfile.PreferredUnit(
                distance = UserProfile.PreferredUnit.UnitType.METRIC,
                elevation = UserProfile.PreferredUnit.UnitType.METRIC,
                temperature = UserProfile.PreferredUnit.UnitType.METRIC,
                weight = UserProfile.PreferredUnit.UnitType.METRIC,
            ),
        maxHr = 190,
        restingHr = 60,
        heartRateZones = emptyList(),
        ftp = 220,
        powerZones = emptyList(),
    )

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

// A K3 data page: the status bar above (0 to 60 px), the page bar below (784 to 800 px), and the
// data area between them split into equal rows. Measured on the screencaps the fixtures in
// androidTest/assets were cropped from.
const val PAGE_WIDTH = 480
const val PAGE_HEIGHT = 800
private const val DATA_TOP = 60
private const val DATA_BOTTOM = 784

/** Top edge and height of row [index] on a page of [rows] equal rows. */
fun pageRow(index: Int, rows: Int): Pair<Int, Int> {
    val top = DATA_TOP + (DATA_BOTTOM - DATA_TOP) * index / rows
    val bottom = DATA_TOP + (DATA_BOTTOM - DATA_TOP) * (index + 1) / rows
    return top to bottom - top
}

/** A rendered cell and where it sits on the page. */
class PlacedRender(val bitmap: Bitmap, val left: Int, val top: Int)

/**
 * A full 480x800 data page in [mode]: the mode's ground, the fixed status and page bars (the
 * Karoo's own, cropped once from screencaps), and each Barberfish cell at its place. Nothing else
 * is drawn, so the page shows only what the device draws.
 */
fun composePage(mode: RenderMode, cells: List<PlacedRender>): Bitmap {
    val assets = InstrumentationRegistry.getInstrumentation().context.assets
    fun asset(name: String) =
        assets.open("${name}_${mode.suffix}.png").use {
            android.graphics.BitmapFactory.decodeStream(it)
        }
    val page = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)
    Canvas(page).apply {
        drawColor(mode.ground)
        for (cell in cells) drawBitmap(cell.bitmap, cell.left.toFloat(), cell.top.toFloat(), null)
        drawBitmap(asset("status_bar"), 0f, 0f, null)
        drawBitmap(asset("page_bar"), 0f, DATA_BOTTOM.toFloat(), null)
    }
    return page
}
