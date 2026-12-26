package com.jpweytjens.barberfish.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.datatype.barberfishFieldRemoteViews
import com.jpweytjens.barberfish.datatype.shared.CellSizing
import com.jpweytjens.barberfish.datatype.shared.FieldState
import io.hammerhead.karooext.models.ViewConfig

/**
 * Rasterizes a field through the same RemoteViews the live cell uses, cached until any input
 * changes. Shared by the config-screen field previews and the HUD slot previews.
 */
@Composable
internal fun rememberFieldPreviewBitmap(
    field: FieldState,
    colorMode: ZoneColorMode,
    sizing: CellSizing,
    widthPx: Int,
    heightPx: Int,
): Bitmap {
    val context = LocalContext.current
    val palettes = LocalFieldStyle.current.palettes
    return remember(field, colorMode, palettes, sizing, widthPx, heightPx) {
        val rv =
            barberfishFieldRemoteViews(
                field = field,
                alignment = ViewConfig.Alignment.RIGHT,
                colorMode = colorMode,
                sizing = sizing,
                preview = true,
                opaque = false,
                palettes = palettes,
                context = context,
            )
        remoteViewsToBitmap(rv, widthPx, heightPx, context)
    }
}

fun remoteViewsToBitmap(
    remoteViews: RemoteViews,
    widthPx: Int,
    heightPx: Int,
    context: Context,
): Bitmap {
    val view = remoteViews.apply(context, FrameLayout(context))
    view.measure(
        View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY),
    )
    view.layout(0, 0, widthPx, heightPx)
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    view.draw(Canvas(bitmap))
    return bitmap
}
