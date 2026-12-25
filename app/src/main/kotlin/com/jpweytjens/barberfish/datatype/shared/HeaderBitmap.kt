package com.jpweytjens.barberfish.datatype.shared

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.collection.LruCache
import io.hammerhead.karooext.models.ViewConfig
import kotlin.math.roundToInt

/** The paint header labels are drawn with, so a width measured with it is the width drawn. */
internal fun headerPaint(fontSizePx: Float): TextPaint =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("ibm-plex-sans-condensed", Typeface.NORMAL)
        textSize = fontSizePx
    }

/**
 * Height in px a header label reserves for [maxLines] lines of [paint] at [lineSpacingMult]:
 * `lineH + (maxLines − 1) × round(lineH × mult)`, with `lineH` from `Paint.getFontMetricsInt`.
 * [renderHeaderBitmap] draws into exactly this height.
 */
internal fun headerReservedHeightPx(paint: Paint, maxLines: Int, lineSpacingMult: Float): Int {
    val fm = paint.fontMetricsInt
    val lineHeight = fm.descent - fm.ascent
    return lineHeight + (maxLines - 1) * (lineHeight * lineSpacingMult).roundToInt()
}

/**
 * Everything a header bitmap is drawn from. [renderHeaderBitmap] reads nothing else, so the spec is
 * also a complete cache key for [headerBitmap].
 */
data class HeaderSpec(
    val text: String,
    val fontSizePx: Float,
    val maxLines: Int,
    val availableWidthPx: Int,
    val color: Int,
    val alignment: ViewConfig.Alignment,
    val lineSpacingMult: Float,
    val translationYPx: Int = 0,
)

// A header is the same on every update of a field, so it is drawn once per spec. Sized for every
// header on screen at once (fields, HUD slots, config previews); an entry is one cell-wide bitmap,
// about 20-40 KB. Cached bitmaps are shared: never draw into or recycle one.
private const val HEADER_CACHE_ENTRIES = 48
private val headerBitmaps = LruCache<HeaderSpec, Bitmap>(HEADER_CACHE_ENTRIES)

/** The header bitmap for [spec], drawn on first use and shared after. */
fun headerBitmap(spec: HeaderSpec): Bitmap =
    headerBitmaps[spec] ?: renderHeaderBitmap(spec).also { headerBitmaps.put(spec, it) }

/**
 * Render an all-caps header [text] into an `ARGB_8888` bitmap that reproduces the native header:
 * `lines=[maxLines]`, font padding off, per-layout [lineSpacingMult] (0.6 in 2-col 5-row cells, 0.7
 * elsewhere). The reservation is the TextView height `lineH + (maxLines − 1) × round(lineH × mult)`
 * with `lineH` from `Paint.getFontMetricsInt`; shorter text centers in it (gravity center_vertical)
 * and [translationYPx] shifts the block (−3 px at 5-row Large). `density = DENSITY_NONE` so
 * RemoteViews renders 1:1.
 */
private fun renderHeaderBitmap(spec: HeaderSpec): Bitmap {
    val text = spec.text
    val fontSizePx = spec.fontSizePx
    val maxLines = spec.maxLines
    val availableWidthPx = spec.availableWidthPx
    val color = spec.color
    val alignment = spec.alignment
    val lineSpacingMult = spec.lineSpacingMult
    val translationYPx = spec.translationYPx
    val paint = headerPaint(fontSizePx).apply { this.color = color }
    val width = availableWidthPx.coerceAtLeast(1)
    val upper = text.uppercase()
    val align =
        when (alignment) {
            ViewConfig.Alignment.LEFT -> Layout.Alignment.ALIGN_NORMAL
            ViewConfig.Alignment.CENTER -> Layout.Alignment.ALIGN_CENTER
            ViewConfig.Alignment.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
        }

    val layout =
        StaticLayout.Builder.obtain(upper, 0, upper.length, paint, width)
            .setAlignment(align)
            .setLineSpacing(0f, lineSpacingMult)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

    val reservedHeight = headerReservedHeightPx(paint, maxLines, lineSpacingMult)
    val bitmapHeight = maxOf(reservedHeight, layout.height).coerceAtLeast(1)

    val bitmap = Bitmap.createBitmap(width, bitmapHeight, Bitmap.Config.ARGB_8888)
    bitmap.density = Bitmap.DENSITY_NONE
    val canvas = Canvas(bitmap)
    // A negative translation may clip the top of the first line's ascent area;
    // native clips identically at the cell edge and cap tops sit well below it.
    val centerOffset = ((reservedHeight - layout.height) / 2f).coerceAtLeast(0f)
    canvas.translate(0f, centerOffset + translationYPx)
    layout.draw(canvas)
    return bitmap
}
