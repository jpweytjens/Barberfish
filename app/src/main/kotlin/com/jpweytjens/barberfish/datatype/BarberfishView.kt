package com.jpweytjens.barberfish.datatype

import android.content.Context
import android.graphics.Bitmap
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
import com.jpweytjens.barberfish.datatype.shared.ASCENT_MARKER
import com.jpweytjens.barberfish.datatype.shared.BarberfishYellow
import com.jpweytjens.barberfish.datatype.shared.ColorConfig
import com.jpweytjens.barberfish.datatype.shared.FieldColor
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.HeaderSpec
import com.jpweytjens.barberfish.datatype.shared.ViewSizeConfig
import com.jpweytjens.barberfish.datatype.shared.WIND_ARROW_GAP_DP
import com.jpweytjens.barberfish.datatype.shared.WIND_REFERENCE_TEXT
import com.jpweytjens.barberfish.datatype.shared.fieldFillArgb
import com.jpweytjens.barberfish.datatype.shared.fontSizeForCell
import com.jpweytjens.barberfish.datatype.shared.headerBitmap
import com.jpweytjens.barberfish.datatype.shared.headerHeightPx
import com.jpweytjens.barberfish.datatype.shared.headerPaint
import com.jpweytjens.barberfish.datatype.shared.headerReservedHeightPx
import com.jpweytjens.barberfish.datatype.shared.isNightMode
import com.jpweytjens.barberfish.datatype.shared.renderTwoRowValueBitmap
import com.jpweytjens.barberfish.datatype.shared.renderValueBitmap
import com.jpweytjens.barberfish.datatype.shared.renderWindArrowValueBitmap
import com.jpweytjens.barberfish.datatype.shared.speedWindValueBitmap
import com.jpweytjens.barberfish.datatype.shared.toColorConfig
import com.jpweytjens.barberfish.datatype.shared.toViewSizeConfig
import com.jpweytjens.barberfish.datatype.shared.valuePaint
import com.jpweytjens.barberfish.datatype.shared.windArrowArgb
import com.jpweytjens.barberfish.datatype.shared.windArrowBoxPx
import com.jpweytjens.barberfish.extension.ZoneColorMode
import io.hammerhead.karooext.models.ViewConfig
import timber.log.Timber

/**
 * Render state for graphical fields: the bitmap, whether to draw the header band, and whether to
 * show the "No route" placeholder in place of the image.
 */
data class SparklineRender(
    val bitmap: Bitmap?,
    val showHeader: Boolean,
    val noRoute: Boolean = false,
    // The lookahead pill's text while it shows after a tap, and the dot colour it wears.
    val pillText: String? = null,
    val dotColor: Int = BarberfishYellow.toArgb(),
)

private const val DEBUG_LAYOUT = false

// Tints header_ref magenta so scripts/measure_alignment.py --probe can
// distinguish Barberfish vs native cells on stacked 1-col mixed pages.
private const val LAYOUT_PROBE_MODE = false
private const val PROBE_MARKER_COLOR = 0xFFFF00FF.toInt()

// Native one-line header band; field_header's XML minHeight carries the same 22dp as a fallback.
private const val HEADER_BAND_MIN_DP = 22f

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
    sizeConfig: ViewSizeConfig,
    preview: Boolean,
    opaque: Boolean,
    context: Context,
    onValueSize: ((sp: Int) -> Unit)? = null,
): RemoteViews {
    val dm = context.resources.displayMetrics
    val paddingHPx = (sizeConfig.paddingH.value * dm.density).toInt()
    val displayLabel = field.label.replace("\n", " ")
    val isNightMode = context.isNightMode()
    val colors = field.color.toColorConfig(colorMode, isNightMode, field.liveIcon)
    val rv =
        makeFieldRemoteViews(
            field,
            displayLabel,
            alignment,
            colors,
            sizeConfig,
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

/**
 * Applies the Barberfish field header (icon + label) to a graphical (sparkline) field's [rv], which
 * shares the header view ids with the numeric layout. The field draws its own header (the native
 * header is disabled via UpdateGraphicConfig), matching the numeric fields. [label] and [iconRes]
 * should be the field's registered name and icon so the header matches the picker.
 */
fun applySparklineHeaderChrome(
    rv: RemoteViews,
    label: String,
    iconRes: Int,
    config: ViewConfig,
    context: Context,
) =
    applySparklineHeaderChrome(
        rv,
        label,
        iconRes,
        config.toViewSizeConfig(),
        config.alignment,
        context,
    )

/**
 * Overload taking a [ViewSizeConfig] directly, for config-screen previews with no live ViewConfig.
 */
fun applySparklineHeaderChrome(
    rv: RemoteViews,
    label: String,
    iconRes: Int,
    sizeConfig: ViewSizeConfig,
    alignment: ViewConfig.Alignment,
    context: Context,
) {
    val dm = context.resources.displayMetrics
    val density = dm.density
    val isNightMode = context.isNightMode()
    val colors = FieldColor.Default.toColorConfig(ZoneColorMode.NONE, isNightMode)
    val paddingHPx = (sizeConfig.paddingH.value * density).toInt()
    val cellWidthPx =
        sizeConfig.cellWidthPxOverride?.let { it - 2 * paddingHPx }
            ?: (dm.widthPixels.toFloat() * sizeConfig.colSpan / 60f - 2 * paddingHPx)
    // Numeric fields inset field_root by paddingHPx (makeFieldRemoteViews); the graphical image
    // stays full-bleed, so inset only the header to align the icon/label with the numeric fields.
    // The +1dp mirrors the header's XML paddingStart/End that the numeric path keeps on top of the
    // root padding.
    val onePx = density.toInt().coerceAtLeast(1)
    rv.setViewPadding(R.id.field_header, paddingHPx + onePx, 0, paddingHPx + onePx, 0)
    val field =
        FieldState(primary = "", label = label, color = FieldColor.Default, iconRes = iconRes)
    applyHeaderChrome(
        rv,
        field,
        label.replace("\n", " "),
        alignment,
        colors,
        sizeConfig,
        density,
        cellWidthPx,
    )
}

/**
 * Shows or hides the "No route" placeholder (sparkline_state_tv) in place of a graphical field's
 * image, in the numeric fields' stream-state text, colour and size.
 */
fun applySparklineNoRoute(rv: RemoteViews, noRoute: Boolean, config: ViewConfig, context: Context) {
    if (!noRoute) {
        rv.setViewVisibility(R.id.sparkline_state_tv, View.GONE)
        rv.setViewVisibility(R.id.sparkline_image, View.VISIBLE)
        return
    }
    val dm = context.resources.displayMetrics
    val density = dm.density
    val sizeConfig = config.toViewSizeConfig()
    val isNightMode = context.isNightMode()
    val colors = FieldColor.StreamState.toColorConfig(ZoneColorMode.NONE, isNightMode)
    val paddingHPx = (sizeConfig.paddingH.value * density).toInt()
    val cellWidthPx =
        sizeConfig.cellWidthPxOverride?.let { it - 2 * paddingHPx }
            ?: (dm.widthPixels.toFloat() * sizeConfig.colSpan / 60f - 2 * paddingHPx)
    rv.setViewVisibility(R.id.sparkline_image, View.GONE)
    rv.setViewVisibility(R.id.sparkline_state_tv, View.VISIBLE)
    rv.setTextViewText(R.id.sparkline_state_tv, FieldState.noRoute().primary)
    rv.setTextColor(R.id.sparkline_state_tv, colors.valueText.toArgb())
    rv.setTextViewTextSize(
        R.id.sparkline_state_tv,
        TypedValue.COMPLEX_UNIT_SP,
        streamStateTextSp(sizeConfig, cellWidthPx, density),
    )
}

/**
 * Height in px the sparkline field's header takes above its image: the label's reserved lines,
 * floored at the one-line band. The same height [applyHeaderChrome] gives `field_header`.
 */
fun sparklineHeaderPx(sizeConfig: ViewSizeConfig, density: Float): Int =
    maxOf(
        (HEADER_BAND_MIN_DP * density).toInt(),
        headerReservedHeightPx(
            headerPaint(sizeConfig.headerFontSize.value * density),
            sizeConfig.labelMaxLines,
            sizeConfig.headerLineSpacingMult,
        ),
    )

/**
 * Pixel size of a graphical field's image region: the full cell width, and the cell height minus
 * the header the field draws. Rendering the sparkline bitmap at exactly this size makes the
 * ImageView's fitXY an identity (no aspect distortion) in any layout. Sized from [config].viewSize
 * — the freshest cell size the field has; clamped so a degenerate viewSize can't yield 0.
 */
fun sparklineImageSize(
    config: ViewConfig,
    context: Context,
    showHeader: Boolean = true,
): Pair<Int, Int> {
    val density = context.resources.displayMetrics.density
    val headerPx = if (showHeader) sparklineHeaderPx(config.toViewSizeConfig(), density) else 0
    val widthPx = config.viewSize.first.coerceAtLeast(1)
    val heightPx = (config.viewSize.second - headerPx).coerceAtLeast(1)
    return widthPx to heightPx
}

// Show speed adds one path to the value chain. LongMethod is already baselined for this function;
// the annotation changes the signature the baseline matches on, so it is suppressed here too.
@Suppress("CyclomaticComplexMethod", "LongMethod")
private fun makeFieldRemoteViews(
    field: FieldState,
    displayLabel: String,
    alignment: ViewConfig.Alignment,
    colors: ColorConfig,
    sizeConfig: ViewSizeConfig,
    paddingHPx: Int,
    context: Context,
    onValueSize: ((sp: Int) -> Unit)?,
): RemoteViews {
    val dm = context.resources.displayMetrics
    val density = dm.density
    val layoutRes = layoutRes(alignment, sizeConfig.valueTranslationDp)
    val cellWidthPx =
        sizeConfig.cellWidthPxOverride?.let { it - 2 * paddingHPx }
            ?: (dm.widthPixels.toFloat() * sizeConfig.colSpan / 60f - 2 * paddingHPx)
    // Match the native Karoo fields, which always show a dot decimal regardless of locale.
    // Value strings are numeric/time only (no grouping separators), so the only comma a
    // locale can introduce is the decimal separator — safe to normalize to a dot here, the
    // single point every field value (standalone, HUD slot, preview) flows through.
    val valueText = field.primary.replace(',', '.')
    val bitmapHeightPx = (sizeConfig.valueBitmapHeightDp * density).toInt()
    // The wind arrow takes a square box on the left, sized once here for the number's width and
    // the drawing; the number gets the rest and shrinks only if that is not enough.
    // The arrow centres on full-size digits, so a shrunk number does not move it either.
    val windGapPx = (WIND_ARROW_GAP_DP * density).toInt()
    val fullSizePaint = valuePaint(sizeConfig.valueFontSizeBase * density)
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
            sizeConfig.valueFontSizeBase,
            valueWidthPx.coerceAtLeast(1f),
            density,
            wrapThresholdSp = sizeConfig.wrapThresholdSp,
        )

    if (DEBUG_LAYOUT) {
        Timber.d(
            "makeFieldRemoteViews: label='$displayLabel' text='${field.primary}'" +
                " fontSp=$fontSp valueFontSizeBase=${sizeConfig.valueFontSizeBase}" +
                " cellWidthPx=$cellWidthPx" +
                " headerFontSp=${sizeConfig.headerFontSize.value} headerIconSizeDp=${sizeConfig.headerIconSize.value}" +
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
            sizeConfig,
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
            // row gets an inline icon tinted to the value color: the route glyph before the
            // distance
            // and the ascent arrow before the climb (the row carrying the ASCENT_MARKER prefix).
            val tint = colors.valueText.toArgb()
            fun glyph(res: Int) =
                ContextCompat.getDrawable(context, res)
                    ?.mutate()
                    ?.apply { setTint(tint) }
                    ?.toBitmap(bitmapHeightPx, bitmapHeightPx)
            val arrowGlyph = glyph(R.drawable.ic_arrow_outward)
            val routeGlyph = glyph(R.drawable.ic_route)
            val primaryIsClimb = field.primary.startsWith(ASCENT_MARKER)
            renderTwoRowValueBitmap(
                row1 = valueText,
                row2 = field.secondary.replace(',', '.'),
                bitmapHeightPx = bitmapHeightPx,
                cellWidthPx = cellWidthPx,
                color = tint,
                alignment = alignment,
                row1Icon = if (primaryIsClimb) arrowGlyph else routeGlyph,
                row2Icon = if (primaryIsClimb) routeGlyph else arrowGlyph,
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
            streamStateTextSp(sizeConfig, cellWidthPx, density),
        )
        // Top: the reserved max-lines header band (labelLines is the layout's reserved
        // line count, not the rendered count), so the placeholder keeps its place whether
        // the label takes one line or two. Bottom: 6dp, which nudges the centered
        // placeholder up by half that.
        val actualHeaderPx = headerHeightPx(sizeConfig.headerFontSize.value, labelLines, density)
        rv.setViewPadding(R.id.stream_state_tv, 0, actualHeaderPx, 0, (6 * density).toInt())
    } else {
        rv.setViewVisibility(R.id.field_value, View.VISIBLE)
        rv.setViewVisibility(R.id.stream_state_tv, View.GONE)
    }

    return rv
}

/**
 * Text size shared by every stream-state placeholder, numeric and graphical: the largest at which
 * "No GPS signal" fits on one line in the placeholders' font (fontFamily in the layouts).
 */
private fun streamStateTextSp(
    sizeConfig: ViewSizeConfig,
    cellWidthPx: Float,
    density: Float,
): Float {
    val (stateFont, _) =
        fontSizeForCell(
            FieldState.noGps().primary,
            sizeConfig.valueFontSizeBase,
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
 * Applies the Barberfish field header (icon[s] + label) to [rv], sized from [sizeConfig]. Shared by
 * the numeric field layout and the graphical (sparkline) field layout, which use the same header
 * view ids. Returns the layout's reserved label line count, used to anchor the stream-state overlay
 * below the header band.
 */
/**
 * Header label size in a HUD slot whose label may span [labelAvailableWidthPx], measured as
 * [renderHeaderBitmap] draws it: uppercase, in [headerPaint].
 */
internal fun hudHeaderFontSp(
    displayLabel: String,
    sizeConfig: ViewSizeConfig,
    labelAvailableWidthPx: Float,
    density: Float,
): Int =
    fontSizeForCell(
            displayLabel.uppercase(),
            sizeConfig.headerFontSize.value.toInt(),
            labelAvailableWidthPx,
            density,
            wrapThresholdSp = sizeConfig.wrapThresholdSp,
            paint = headerPaint(0f),
        )
        .first

private fun applyHeaderChrome(
    rv: RemoteViews,
    field: FieldState,
    displayLabel: String,
    alignment: ViewConfig.Alignment,
    colors: ColorConfig,
    sizeConfig: ViewSizeConfig,
    density: Float,
    cellWidthPx: Float,
): Int {
    val labelArgb = colors.headerText.toArgb()
    val numIcons =
        if (!sizeConfig.showIcons) 0
        else (if (field.iconRes != null) 1 else 0) + (if (field.secondaryIconRes != null) 1 else 0)
    val iconWidthPx =
        if (numIcons > 0)
            (numIcons * sizeConfig.headerIconSize.value + sizeConfig.headerIconLabelGap.value) *
                density
        else 0f
    val labelAvailableWidthPx = cellWidthPx - iconWidthPx - HEADER_LABEL_CHROME_DP * density

    // header_ref's bottom is the top of baseline_box, the region the value is centred in. Its
    // height is not the drawn header's: it is tuned so the centred value bitmap lands where native
    // draws its value (site/pages/rendering.md, "Keeping the value in place").
    val headerMinHeightPx = (sizeConfig.headerMinHeightDp * density).toInt()
    rv.setInt(R.id.header_ref, "setMinimumHeight", headerMinHeightPx)

    if (LAYOUT_PROBE_MODE) {
        rv.setViewVisibility(R.id.header_ref, View.VISIBLE)
        rv.setInt(R.id.header_ref, "setBackgroundColor", PROBE_MARKER_COLOR)
    }

    // HUD slots size labels dynamically from headerFontSize, measured as drawn (capitals, in
    // headerPaint); regular cells use the per-layout values from sizeConfig.
    val labelFontSp: Float
    val labelLines = sizeConfig.labelMaxLines
    if (sizeConfig.colSpan < 30) {
        labelFontSp =
            hudHeaderFontSp(displayLabel, sizeConfig, labelAvailableWidthPx, density).toFloat()
    } else {
        labelFontSp = sizeConfig.headerFontSize.value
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
                lineSpacingMult = sizeConfig.headerLineSpacingMult,
                translationYPx = sizeConfig.headerTranslationPx,
            )
        )
    rv.setImageViewBitmap(R.id.field_label, headerBitmap)
    // Native header band = max(22dp, text block); centering field_label inside it
    // (field_header gravity=center_vertical) reproduces native's centered header.
    val headerBandPx = maxOf((HEADER_BAND_MIN_DP * density).toInt(), headerBitmap.height)
    rv.setInt(R.id.field_header, "setMinimumHeight", headerBandPx)

    // Icons
    val gapPx = (sizeConfig.headerIconLabelGap.value * density).toInt()
    val iconSizePx = (sizeConfig.headerIconSize.value * density).toInt()
    if (sizeConfig.showIcons && field.iconRes != null) {
        rv.setViewVisibility(R.id.field_icon, View.VISIBLE)
        rv.setImageViewResource(R.id.field_icon, field.iconRes)
        rv.setInt(R.id.field_icon, "setColorFilter", colors.iconTint.toArgb())
        rv.setInt(R.id.field_icon, "setMaxWidth", iconSizePx)
        rv.setInt(R.id.field_icon, "setMaxHeight", iconSizePx)
    } else {
        rv.setViewVisibility(R.id.field_icon, View.GONE)
    }
    if (sizeConfig.showIcons && field.secondaryIconRes != null) {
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
