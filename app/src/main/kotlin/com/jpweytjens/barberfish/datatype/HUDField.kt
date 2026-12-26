package com.jpweytjens.barberfish.datatype

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.isNightMode
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.FieldStateKind
import com.jpweytjens.barberfish.datatype.shared.FieldStyle
import com.jpweytjens.barberfish.datatype.shared.HUDState
import com.jpweytjens.barberfish.datatype.shared.SensorMemory
import com.jpweytjens.barberfish.datatype.shared.SlotState
import com.jpweytjens.barberfish.datatype.shared.VIEW_UPDATE_INTERVAL_MS
import com.jpweytjens.barberfish.datatype.shared.cyclePreview
import com.jpweytjens.barberfish.datatype.shared.kind
import com.jpweytjens.barberfish.datatype.shared.onRenderTick
import com.jpweytjens.barberfish.datatype.shared.resetOnRideEnd
import com.jpweytjens.barberfish.datatype.shared.streamFieldStyle
import com.jpweytjens.barberfish.datatype.shared.whileOn
import com.jpweytjens.barberfish.datatype.shared.withPlaceholder
import com.jpweytjens.barberfish.extension.ETAConfig
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.LookaheadTapReceiver
import com.jpweytjens.barberfish.extension.SparklineMode
import com.jpweytjens.barberfish.extension.TimeConfig
import com.jpweytjens.barberfish.extension.streamActiveHUDConfig
import com.jpweytjens.barberfish.extension.streamETAConfig
import com.jpweytjens.barberfish.extension.streamRideState
import com.jpweytjens.barberfish.extension.streamTimeConfig
import com.jpweytjens.barberfish.extension.streamUserProfile
import com.jpweytjens.barberfish.log.LogComponent
import com.jpweytjens.barberfish.log.ViewLog
import com.jpweytjens.barberfish.profile.LookaheadPillSpec
import com.jpweytjens.barberfish.profile.SparklineFrame
import com.jpweytjens.barberfish.profile.lookaheadAnnouncements
import com.jpweytjens.barberfish.profile.lookaheadPillBitmap
import com.jpweytjens.barberfish.profile.lookaheadText
import com.jpweytjens.barberfish.profile.sparklineBitmapFlow
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.ViewConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
class HUDField(private val karooSystem: KarooSystemService, typeId: String) :
    HUDDataType("barberfish", typeId) {

    @OptIn(FlowPreview::class)
    override fun views(context: Context, config: ViewConfig, log: ViewLog): Flow<RemoteViews> {
        if (config.gridSize.second < 18) return super.views(context, config, log)
        val isNightMode = context::isNightMode
        val placeholder = placeholder(context, isNightMode())
        val hudStateFlow = if (config.preview) previewFlow(context) else liveFlow(context)
        val dm = context.resources.displayMetrics
        // Fixed-height overlay strip, independent of cell size. Read from the dimen the
        // layouts size the strip with, so the reservation and the strip round alike.
        val sparklineHeightPx =
            context.resources.getDimensionPixelSize(R.dimen.hud_sparkline_height)
        // Off: no route, distance or POI streams behind the strip, only the empty frame.
        val stripConfigFlow =
            context.streamActiveHUDConfig().map { it.strip }.distinctUntilChanged()
        val sparklineFlow =
            stripConfigFlow.whileOn(
                { it.hudMode != SparklineMode.OFF },
                off = SparklineFrame.OFF,
            ) {
                sparklineBitmapFlow(
                    karooSystem,
                    context,
                    configFlow = stripConfigFlow,
                    widthPx = dm.widthPixels,
                    heightPx = sparklineHeightPx,
                    isPreview = config.preview,
                )
            }
        val transitionFlow: Flow<Int?> =
            lookaheadAnnouncements(
                LookaheadTapReceiver.hudTapSignal,
                System::currentTimeMillis,
            )
        return hudRenderInputs(
                hudStateFlow,
                sparklineFlow,
                context.streamFieldStyle(),
                transitionFlow,
                isNightMode,
            )
            .withPlaceholder(VIEW_UPDATE_INTERVAL_MS)
            .map { inputs ->
                if (inputs == null) return@map placeholder
                val hudState = inputs.hudState
                val frame = inputs.frame
                val transitionLookahead = inputs.transitionLookahead
                val isNightMode = inputs.isNightMode
                val showSparklineArea =
                    frame.hudEnabled &&
                        (frame.bitmap != null ||
                            transitionLookahead != null ||
                            frame.counterText != null)
                val rv =
                    buildHudRemoteViews(
                        hudState,
                        inputs.style,
                        config,
                        context,
                        log,
                        sparklineHeightPx = if (showSparklineArea) sparklineHeightPx else 0,
                    )
                applyHudStrip(
                    rv,
                    frame,
                    transitionLookahead,
                    hudState,
                    isNightMode,
                    context,
                    dm.density,
                )
                if (!config.preview && frame.hudEnabled) {
                    val layoutRes =
                        if (hudState.columns == 4) R.layout.barberfish_hud_four
                        else R.layout.barberfish_hud
                    val pi =
                        LookaheadTapReceiver.tapIntent(
                            context,
                            LookaheadTapReceiver.SURFACE_HUD,
                            layoutRes,
                        )
                    rv.setOnClickPendingIntent(R.id.hud_sparkline_container, pi)
                }
                rv
            }
    }

    override fun liveFlow(context: Context): Flow<HUDState> =
        combine(
                context.streamActiveHUDConfig().map { it.slots }.distinctUntilChanged(),
                karooSystem.streamUserProfile(),
                ::Pair,
            )
            .flatMapLatest { (cfg, profile) ->
                hudStates(cfg, profile) { slot ->
                    slotFlow(slot, profile, context)
                        .keepMissingDropped(slot.field.typeId, SensorMemory.live)
                }
            }
            .resetOnRideEnd(karooSystem.streamRideState(), SensorMemory.live)

    override fun previewFlow(context: Context): Flow<HUDState> =
        combine(
                context.streamActiveHUDConfig().map { it.slots }.distinctUntilChanged(),
                karooSystem.streamUserProfile(),
                ::Pair,
            )
            .flatMapLatest { (cfg, profile) ->
                context.streamTimeConfig().flatMapLatest { timeCfg ->
                    cyclePreview(previewStates(cfg, timeCfg, profile))
                }
            }

    // --- Slot flow factory ---

    private fun slotFlow(
        slot: HUDSlotConfig,
        profile: UserProfile,
        context: Context,
    ): Flow<FieldState> =
        combine(context.streamTimeConfig(), context.streamETAConfig(), slot::toField)
            .distinctUntilChanged()
            .flatMapLatest { it.live(context, karooSystem, profile) }
            .let { states ->
                if (slot.field == HUDSlotField.Wind) states.withSpeed(slot, karooSystem, profile)
                else states
            }
            .catch { e ->
                // Isolate a slot failure: degrade it to Not available rather than let the
                // exception cancel the whole HUD combine and freeze every slot for the ride.
                Timber.e(e, "HUD slot ${slot.field} threw; showing Not available")
                emit(FieldState.notAvailable())
            }

    companion object {
        /** The HUD, graphical: its row is taller than a native one. */
        const val TYPE_ID = "three-column"

        /** The same HUD, non-graphical: its row is as tall as a native one. */
        const val COMPACT_TYPE_ID = "hud-compact"

        val TYPE_IDS = setOf(TYPE_ID, COMPACT_TYPE_ID)

        fun previewStates(
            slots: HUDSlots,
            timeCfg: TimeConfig,
            profile: UserProfile,
        ): List<HUDState> {
            fun slot(slotCfg: HUDSlotConfig): List<FieldState> {
                val samples = slotCfg.toField(timeCfg, ETAConfig()).samples(profile)
                return if (slotCfg.field == HUDSlotField.Wind)
                    samples.withSpeedPreview(slotCfg, profile)
                else samples
            }
            val l = slot(slots.leftSlot)
            val m = slot(slots.middleSlot)
            val r = slot(slots.rightSlot)
            val f = slot(slots.fourthSlot)
            val n =
                if (slots.columns == 4) minOf(l.size, m.size, r.size, f.size)
                else minOf(l.size, m.size, r.size)
            return (0 until n).map { i ->
                HUDState(
                    columns = slots.columns,
                    left = SlotState(l[i], slots.leftSlot.colorMode, slots.leftSlot.field),
                    middle = SlotState(m[i], slots.middleSlot.colorMode, slots.middleSlot.field),
                    right = SlotState(r[i], slots.rightSlot.colorMode, slots.rightSlot.field),
                    fourth = SlotState(f[i], slots.fourthSlot.colorMode, slots.fourthSlot.field),
                    profile = profile,
                )
            }
        }
    }
}

/**
 * The live HUD's states for [cfg], with each slot's states from [slotFlow]. Only the slots the HUD
 * shows are subscribed: a 3-column HUD's fourth slot holds a placeholder that [HUDState.slots]
 * drops, so its streams never start.
 */
internal fun hudStates(
    cfg: HUDSlots,
    profile: UserProfile,
    slotFlow: (HUDSlotConfig) -> Flow<FieldState>,
): Flow<HUDState> =
    combine(
        slotFlow(cfg.leftSlot),
        slotFlow(cfg.middleSlot),
        slotFlow(cfg.rightSlot),
        if (cfg.columns == 4) slotFlow(cfg.fourthSlot) else flowOf(FieldState.searching()),
    ) { left, middle, right, fourth ->
        HUDState(
            columns = cfg.columns,
            left = SlotState(left, cfg.leftSlot.colorMode, cfg.leftSlot.field),
            middle = SlotState(middle, cfg.middleSlot.colorMode, cfg.middleSlot.field),
            right = SlotState(right, cfg.rightSlot.colorMode, cfg.rightSlot.field),
            fourth = SlotState(fourth, cfg.fourthSlot.colorMode, cfg.fourthSlot.field),
            profile = profile,
        )
    }

/** This slot's states, with "Searching…" kept dropped while its sensor is missing. */
internal fun Flow<FieldState>.keepMissingDropped(
    typeId: String,
    memory: SensorMemory,
): Flow<FieldState> = map { memory.slotState(typeId, it) }

/**
 * What a HUD slot shows for [state] of the field [typeId], so the column of a missing sensor stays
 * dropped. The Karoo restarts a sensor search after some pauses, and at times without one, and
 * reports `NotAvailable` again only 120 s later. Without the memory a dropped column would come
 * back as "Searching…" for those 2 minutes each time. "Searching…" is marked [FieldState.noSensor]
 * while the sensor is missing; any state other than those two means it is not.
 */
internal fun SensorMemory.slotState(typeId: String, state: FieldState): FieldState =
    when (state.kind()) {
        FieldStateKind.NO_SENSOR -> state.also { setMissing(typeId, true) }
        FieldStateKind.SEARCHING ->
            if (isMissing(typeId)) {
                Timber.tag(LogComponent.FIELD.key).i("slot field=$typeId kept dropped")
                state.copy(noSensor = true)
            } else {
                state
            }
        else -> state.also { setMissing(typeId, false) }
    }

internal data class HUDRenderInputs(
    val hudState: HUDState,
    val frame: SparklineFrame,
    val style: FieldStyle,
    val isNightMode: Boolean,
    val transitionLookahead: Int? = null,
)

/**
 * What the HUD renders, and when: slots, strip and style sampled together on the render tick and
 * dropped when nothing changed, with a tap's [transitions] merged in after the clock so it shows at
 * once. Night mode is read per tick and counts as a change, since the render reads it too. A strip
 * with no route has no bitmap, so a steady HUD off route renders nothing new.
 */
internal fun hudRenderInputs(
    hudStates: Flow<HUDState>,
    frames: Flow<SparklineFrame>,
    style: Flow<FieldStyle>,
    transitions: Flow<Int?>,
    isNightMode: () -> Boolean,
): Flow<HUDRenderInputs> =
    combine(
        combine(hudStates, frames, style) { hudState, frame, s ->
                HUDRenderInputs(hudState, frame, s, isNightMode())
            }
            .onRenderTick()
            .distinctUntilChanged(),
        transitions,
    ) { inputs, transitionLookahead ->
        inputs.copy(transitionLookahead = transitionLookahead)
    }

/**
 * Fills the HUD's strip area in [rv]: the profile with the lookahead pill over it while a tap's
 * announcement shows, the "Climb n/total" counter before a climb reveals, the profile alone, or
 * nothing. Shared by the live view and the doc renders, so both draw the same strip.
 */
@Suppress("LongParameterList")
internal fun applyHudStrip(
    rv: RemoteViews,
    frame: SparklineFrame,
    transitionLookahead: Int?,
    hudState: HUDState,
    isNightMode: Boolean,
    context: Context,
    density: Float,
) {
    when {
        transitionLookahead != null && frame.hudEnabled -> {
            // The new profile shows at once, the pill on top of it.
            rv.setViewVisibility(R.id.hud_sparkline_container, View.VISIBLE)
            rv.setViewVisibility(R.id.hud_sparkline_transition, View.GONE)
            if (frame.bitmap != null) {
                rv.setImageViewBitmap(R.id.hud_elevation_sparkline, frame.bitmap)
                rv.setViewVisibility(R.id.hud_elevation_sparkline, View.VISIBLE)
            } else {
                rv.setViewVisibility(R.id.hud_elevation_sparkline, View.GONE)
            }
            rv.setImageViewBitmap(
                R.id.lookahead_pill,
                lookaheadPillBitmap(
                    context,
                    LookaheadPillSpec(
                        lookaheadText(transitionLookahead, hudState.profile),
                        frame.dotColor,
                        density,
                    ),
                ),
            )
            rv.setViewVisibility(R.id.lookahead_pill, View.VISIBLE)
        }
        frame.counterText != null -> {
            rv.setViewVisibility(R.id.hud_sparkline_container, View.VISIBLE)
            rv.setViewVisibility(R.id.hud_elevation_sparkline, View.GONE)
            rv.setViewVisibility(R.id.hud_sparkline_transition, View.VISIBLE)
            rv.setViewVisibility(R.id.hud_transition_icon, View.GONE)
            rv.setViewVisibility(R.id.lookahead_pill, View.GONE)
            rv.setTextViewText(R.id.hud_transition_text, frame.counterText)
            rv.setTextColor(
                R.id.hud_transition_text,
                if (isNightMode) Color.WHITE else Color.BLACK,
            )
        }
        frame.bitmap != null -> {
            rv.setViewVisibility(R.id.hud_sparkline_container, View.VISIBLE)
            rv.setImageViewBitmap(R.id.hud_elevation_sparkline, frame.bitmap)
            rv.setViewVisibility(R.id.hud_elevation_sparkline, View.VISIBLE)
            rv.setViewVisibility(R.id.hud_sparkline_transition, View.GONE)
            rv.setViewVisibility(R.id.lookahead_pill, View.GONE)
        }
        else -> rv.setViewVisibility(R.id.hud_sparkline_container, View.GONE)
    }
}
