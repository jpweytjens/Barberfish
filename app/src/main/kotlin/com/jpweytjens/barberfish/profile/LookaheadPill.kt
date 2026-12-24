package com.jpweytjens.barberfish.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.ConvertType
import com.jpweytjens.barberfish.datatype.shared.KAROO_REJOIN_RED
import com.jpweytjens.barberfish.datatype.shared.headerPaint
import io.hammerhead.karooext.models.UserProfile
import kotlin.math.ceil

// Sizes from the approved mockup, in dp: 11 sp text, an arrow as tall as the text, and padding
// of 2 top and bottom, 4 before the arrow, 5 after the text, with 2 between them.
private const val PILL_TEXT_SP = 11f
private const val PILL_PAD_VERTICAL_DP = 2f
private const val PILL_PAD_START_DP = 4f
private const val PILL_PAD_END_DP = 5f
private const val PILL_GAP_DP = 2f

/**
 * Everything a lookahead pill is drawn from: the distance [text], the [fillColor] of the position
 * dot it stands in for, and the screen [density]. Also the cache key for [lookaheadPillBitmap].
 */
data class LookaheadPillSpec(val text: String, val fillColor: Int, val density: Float)

/** The pill's text for [lookahead] in the rider's distance unit: "10 km", "10 mi". */
internal fun lookaheadText(lookahead: Int, profile: UserProfile): String =
    "$lookahead ${ConvertType.DISTANCE.unit(profile)}"

/** White on the rerouting red, black on the yellow and purple dots. */
internal fun pillContentColor(fillColor: Int): Int =
    if (fillColor == KAROO_REJOIN_RED.toArgb()) Color.WHITE else Color.BLACK

// A pill is one of a few distances in one of three colours. Cached bitmaps are shared: never draw
// into or recycle one.
private const val PILL_CACHE_ENTRIES = 16
private val pillBitmaps = LruCache<LookaheadPillSpec, Bitmap>(PILL_CACHE_ENTRIES)

/** The pill bitmap for [spec], drawn on first use and shared after. */
fun lookaheadPillBitmap(context: Context, spec: LookaheadPillSpec): Bitmap =
    pillBitmaps[spec] ?: renderPill(context, spec).also { pillBitmaps.put(spec, it) }

/**
 * A fully rounded pill in [LookaheadPillSpec.fillColor]: the swap arrow, then the text, in
 * [pillContentColor]. `density = DENSITY_NONE` so RemoteViews renders it 1:1.
 */
private fun renderPill(context: Context, spec: LookaheadPillSpec): Bitmap {
    val d = spec.density
    val content = pillContentColor(spec.fillColor)
    val paint = headerPaint(PILL_TEXT_SP * d).apply { color = content }
    val metrics = paint.fontMetrics
    val textHeight = metrics.descent - metrics.ascent
    val arrowPx = ceil(textHeight).toInt()
    val textWidth = paint.measureText(spec.text)
    val height = ceil(textHeight + 2 * PILL_PAD_VERTICAL_DP * d).toInt()
    val width =
        ceil(PILL_PAD_START_DP * d + arrowPx + PILL_GAP_DP * d + textWidth + PILL_PAD_END_DP * d)
            .toInt()

    val bitmap = createBitmap(width, height)
    bitmap.density = Bitmap.DENSITY_NONE
    val canvas = Canvas(bitmap)
    val radius = height / 2f
    canvas.drawRoundRect(
        RectF(0f, 0f, width.toFloat(), height.toFloat()),
        radius,
        radius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.fillColor },
    )
    val arrowLeft = (PILL_PAD_START_DP * d).toInt()
    val arrowTop = (height - arrowPx) / 2
    ContextCompat.getDrawable(context, R.drawable.ic_swap_horiz)?.mutate()?.apply {
        setTint(content)
        setBounds(arrowLeft, arrowTop, arrowLeft + arrowPx, arrowTop + arrowPx)
        draw(canvas)
    }
    val baseline = (height - textHeight) / 2 - metrics.ascent
    canvas.drawText(spec.text, arrowLeft + arrowPx + PILL_GAP_DP * d, baseline, paint)
    return bitmap
}
