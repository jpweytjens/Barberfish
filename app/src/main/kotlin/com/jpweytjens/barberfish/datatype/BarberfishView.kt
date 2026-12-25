package com.jpweytjens.barberfish.datatype

import android.content.Context
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.ColorConfig
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.MutedTextGrey
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.color.fieldFillArgb
import com.jpweytjens.barberfish.color.isNightMode
import com.jpweytjens.barberfish.color.toColorConfig
import com.jpweytjens.barberfish.datatype.shared.ASCENT_MARKER
import com.jpweytjens.barberfish.datatype.shared.CellSizing
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.HeaderSpec
import com.jpweytjens.barberfish.datatype.shared.WIDEST_DISTANCE
import com.jpweytjens.barberfish.datatype.shared.fontSizeForCell
import com.jpweytjens.barberfish.datatype.shared.headerBitmap
import com.jpweytjens.barberfish.datatype.shared.headerPaint
import com.jpweytjens.barberfish.datatype.shared.renderTwoRowValueBitmap
import com.jpweytjens.barberfish.datatype.shared.renderValueBitmap
import com.jpweytjens.barberfish.datatype.shared.valuePaint
import com.jpweytjens.barberfish.wind.WIND_ARROW_GAP_DP
import com.jpweytjens.barberfish.wind.WIND_REFERENCE_TEXT
import com.jpweytjens.barberfish.wind.renderWindArrowValueBitmap
import com.jpweytjens.barberfish.wind.speedWindValueBitmap
import com.jpweytjens.barberfish.wind.windArrowArgb
import com.jpweytjens.barberfish.wind.windArrowBoxPx
import io.hammerhead.karooext.models.ViewConfig
import timber.log.Timber

private const val DEBUG_LAYOUT = false

// Tints header_ref magenta so scripts/measure_alignment.py --probe can
// distinguish Barberfish vs native cells on stacked 1-col mixed pages.
private const val LAYOUT_PROBE_MODE = false
private const val PROBE_MARKER_COLOR = 0xFFFF00FF.toInt()

// Native one-line header band; field_header's XML minHeight carries the same 22dp as a fallback.
internal const val HEADER_BAND_MIN_DP = 22f

// Horizontal chrome between cellWidthPx and the field_label ImageView that the label
// bitmap must not span: field_header paddingStart/End (1dp each) + field_label
// marginStart (1dp). Rendering the bitmap wider than the view makes scaleType=center
// crop it, clipping right-aligned labels on the right.
private const val HEADER_LABEL_CHROME_DP = 3f

/**
 * A field's views. [onValueSize] hears the size the value is drawn at, in sp, each render that
 * draws a single-row value.
 */
fun barberfishFieldRemoteViews(
    field: FieldState,
    alignment: ViewConfig.Alignment,
    colorMode: ZoneColorMode,
    sizing: CellSizing,
    preview: Boolean,
    opaque: Boolean,
    context: Context,
    onValueSize: ((sp: Int) -> Unit)? = null,
): RemoteViews {
    val dm = context.resources.displayMetrics
    val paddingHPx = (sizing.paddingH.value * dm.density).toInt()
    val displayLabel = field.label.replace("\n", " ")
    val isNightMode = context.isNightMode()
    val colors = field.color.toColorConfig(colorMode, isNightMode, field.liveIcon)
    val rv =
        makeFieldRemoteViews(
            field,
            displayLabel,
            alignment,
            colors,
            sizing,
            paddingHPx,
            context,
            onValueSize,
        )

    // Background colour (zone / threshold / grade coloring in BACKGROUND mode), else the fill
    rv.setInt(
        R.id.field_root,
        "setBackgroundColor",
        fieldFillArgb(colors.background, isNightMode, opaque),
    )

    // Corner radius for config-screen preview (API 31+ / Karoo 3 is API 33)
    if (preview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        rv.setViewOutlinePreferredRadius(R.id.field_root, 12f, TypedValue.COMPLEX_UNIT_DIP)
        rv.setBoolean(R.id.field_root, "setClipToOutline", true)
    }

    return rv
}

// Show speed adds one path to the value chain. LongMethod is already baselined for this function;
// the annotation changes the signature the baseline matches on, so it is suppressed here too.
@Suppress("CyclomaticComplexMethod", "LongMethod")
private fun makeFieldRemoteViews(
    field: FieldState,
    displayLabel: String,
    alignment: ViewConfig.Alignment,
    colors: ColorConfig,
    sizing: CellSizing,
    paddingHPx: Int,
    context: Context,
    onValueSize: ((sp: Int) -> Unit)?,
): RemoteViews {
    val dm = context.resources.displayMetrics
    val density = dm.density
    val layoutRes = layoutRes(alignment, sizing.valueTranslationDp)
    val cellWidthPx =
        sizing.cellWidthPxOverride?.let { it - 2 * paddingHPx }
            ?: (dm.widthPixels.toFloat() * sizing.colSpan / 60f - 2 * paddingHPx)
    // Match the native Karoo fields, which always show a dot decimal regardless of locale.
    // Value strings are numeric/time only (no grouping separators), so the only comma a
    // locale can introduce is the decimal separator — safe to normalize to a dot here, the
    // single point every field value (standalone, HUD slot, preview) flows through.
    val valueText = field.primary.replace(',', '.')
    val bitmapHeightPx = (sizing.valueBitmapHeightDp * density).toInt()
    // The wind arrow takes a square box on the left, sized once here for the number's width and
    // the drawing; the number gets the rest and shrinks only if that is not enough.
    // The arrow centres on full-size digits, so a shrunk number does not move it either.
    val windGapPx = (WIND_ARROW_GAP_DP * density).toInt()
    val fullSizePaint = valuePaint(sizing.valueFontSizeBase * density)
    val arrowBoxPx =
        windArrowBoxPx(
            bitmapHeightPx,
            cellWidthPx,
            fullSizePaint.measureText(WIND_REFERENCE_TEXT),
            windGapPx,
        )
    val digitHeightPx = Rect().also { fullSizePaint.getTextBounds("0", 0, 1, it) }.height()
    val valueWidthPx =
        if (field.windArrowDeg != null) cellWidthPx - arrowBoxPx - windGapPx else cellWidthPx
    val (fontSp, _) =
        fontSizeForCell(
            valueText,
            sizing.valueFontSizeBase,
            valueWidthPx.coerceAtLeast(1f),
            density,
            wrapThresholdSp = sizing.wrapThresholdSp,
        )

    if (DEBUG_LAYOUT) {
        Timber.d(
            "makeFieldRemoteViews: label='$displayLabel' text='${field.primary}'" +
                " fontSp=$fontSp valueFontSizeBase=${sizing.valueFontSizeBase}" +
                " cellWidthPx=$cellWidthPx" +
                " headerFontSp=${sizing.headerFontSize.value} headerIconSizeDp=${sizing.headerIconSize.value}" +
                " alignment=$alignment paddingHPx=$paddingHPx"
        )
    }

    val rv = RemoteViews(context.packageName, layoutRes)

    if (DEBUG_LAYOUT) {
        rv.setInt(R.id.field_header, "setBackgroundColor", 0x55FF0000.toInt()) // red: header
        rv.setInt(R.id.field_value, "setBackgroundColor", 0x5500FF00.toInt()) // green: value
    }

    rv.setViewPadding(R.id.field_root, paddingHPx, 0, paddingHPx, 0)

    val labelLines =
        applyHeaderChrome(
            rv,
            field,
            displayLabel,
            alignment,
            colors,
            sizing,
            density,
            cellWidthPx,
        )

    val valueBitmap =
        if (field.speedRow != null) {
            // Wind slot with Show speed: speed over the wind.
            speedWindValueBitmap(
                field.speedRow,
                field,
                valueText,
                bitmapHeightPx,
                arrowBoxPx,
                cellWidthPx,
                colors,
                alignment,
                context,
            )
        } else if (field.windArrowDeg != null) {
            renderWindArrowValueBitmap(
                angleDeg = field.windArrowDeg,
                text = valueText,
                fontSizePx = fontSp * density,
                bitmapHeightPx = bitmapHeightPx,
                arrowBoxPx = arrowBoxPx,
                digitHeightPx = digitHeightPx.toFloat(),
                cellWidthPx = cellWidthPx,
                textColor = colors.valueText.toArgb(),
                arrowColor = colors.windArrowArgb(field.color),
                alignment = alignment,
                context = context,
            )
        } else if (field.secondary != null) {
            // Two stacked rows share the single-row value height (same footprint as the numeric
            // fields); the renderer splits it into two equal bands and sizes the font to fit. Each
            // row gets an inline icon, grey so the numbers stand out: the route glyph before the
            // distance and the ascent arrow before the climb (the row carrying the ASCENT_MARKER
            // prefix).
            fun glyph(res: Int) =
                ContextCompat.getDrawable(context, res)
                    ?.mutate()
                    ?.apply { setTint(MutedTextGrey.toArgb()) }
                    ?.toBitmap(bitmapHeightPx, bitmapHeightPx)
            val arrowGlyph = glyph(R.drawable.ic_arrow_outward)
            val routeGlyph = glyph(R.drawable.ic_route)
            val primaryIsClimb = field.primary.startsWith(ASCENT_MARKER)
            renderTwoRowValueBitmap(
                row1 = valueText,
                row2 = field.secondary.replace(',', '.'),
                bitmapHeightPx = bitmapHeightPx,
                cellWidthPx = cellWidthPx,
                color = colors.valueText.toArgb(),
                alignment = alignment,
                row1Icon = if (primaryIsClimb) arrowGlyph else routeGlyph,
                row2Icon = if (primaryIsClimb) routeGlyph else arrowGlyph,
                columnText = WIDEST_DISTANCE,
            )
        } else {
            if (field.color !is FieldColor.StreamState) onValueSize?.invoke(fontSp)
            renderValueBitmap(
                text = valueText,
                fontSizePx = fontSp * density,
                bitmapHeightPx = bitmapHeightPx,
                cellWidthPx = cellWidthPx,
                color = colors.valueText.toArgb(),
                alignment = alignment,
            )
        }
    rv.setImageViewBitmap(R.id.field_value, valueBitmap)

    // Stream state overlay (Searching / NotAvailable / Idle) replaces field_value. Every state
    // shares one size: the largest at which "No GPS signal", the widest state kept on one line,
    // fits on one line in the overlay's font (fontFamily in the field layouts). A wider state
    // wraps to the layout's second line.
    if (field.color is FieldColor.StreamState) {
        rv.setViewVisibility(R.id.field_value, View.GONE)
        rv.setViewVisibility(R.id.stream_state_tv, View.VISIBLE)
        rv.setTextViewText(R.id.stream_state_tv, field.primary)
        rv.setTextColor(R.id.stream_state_tv, colors.valueText.toArgb())
        rv.setTextViewTextSize(
            R.id.stream_state_tv,
            TypedValue.COMPLEX_UNIT_SP,
            streamStateTextSp(sizing, cellWidthPx, density),
        )
        // Top: the reserved max-lines header band (labelLines is the layout's reserved
        // line count, not the rendered count), so the placeholder keeps its place whether
        // the label takes one line or two. Bottom: 6dp, which nudges the centered
        // placeholder up by half that.
        val actualHeaderPx =
            placeholderTopPaddingPx(sizing.headerFontSize.value, labelLines, density)
        rv.setViewPadding(R.id.stream_state_tv, 0, actualHeaderPx, 0, (6 * density).toInt())
    } else {
        rv.setViewVisibility(R.id.field_value, View.VISIBLE)
        rv.setViewVisibility(R.id.stream_state_tv, View.GONE)
    }

    return rv
}

/**
 * Top padding (px) that places the stream-state placeholder below a header of [lines] lines at
 * [headerFontSizeSp], floored at 22 dp. The two-line factor 1.7 is tuned for the placeholder's
 * position, not taken from the drawn header; for the height of the header as drawn, use
 * `sparklineHeaderPx`.
 */
private fun placeholderTopPaddingPx(headerFontSizeSp: Float, lines: Int, density: Float): Int {
    val paint =
        Paint().apply {
            typeface = Typeface.create("ibm-plex-sans-condensed", Typeface.NORMAL)
            textSize = headerFontSizeSp * density
        }
    val fm = paint.fontMetrics
    val lineHeight = fm.descent - fm.ascent // ascent is negative
    // The 0.7 line spacing adds height between lines only, so one line keeps its height.
    val factor = if (lines == 1) 1.0f else 1.7f // 1 + 0.7 for 2 lines
    val textHeight = (factor * lineHeight).toInt()
    val minHeightPx = (22 * density).toInt()
    return maxOf(textHeight, minHeightPx)
}

/**
 * Text size shared by every stream-state placeholder, numeric and graphical: the largest at which
 * "No GPS signal" fits on one line in the placeholders' font (fontFamily in the layouts).
 */
internal fun streamStateTextSp(
    sizing: CellSizing,
    cellWidthPx: Float,
    density: Float,
): Float {
    val (stateFont, _) =
        fontSizeForCell(
            FieldState.noGps().primary,
            sizing.valueFontSizeBase,
            cellWidthPx,
            density,
            wrapThresholdSp = 0,
            paint =
                Paint().apply {
                    typeface = Typeface.create("ibm-plex-sans-condensed", Typeface.NORMAL)
                },
        )
    return stateFont.coerceAtMost(19).toFloat()
}

/**
 * Applies the Barberfish field header (icon[s] + label) to [rv], sized from [sizing]. Shared by the
 * numeric field layout and the graphical (sparkline) field layout, which use the same header view
 * ids. Returns the layout's reserved label line count, used to anchor the stream-state overlay
 * below the header band.
 */
/**
 * Header label size in a HUD slot whose label may span [labelAvailableWidthPx], measured as
 * [renderHeaderBitmap] draws it: uppercase, in [headerPaint].
 */
internal fun hudHeaderFontSp(
    displayLabel: String,
    sizing: CellSizing,
    labelAvailableWidthPx: Float,
    density: Float,
): Int =
    fontSizeForCell(
            displayLabel.uppercase(),
            sizing.headerFontSize.value.toInt(),
            labelAvailableWidthPx,
            density,
            wrapThresholdSp = sizing.wrapThresholdSp,
            paint = headerPaint(0f),
        )
        .first

internal fun applyHeaderChrome(
    rv: RemoteViews,
    field: FieldState,
    displayLabel: String,
    alignment: ViewConfig.Alignment,
    colors: ColorConfig,
    sizing: CellSizing,
    density: Float,
    cellWidthPx: Float,
): Int {
    val labelArgb = colors.headerText.toArgb()
    val numIcons =
        if (!sizing.showIcons) 0
        else (if (field.iconRes != null) 1 else 0) + (if (field.secondaryIconRes != null) 1 else 0)
    val iconWidthPx =
        if (numIcons > 0)
            (numIcons * sizing.headerIconSize.value + sizing.headerIconLabelGap.value) * density
        else 0f
    val labelAvailableWidthPx = cellWidthPx - iconWidthPx - HEADER_LABEL_CHROME_DP * density

    // header_ref's bottom is the top of baseline_box, the region the value is centred in. Its
    // height is not the drawn header's: it is tuned so the centred value bitmap lands where native
    // draws its value (site/pages/rendering.md, "Keeping the value in place").
    val headerMinHeightPx = (sizing.headerMinHeightDp * density).toInt()
    rv.setInt(R.id.header_ref, "setMinimumHeight", headerMinHeightPx)

    if (LAYOUT_PROBE_MODE) {
        rv.setViewVisibility(R.id.header_ref, View.VISIBLE)
        rv.setInt(R.id.header_ref, "setBackgroundColor", PROBE_MARKER_COLOR)
    }

    // HUD slots size labels dynamically from headerFontSize, measured as drawn (capitals, in
    // headerPaint); regular cells use the per-layout values from sizing.
    val labelFontSp: Float
    val labelLines = sizing.labelMaxLines
    if (sizing.colSpan < 30) {
        labelFontSp =
            hudHeaderFontSp(displayLabel, sizing, labelAvailableWidthPx, density).toFloat()
    } else {
        labelFontSp = sizing.headerFontSize.value
    }
    val headerBitmap =
        headerBitmap(
            HeaderSpec(
                text = displayLabel,
                fontSizePx = labelFontSp * density,
                maxLines = labelLines,
                availableWidthPx = labelAvailableWidthPx.toInt().coerceAtLeast(1),
                color = labelArgb,
                alignment = alignment,
                lineSpacingMult = sizing.headerLineSpacingMult,
                translationYPx = sizing.headerTranslationPx,
            )
        )
    rv.setImageViewBitmap(R.id.field_label, headerBitmap)
    // Native header band = max(22dp, text block); centering field_label inside it
    // (field_header gravity=center_vertical) reproduces native's centered header.
    val headerBandPx = maxOf((HEADER_BAND_MIN_DP * density).toInt(), headerBitmap.height)
    rv.setInt(R.id.field_header, "setMinimumHeight", headerBandPx)

    // Icons
    val gapPx = (sizing.headerIconLabelGap.value * density).toInt()
    val iconSizePx = (sizing.headerIconSize.value * density).toInt()
    if (sizing.showIcons && field.iconRes != null) {
        rv.setViewVisibility(R.id.field_icon, View.VISIBLE)
        rv.setImageViewResource(R.id.field_icon, field.iconRes)
        rv.setInt(R.id.field_icon, "setColorFilter", colors.iconTint.toArgb())
        rv.setInt(R.id.field_icon, "setMaxWidth", iconSizePx)
        rv.setInt(R.id.field_icon, "setMaxHeight", iconSizePx)
    } else {
        rv.setViewVisibility(R.id.field_icon, View.GONE)
    }
    if (sizing.showIcons && field.secondaryIconRes != null) {
        rv.setViewVisibility(R.id.field_icon_secondary, View.VISIBLE)
        rv.setImageViewResource(R.id.field_icon_secondary, field.secondaryIconRes)
        rv.setInt(R.id.field_icon_secondary, "setColorFilter", colors.iconTint.toArgb())
        rv.setInt(R.id.field_icon_secondary, "setMaxWidth", iconSizePx)
        rv.setInt(R.id.field_icon_secondary, "setMaxHeight", iconSizePx)
    } else {
        rv.setViewVisibility(R.id.field_icon_secondary, View.GONE)
    }
    // Gap between icon and label: side depends on alignment (left layout has label before icons)
    if (numIcons > 0) {
        if (alignment == ViewConfig.Alignment.LEFT) {
            rv.setViewPadding(R.id.field_label, 0, 0, gapPx, 0)
        } else {
            rv.setViewPadding(R.id.field_label, gapPx, 0, 0, 0)
        }
    } else {
        rv.setViewPadding(R.id.field_label, 0, 0, 0, 0)
    }
    return labelLines
}

// translationY is baked into the *_neg3 XML variants because
// setTranslationY isn't @RemotableViewMethod on K2 (API 27).
private fun layoutRes(
    alignment: ViewConfig.Alignment,
    translationDp: Int,
): Int =
    when (alignment) {
        ViewConfig.Alignment.RIGHT ->
            if (translationDp == -3) R.layout.barberfish_field_neg3 else R.layout.barberfish_field
        ViewConfig.Alignment.LEFT ->
            if (translationDp == -3) R.layout.barberfish_field_left_neg3
            else R.layout.barberfish_field_left
        ViewConfig.Alignment.CENTER ->
            if (translationDp == -3) R.layout.barberfish_field_center_neg3
            else R.layout.barberfish_field_center
    }
