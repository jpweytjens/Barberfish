package com.jpweytjens.barberfish.datatype.shared

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import io.hammerhead.karooext.models.ViewConfig

private const val MIN_BITMAP_HEIGHT_PX = 30
internal const val LETTER_SPACING = -0.04f

/** The paint value text is drawn with, so a width measured with it is the width drawn. */
internal fun valuePaint(fontSizePx: Float): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("relative", Typeface.NORMAL)
        textSize = fontSizePx
        letterSpacing = LETTER_SPACING
    }

/**
 * Prefix glued to the climb value in the stacked Ride Remaining field; rendered as the ascent arrow
 * icon (see [renderTwoRowValueBitmap]).
 */
const val ASCENT_MARKER = "↗ "

// Bitmap height as a fraction of the value font base sp. Sized to the
// visible cap (~0.7 × textSize) plus a small buffer; tight enough to fit
// 5×1's baseline_box without ImageView fitCenter downscaling.
internal const val VALUE_BITMAP_HEIGHT_RATIO = 0.74f

/**
 * Constant bitmap height per layout: `VALUE_BITMAP_HEIGHT_RATIO × valueFontBaseSp × density`.
 *
 * Independent of `fontSizeForCell` shrinks so the baseline stays stable across content-driven font
 * changes.
 */
fun valueBitmapHeightPx(valueFontBaseSp: Int, density: Float): Int {
    val raw = (VALUE_BITMAP_HEIGHT_RATIO * valueFontBaseSp * density).toInt()
    return raw.coerceAtLeast(MIN_BITMAP_HEIGHT_PX)
}

// Fraction of a row's band the digits fill, leaving a small vertical margin so the top row
// doesn't clip against the bitmap's top edge and the rows stay readable.
internal const val TWO_ROW_DIGIT_FILL = 0.95f

// Gap between the two stacked rows.
internal const val TWO_ROW_GAP_PX = 4f

/**
 * Render two stacked value rows into a full-cell-width `ARGB_8888` bitmap. The two rows share the
 * standard single-row value height ([bitmapHeightPx]) split into two equal bands, so the stacked
 * field keeps the same value footprint as the single-row fields. Each row is aligned to the field
 * edge per [alignment] (matching the single-row fields) and vertically centered in its band. The
 * font is sized so a digit fills [TWO_ROW_DIGIT_FILL] of a band, then shrunk to fit the cell width.
 *
 * Each row may carry a leading icon ([row1Icon] / [row2Icon], pre-tinted) drawn inline before its
 * number as [icon][gap][number] — e.g. the route glyph before the distance and the ascent arrow
 * before the climb in Ride Remaining. A row whose text starts with [marker] has the glyph stripped
 * (the icon replaces it); a row with an icon but no marker keeps its full number. Rows without an
 * icon draw their whole string aligned to the field edge. Both rows are expected to be non-empty.
 *
 * The icons share one column, placed as if the wider number were at least as wide as [columnText],
 * so they line up and stay put while the numbers get shorter. That room never shrinks the font: a
 * cell too narrow for it gets a narrower column.
 */
fun renderTwoRowValueBitmap(
    row1: String,
    row2: String,
    bitmapHeightPx: Int,
    cellWidthPx: Float,
    color: Int,
    alignment: ViewConfig.Alignment,
    rowGapPx: Float = TWO_ROW_GAP_PX,
    marker: String = ASCENT_MARKER,
    row1Icon: Bitmap? = null,
    row2Icon: Bitmap? = null,
    columnText: String = "",
): Bitmap {
    val width = cellWidthPx.toInt().coerceAtLeast(1)
    val bandPx = ((bitmapHeightPx - rowGapPx) / 2f).coerceAtLeast(1f)

    fun paintAt(sizePx: Float) = valuePaint(sizePx).apply { this.color = color }

    val bounds = Rect()

    // A row with an icon is drawn as [icon][gap][number], the [marker] glyph stripped: the icon is
    // 1.3x a digit's height and the gap 0.12x the font. Both the width fit and the drawing
    // read it from here, so the fit measures what is drawn.
    class RowUnit(val number: String, val iconPx: Float, val gapPx: Float, val numberPx: Float) {
        val widthPx = iconPx + gapPx + numberPx
    }
    fun rowUnit(text: String, p: Paint): RowUnit {
        val number = if (text.startsWith(marker)) text.removePrefix(marker) else text
        val digitBounds = Rect().also { p.getTextBounds("0", 0, 1, it) }
        return RowUnit(
            number,
            digitBounds.height() * 1.3f,
            p.textSize * 0.12f,
            p.measureText(number),
        )
    }
    fun rowWidth(text: String, icon: Bitmap?, p: Paint): Float =
        if (icon == null) p.measureText(text) else rowUnit(text, p).widthPx

    // Height-fit: a digit fills most of one band (margin avoids top/bottom clipping).
    paintAt(100f).getTextBounds("0", 0, 1, bounds)
    var fontPx =
        if (bounds.height() > 0) 100f * (bandPx * TWO_ROW_DIGIT_FILL) / bounds.height() else bandPx
    // Width-fit: shrink so the wider row, as drawn, fits the cell. Icon and gap scale with the
    // font, so one factor fits the whole row.
    run {
        val p = paintAt(fontPx)
        val needed = maxOf(rowWidth(row1, row1Icon, p), rowWidth(row2, row2Icon, p))
        if (needed > width) fontPx *= width / needed
    }
    val paint = paintAt(fontPx)
    val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    val widestNumberPx = maxOf(rowUnit(row1, paint).numberPx, rowUnit(row2, paint).numberPx)

    val bitmap = Bitmap.createBitmap(width, bitmapHeightPx, Bitmap.Config.ARGB_8888)
    bitmap.density = Bitmap.DENSITY_NONE
    val canvas = Canvas(bitmap)

    // Draw a row vertically centered within the band starting at [bandTop]. With an [icon] it is
    // drawn as [icon][gap][number] (the [marker] glyph stripped if present); otherwise the whole
    // string is drawn aligned to the field edge.
    fun drawRow(text: String, bandTop: Float, icon: Bitmap?) {
        val center = bandTop + bandPx / 2f
        if (icon == null) {
            paint.textAlign =
                when (alignment) {
                    ViewConfig.Alignment.LEFT -> Paint.Align.LEFT
                    ViewConfig.Alignment.CENTER -> Paint.Align.CENTER
                    ViewConfig.Alignment.RIGHT -> Paint.Align.RIGHT
                }
            val xPos =
                when (alignment) {
                    ViewConfig.Alignment.LEFT -> 0f
                    ViewConfig.Alignment.CENTER -> width / 2f
                    ViewConfig.Alignment.RIGHT -> width.toFloat()
                }
            paint.getTextBounds(text, 0, text.length, bounds)
            canvas.drawText(text, xPos, center - (bounds.top + bounds.bottom) / 2f, paint)
            return
        }
        paint.textAlign = Paint.Align.LEFT
        val unit = rowUnit(text, paint)
        paint.getTextBounds(unit.number, 0, unit.number.length, bounds)
        val leadPx = unit.iconPx + unit.gapPx
        val columnPx =
            maxOf(widestNumberPx, paint.measureText(columnText)).coerceAtMost(width - leadPx)
        val iconLeft =
            when (alignment) {
                ViewConfig.Alignment.LEFT -> 0f
                ViewConfig.Alignment.CENTER -> (width - leadPx - columnPx) / 2f
                ViewConfig.Alignment.RIGHT -> width - leadPx - columnPx
            }
        val numberLeft =
            if (alignment == ViewConfig.Alignment.LEFT) leadPx
            else iconLeft + leadPx + columnPx - unit.numberPx
        val iconTop = center - unit.iconPx / 2f
        canvas.drawBitmap(
            icon,
            null,
            RectF(iconLeft, iconTop, iconLeft + unit.iconPx, iconTop + unit.iconPx),
            iconPaint,
        )
        canvas.drawText(
            unit.number,
            numberLeft,
            center - (bounds.top + bounds.bottom) / 2f,
            paint,
        )
    }
    drawRow(row1, 0f, row1Icon)
    drawRow(row2, bandPx + rowGapPx, row2Icon)
    return bitmap
}

/**
 * Render `text` into an `ARGB_8888` bitmap with the baseline pinned to the bitmap's bottom edge
 * (`bounds.bottom` ≈ 0 for digits).
 *
 * `bitmap.density = Bitmap.DENSITY_NONE` so RemoteViews renders at native pixel size with no
 * scaling. Width is clamped to `cellWidthPx`.
 */
fun renderValueBitmap(
    text: String,
    fontSizePx: Float,
    bitmapHeightPx: Int,
    cellWidthPx: Float,
    color: Int,
    alignment: ViewConfig.Alignment,
): Bitmap {
    val paint =
        valuePaint(fontSizePx).apply {
            this.color = color
            textAlign =
                when (alignment) {
                    ViewConfig.Alignment.LEFT -> Paint.Align.LEFT
                    ViewConfig.Alignment.CENTER -> Paint.Align.CENTER
                    ViewConfig.Alignment.RIGHT -> Paint.Align.RIGHT
                }
        }
    val measuredWidth = paint.measureText(text)
    val cellW = cellWidthPx.toInt().coerceAtLeast(1)
    val width = measuredWidth.toInt().coerceIn(1, cellW)

    val bounds = Rect()
    paint.getTextBounds(text, 0, text.length, bounds)
    val baselineY = (bitmapHeightPx - bounds.bottom).toFloat()

    val bitmap = Bitmap.createBitmap(width, bitmapHeightPx, Bitmap.Config.ARGB_8888)
    bitmap.density = Bitmap.DENSITY_NONE
    val canvas = Canvas(bitmap)

    val xPos =
        when (alignment) {
            ViewConfig.Alignment.LEFT -> 0f
            ViewConfig.Alignment.CENTER -> width / 2f
            ViewConfig.Alignment.RIGHT -> width.toFloat()
        }
    canvas.drawText(text, xPos, baselineY, paint)
    return bitmap
}
