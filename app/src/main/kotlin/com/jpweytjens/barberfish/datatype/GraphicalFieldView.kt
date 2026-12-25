package com.jpweytjens.barberfish.datatype

import android.content.Context
import android.graphics.Bitmap
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.BarberfishYellow
import com.jpweytjens.barberfish.datatype.shared.FieldColor
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.ViewSizeConfig
import com.jpweytjens.barberfish.datatype.shared.headerPaint
import com.jpweytjens.barberfish.datatype.shared.headerReservedHeightPx
import com.jpweytjens.barberfish.datatype.shared.isNightMode
import com.jpweytjens.barberfish.datatype.shared.toColorConfig
import com.jpweytjens.barberfish.datatype.shared.toViewSizeConfig
import com.jpweytjens.barberfish.extension.ZoneColorMode
import io.hammerhead.karooext.models.ViewConfig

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
