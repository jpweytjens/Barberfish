package com.jpweytjens.barberfish.datatype

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.HUDState
import com.jpweytjens.barberfish.datatype.shared.ViewLog
import com.jpweytjens.barberfish.datatype.shared.fieldFillArgb
import com.jpweytjens.barberfish.datatype.shared.slots
import com.jpweytjens.barberfish.datatype.shared.toHudSlotSizeConfig
import com.jpweytjens.barberfish.datatype.shared.visibleColumns
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import io.hammerhead.karooext.models.ViewConfig
import kotlinx.coroutines.flow.Flow

abstract class HUDDataType(extensionId: String, typeId: String) :
    BarberfishBase<HUDState>(extensionId, typeId) {

    // The HUD strip sizes itself from its own layout; it doesn't need the cell size in the flow.
    abstract fun liveFlow(context: Context): Flow<HUDState>

    abstract fun previewFlow(context: Context): Flow<HUDState>

    final override fun liveFlow(context: Context, config: ViewConfig): Flow<HUDState> =
        liveFlow(context)

    final override fun previewFlow(context: Context, config: ViewConfig): Flow<HUDState> =
        previewFlow(context)

    override fun placeholder(context: Context, isNightMode: Boolean): RemoteViews =
        RemoteViews(context.packageName, R.layout.barberfish_hud).apply { fillHudRoot(isNightMode) }

    override fun renderState(
        state: HUDState,
        design: DataFieldDesignConfig,
        config: ViewConfig,
        context: Context,
        log: ViewLog,
    ): RemoteViews = buildHudRemoteViews(state, design, config, context, log)

    @Suppress("LongParameterList")
    protected fun buildHudRemoteViews(
        state: HUDState,
        design: DataFieldDesignConfig,
        config: ViewConfig,
        context: Context,
        log: ViewLog,
        sparklineHeightPx: Int = 0,
    ): RemoteViews {
        val density = context.resources.displayMetrics.density
        val paddingPx = (2f * density).toInt()
        // Slot row fills full cell; sparkline overlays at bottom (FrameLayout root).
        // hud_slot_row gets bottom padding = sparklineHeightPx so each slot's real bottom
        // sits above the sparkline. The field layout's baseline_box uses
        // layout_alignParentBottom, so its centering region shrinks with the slot and
        // keeps the bitmap value above the sparkline.
        // Slots whose sensor is unpaired are hidden; the weighted slot row hands their width to
        // the survivors, and sizing follows the visible count rather than the configured one.
        val visible = state.visibleColumns()
        val paddingHPx = hudPaddingHPx(density)
        // hud_slot_row is inset by paddingHPx per side and the HUD cell is narrower
        // than the screen, so the colSpan-based fallback width overshoots and the label
        // bitmap gets cropped (scaleType=center). Pass the real slot width instead.
        val slotWidthPx = hudSlotWidthPx(config.viewSize.first, visible.size, density)
        val sizeConfig =
            config
                .toHudSlotSizeConfig(visible.size, design)
                .copy(cellWidthPxOverride = slotWidthPx.takeIf { it > 0f })
        val layoutRes =
            if (state.columns == 4) R.layout.barberfish_hud_four else R.layout.barberfish_hud
        val rv = RemoteViews(context.packageName, layoutRes)
        // The slots stay transparent; the root carries the fill that hides the Karoo's own text.
        rv.fillHudRoot(context.isNightMode())
        // Padding insets the slot row only, so the sparkline reaches the cell edge.
        // Clip slot row above the sparkline so colored backgrounds don't bleed through
        rv.setViewPadding(
            R.id.hud_slot_row,
            paddingHPx,
            0,
            paddingHPx,
            if (sparklineHeightPx > 0) sparklineHeightPx + paddingPx else paddingPx,
        )
        // Preview corner radius
        if (config.preview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            rv.setViewOutlinePreferredRadius(R.id.hud_root, 12f, TypedValue.COMPLEX_UNIT_DIP)
            rv.setBoolean(R.id.hud_root, "setClipToOutline", true)
        }
        val slotIds =
            listOf(
                R.id.hud_slot_left,
                R.id.hud_slot_middle,
                R.id.hud_slot_right,
                R.id.hud_slot_fourth,
            )
        state.slots.forEachIndexed { index, slot ->
            val fieldId = slot.slotField?.typeId
            // Hidden slots too: a slot dropped for No sensor is a state worth seeing.
            if (!config.preview) log.state(slot = index + 1).record(slot.field, fieldId)
            val slotId = slotIds[index]
            if (index !in visible) {
                rv.setViewVisibility(slotId, View.GONE)
                return@forEachIndexed
            }
            rv.setViewVisibility(slotId, View.VISIBLE)
            rv.removeAllViews(slotId)
            rv.addView(
                slotId,
                barberfishFieldRemoteViews(
                    field = slot.field,
                    alignment = config.alignment,
                    colorMode = slot.colorMode,
                    sizeConfig = sizeConfig,
                    preview = false,
                    opaque = false,
                    context = context,
                    onValueSize =
                        if (config.preview) null
                        else log.valueSize(slot = index + 1).recordFor(fieldId),
                ),
            )
        }
        return rv
    }
}

/** Fills the HUD's root with the page colour, which hides the Karoo's own text beneath it. */
private fun RemoteViews.fillHudRoot(isNightMode: Boolean) =
    setInt(R.id.hud_root, "setBackgroundColor", fieldFillArgb(null, isNightMode, true))

private fun Context.isNightMode(): Boolean =
    (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

/**
 * The type id of the data field of its own that shows what this slot field shows, so a HUD slot's
 * log lines name the field the way a field's own lines do.
 */
internal val HUDSlotField.typeId: String
    get() =
        when (this) {
            HUDSlotField.Speed -> SpeedField.TYPE_ID
            HUDSlotField.HR -> HRField.TYPE_ID
            HUDSlotField.Power -> PowerField.TYPE_ID
            HUDSlotField.Cadence -> CadenceField.TYPE_ID
            HUDSlotField.AvgPower -> AvgPowerField.TYPE_ID
            HUDSlotField.NP -> NPField.TYPE_ID
            HUDSlotField.LapPower -> LapPowerField.typeId(isLastLap = false)
            HUDSlotField.LastLapPower -> LapPowerField.typeId(isLastLap = true)
            HUDSlotField.PowerZone -> PowerZoneField.TYPE_ID
            HUDSlotField.MaxPower -> MaxPowerField.TYPE_ID
            HUDSlotField.AvgHR -> AvgHRField.TYPE_ID
            HUDSlotField.LapAvgHR -> LapAvgHRField.TYPE_ID
            HUDSlotField.LastLapAvgHR -> LastLapAvgHRField.TYPE_ID
            HUDSlotField.HRMaxPercent -> HRMaxPercentField.TYPE_ID
            HUDSlotField.MaxHR -> MaxHRField.TYPE_ID
            HUDSlotField.HRZone -> HRZoneField.TYPE_ID
            HUDSlotField.Grade -> GradeField.TYPE_ID
            HUDSlotField.Distance -> ValueKind.DISTANCE.typeId
            HUDSlotField.DistanceRemaining -> ValueKind.DISTANCE_REMAINING.typeId
            HUDSlotField.ElevationRemaining -> ValueKind.ELEVATION_REMAINING.typeId
            HUDSlotField.DescentRemaining -> ValueKind.DESCENT_REMAINING.typeId
            is HUDSlotField.AvgSpeed -> AvgSpeedField.typeId(includePaused)
            is HUDSlotField.Time -> kind.typeId
            is HUDSlotField.ETA -> kind.typeId
        }

/**
 * The HUD strip's horizontal inset on each side of the slot row. It equals the slot presets'
 * paddingH, so the outer values sit as far from the screen edge as neighbouring values sit apart.
 */
internal fun hudPaddingHPx(density: Float): Int = (2f * density).toInt()

/**
 * Width of one HUD slot in a strip [stripWidthPx] wide holding [slots] slots. The config preview
 * renders at this width too, so its sizing matches the live HUD.
 */
internal fun hudSlotWidthPx(stripWidthPx: Int, slots: Int, density: Float): Float =
    (stripWidthPx - 2f * hudPaddingHPx(density)) / slots
