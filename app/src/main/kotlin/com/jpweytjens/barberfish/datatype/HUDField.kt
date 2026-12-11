package com.jpweytjens.barberfish.datatype

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.view.View
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.HUDState
import com.jpweytjens.barberfish.datatype.shared.LookaheadPillSpec
import com.jpweytjens.barberfish.datatype.shared.MovingTimeAndDistance
import com.jpweytjens.barberfish.datatype.shared.SlotState
import com.jpweytjens.barberfish.datatype.shared.SparklineFrame
import com.jpweytjens.barberfish.datatype.shared.VIEW_UPDATE_INTERVAL_MS
import com.jpweytjens.barberfish.datatype.shared.ViewLog
import com.jpweytjens.barberfish.datatype.shared.cyclePreview
import com.jpweytjens.barberfish.datatype.shared.lookaheadAnnouncements
import com.jpweytjens.barberfish.datatype.shared.lookaheadPillBitmap
import com.jpweytjens.barberfish.datatype.shared.lookaheadText
import com.jpweytjens.barberfish.datatype.shared.onRenderTick
import com.jpweytjens.barberfish.datatype.shared.sparklineBitmapFlow
import com.jpweytjens.barberfish.datatype.shared.whileOn
import com.jpweytjens.barberfish.datatype.shared.withPlaceholder
import com.jpweytjens.barberfish.extension.AvgPowerFieldConfig
import com.jpweytjens.barberfish.extension.AvgSpeedFieldConfig
import com.jpweytjens.barberfish.extension.CadenceFieldConfig
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.GradeFieldConfig
import com.jpweytjens.barberfish.extension.HRFieldConfig
import com.jpweytjens.barberfish.extension.HRMaxPercentFieldConfig
import com.jpweytjens.barberfish.extension.HRZoneFieldConfig
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.LapPowerFieldConfig
import com.jpweytjens.barberfish.extension.MaxHRFieldConfig
import com.jpweytjens.barberfish.extension.MaxPowerFieldConfig
import com.jpweytjens.barberfish.extension.NPFieldConfig
import com.jpweytjens.barberfish.extension.PowerFieldConfig
import com.jpweytjens.barberfish.extension.PowerZoneFieldConfig
import com.jpweytjens.barberfish.extension.SparklineMode
import com.jpweytjens.barberfish.extension.SparklineTapReceiver
import com.jpweytjens.barberfish.extension.SpeedFieldConfig
import com.jpweytjens.barberfish.extension.TimeConfig
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.lapNumberFrom
import com.jpweytjens.barberfish.extension.streamActiveHUDConfig
import com.jpweytjens.barberfish.extension.streamDataFieldDesignConfig
import com.jpweytjens.barberfish.extension.streamDataFlow
import com.jpweytjens.barberfish.extension.streamETAConfig
import com.jpweytjens.barberfish.extension.streamTimeConfig
import com.jpweytjens.barberfish.extension.streamUserProfile
import com.jpweytjens.barberfish.extension.streamZoneConfig
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.internal.ViewEmitter
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.UpdateGraphicConfig
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.ViewConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
class HUDField(
    private val karooSystem: KarooSystemService,
    private val moving: Flow<MovingTimeAndDistance?>,
    typeId: String,
) : HUDDataType("barberfish", typeId) {

    @OptIn(FlowPreview::class)
    override fun startView(context: Context, config: ViewConfig, emitter: ViewEmitter) {
        if (config.gridSize.second < 18) {
            // The base view logs its own cell.
            super.startView(context, config, emitter)
            return
        }
        logViewStarted(typeId, config, context)
        emitter.onNext(UpdateGraphicConfig(showHeader = false))
        val isNightMode = {
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }
        val placeholder = placeholder(context, isNightMode())
        val scope = CoroutineScope(Dispatchers.IO + Job())
        emitter.setCancellable { scope.cancel() }
        val log = ViewLog(typeId)
        scope.launch {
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
                    SparklineTapReceiver.hudTapSignal,
                    System::currentTimeMillis,
                )
            hudRenderInputs(
                    hudStateFlow,
                    sparklineFlow,
                    context.streamDataFieldDesignConfig(),
                    transitionFlow,
                    isNightMode,
                )
                .withPlaceholder(VIEW_UPDATE_INTERVAL_MS)
                .map { inputs ->
                    if (inputs == null) return@map placeholder
                    val hudState = inputs.hudState
                    val frame = inputs.frame
                    val design = inputs.design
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
                            design,
                            config,
                            context,
                            log,
                            sparklineHeightPx = if (showSparklineArea) sparklineHeightPx else 0,
                        )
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
                                        dm.density,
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
                    if (!config.preview && frame.hudEnabled) {
                        val layoutRes =
                            if (hudState.columns == 4) R.layout.barberfish_hud_four
                            else R.layout.barberfish_hud
                        val pi =
                            SparklineTapReceiver.tapIntent(
                                context,
                                SparklineTapReceiver.SURFACE_HUD,
                                layoutRes,
                            )
                        rv.setOnClickPendingIntent(R.id.hud_sparkline_container, pi)
                    }
                    rv
                }
                .collect { rv -> emitter.updateView(rv) }
        }
    }

    override fun liveFlow(context: Context): Flow<HUDState> =
        combine(
                context.streamActiveHUDConfig().map { it.slots }.distinctUntilChanged(),
                context.streamZoneConfig(),
                karooSystem.streamUserProfile(),
            ) { cfg, zones, profile ->
                Triple(cfg, zones, profile)
            }
            .flatMapLatest { (cfg, zones, profile) ->
                hudStates(cfg, profile) { slot -> slotFlow(slot, zones, profile, context) }
            }

    override fun previewFlow(context: Context): Flow<HUDState> =
        combine(
                context.streamActiveHUDConfig().map { it.slots }.distinctUntilChanged(),
                context.streamZoneConfig(),
                karooSystem.streamUserProfile(),
            ) { cfg, zones, profile ->
                Triple(cfg, zones, profile)
            }
            .flatMapLatest { (cfg, zones, profile) ->
                context.streamTimeConfig().flatMapLatest { timeCfg ->
                    cyclePreview(previewStates(cfg, timeCfg, profile, zones))
                }
            }

    // --- Slot flow factory ---

    private fun slotFlow(
        slot: HUDSlotConfig,
        zones: ZoneConfig,
        profile: UserProfile,
        context: Context,
    ): Flow<FieldState> =
        when (slot.field) {
            HUDSlotField.Speed ->
                SpeedField.streamFlow(
                    karooSystem,
                    SpeedFieldConfig(slot.speedSmoothing, slot.speedThreshold, slot.colorMode),
                    profile,
                    moving,
                )
            HUDSlotField.HR ->
                karooSystem.streamDataFlow(DataType.Type.HEART_RATE).map {
                    HRField.toFieldState(it, profile, zones, slot.colorMode)
                }
            HUDSlotField.Power ->
                karooSystem.streamDataFlow(slot.powerSmoothing.typeId).map {
                    PowerField.toFieldState(it, slot.powerSmoothing, profile, zones, slot.colorMode)
                }
            HUDSlotField.Cadence ->
                karooSystem.streamDataFlow(slot.cadenceSmoothing.typeId).map {
                    CadenceField.toFieldState(it, slot.cadenceSmoothing, slot.cadenceThreshold)
                }
            HUDSlotField.AvgPower ->
                karooSystem.streamDataFlow(DataType.Type.AVERAGE_POWER).map {
                    AvgPowerField.toFieldState(it, profile, zones, slot.colorMode)
                }
            HUDSlotField.NP ->
                karooSystem.streamDataFlow(DataType.Type.NORMALIZED_POWER).map {
                    NPField.toFieldState(it, profile, zones, slot.colorMode)
                }
            HUDSlotField.LapPower ->
                karooSystem.streamDataFlow(DataType.Type.POWER_LAP).map {
                    LapPowerField.toFieldState(
                        it,
                        profile,
                        zones,
                        slot.colorMode,
                        isLastLap = false,
                    )
                }
            HUDSlotField.LastLapPower ->
                combine(
                    karooSystem.streamDataFlow(DataType.Type.AVERAGE_POWER_LAST_LAP),
                    karooSystem.streamDataFlow(DataType.Type.LAP_NUMBER),
                ) { state, lapState ->
                    LapPowerField.toFieldState(
                        state,
                        profile,
                        zones,
                        slot.colorMode,
                        isLastLap = true,
                        lapNumber = lapNumberFrom(lapState),
                    )
                }
            HUDSlotField.PowerZone ->
                karooSystem.streamDataFlow(DataType.Type.POWER_ZONE).map {
                    PowerZoneField.toFieldState(
                        it,
                        profile,
                        zones,
                        slot.colorMode,
                        slot.zoneDisplayMode,
                    )
                }
            HUDSlotField.MaxPower ->
                karooSystem.streamDataFlow(DataType.Type.MAX_POWER).map {
                    MaxPowerField.toFieldState(it, profile, zones, slot.colorMode)
                }
            HUDSlotField.AvgHR ->
                karooSystem.streamDataFlow(DataType.Type.AVERAGE_HR).map {
                    AvgHRField.toFieldState(
                        it,
                        profile,
                        zones,
                        slot.colorMode,
                        "Avg HR",
                        R.drawable.ic_avg_hr,
                    )
                }
            HUDSlotField.LapAvgHR ->
                karooSystem.streamDataFlow(DataType.Type.AVERAGE_LAP_HR).map {
                    AvgHRField.toFieldState(
                        it,
                        profile,
                        zones,
                        slot.colorMode,
                        "Lap Avg HR",
                        R.drawable.ic_lap,
                        R.drawable.ic_avg_hr,
                    )
                }
            HUDSlotField.LastLapAvgHR ->
                combine(
                    karooSystem.streamDataFlow(DataType.Type.AVERAGE_HR_LAST_LAP),
                    karooSystem.streamDataFlow(DataType.Type.LAP_NUMBER),
                ) { state, lapState ->
                    AvgHRField.toFieldState(
                        state,
                        profile,
                        zones,
                        slot.colorMode,
                        "LL Avg HR",
                        R.drawable.ic_last_lap,
                        R.drawable.ic_avg_hr,
                        isLastLap = true,
                        lapNumber = lapNumberFrom(lapState),
                    )
                }
            HUDSlotField.HRMaxPercent ->
                combine(
                    karooSystem.streamDataFlow(DataType.Type.PERCENT_MAX_HR),
                    karooSystem.streamDataFlow(DataType.Type.HEART_RATE),
                ) { percentState, hrState ->
                    HRMaxPercentField.toFieldState(
                        percentState,
                        hrState,
                        profile,
                        zones,
                        slot.colorMode,
                    )
                }
            HUDSlotField.MaxHR ->
                karooSystem.streamDataFlow(DataType.Type.MAX_HR).map {
                    MaxHRField.toFieldState(it, profile, zones, slot.colorMode)
                }
            HUDSlotField.HRZone ->
                karooSystem.streamDataFlow(DataType.Type.HR_ZONE).map {
                    HRZoneField.toFieldState(
                        it,
                        profile,
                        zones,
                        slot.colorMode,
                        slot.zoneDisplayMode,
                    )
                }
            HUDSlotField.Grade ->
                GradeField.gradeFlow(context, karooSystem).map {
                    GradeField.toGradeFieldState(
                        it,
                        GradeFieldConfig(
                            slot.colorMode,
                            slot.gradePrecision,
                            slot.gradeShowPercentSign,
                        ),
                        zones.gradePalette,
                    )
                }
            HUDSlotField.Distance ->
                karooSystem.streamDataFlow(ValueKind.DISTANCE.sourceType).map {
                    ValueField.toFieldState(it, ValueKind.DISTANCE, profile)
                }
            HUDSlotField.DistanceRemaining ->
                karooSystem.streamDataFlow(ValueKind.DISTANCE_REMAINING.sourceType).map {
                    ValueField.toFieldState(it, ValueKind.DISTANCE_REMAINING, profile)
                }
            HUDSlotField.ElevationRemaining ->
                karooSystem.streamDataFlow(ValueKind.ELEVATION_REMAINING.sourceType).map {
                    ValueField.toFieldState(it, ValueKind.ELEVATION_REMAINING, profile)
                }
            HUDSlotField.DescentRemaining ->
                karooSystem.streamDataFlow(ValueKind.DESCENT_REMAINING.sourceType).map {
                    ValueField.toFieldState(it, ValueKind.DESCENT_REMAINING, profile)
                }
            is HUDSlotField.AvgSpeed ->
                AvgSpeedField.streamFlow(
                    karooSystem,
                    AvgSpeedFieldConfig(slot.avgSpeedThreshold, slot.colorMode),
                    profile,
                    slot.field.includePaused,
                    moving,
                )
            is HUDSlotField.Time ->
                if (slot.field.kind == TimeKind.LAST_LAP) {
                    combine(
                        TimeField.secondsFlow(karooSystem, slot.field.kind, moving),
                        karooSystem.streamDataFlow(DataType.Type.LAP_NUMBER).map {
                            lapNumberFrom(it)
                        },
                        context.streamTimeConfig(),
                        TimeField.liveIconFlow(karooSystem, slot.field.kind),
                    ) { seconds, lapNumber, cfg, liveIcon ->
                        if (lapNumber <= 1)
                            FieldState.noLapsYet(slot.field.kind.label, slot.field.kind.iconRes)
                        else TimeField.toFieldState(seconds, slot.field.kind, cfg.format, liveIcon)
                    }
                } else {
                    combine(
                        TimeField.secondsFlow(karooSystem, slot.field.kind, moving),
                        context.streamTimeConfig(),
                        TimeField.liveIconFlow(karooSystem, slot.field.kind),
                    ) { seconds, cfg, liveIcon ->
                        TimeField.toFieldState(seconds, slot.field.kind, cfg.format, liveIcon)
                    }
                }
            is HUDSlotField.ETA ->
                combine(context.streamETAConfig(), context.streamTimeConfig()) { etaCfg, timeCfg ->
                        etaCfg to timeCfg
                    }
                    .flatMapLatest { (etaCfg, timeCfg) ->
                        ETAField.streamFlow(
                            karooSystem,
                            slot.field.kind,
                            etaCfg,
                            timeCfg.format,
                            moving,
                        )
                    }
        }.catch { e ->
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
            zones: ZoneConfig,
        ): List<HUDState> {
            fun slot(slotCfg: HUDSlotConfig): List<FieldState> =
                when (val field = slotCfg.field) {
                    HUDSlotField.Power ->
                        PowerField.previewStates(
                            PowerFieldConfig(slotCfg.powerSmoothing, slotCfg.colorMode),
                            profile,
                            zones,
                        )
                    HUDSlotField.HR ->
                        HRField.previewStates(HRFieldConfig(slotCfg.colorMode), profile, zones)
                    HUDSlotField.Speed ->
                        SpeedField.previewStates(
                            SpeedFieldConfig(
                                slotCfg.speedSmoothing,
                                slotCfg.speedThreshold,
                                slotCfg.colorMode,
                            ),
                            profile,
                        )
                    HUDSlotField.Cadence ->
                        CadenceField.previewStates(
                            CadenceFieldConfig(slotCfg.cadenceSmoothing, slotCfg.cadenceThreshold)
                        )
                    is HUDSlotField.AvgSpeed ->
                        AvgSpeedField.previewStates(
                            AvgSpeedFieldConfig(slotCfg.avgSpeedThreshold, slotCfg.colorMode),
                            profile,
                            field.includePaused,
                        )
                    HUDSlotField.AvgPower ->
                        AvgPowerField.previewStates(
                            AvgPowerFieldConfig(slotCfg.colorMode),
                            profile,
                            zones,
                        )
                    HUDSlotField.NP ->
                        NPField.previewStates(NPFieldConfig(slotCfg.colorMode), profile, zones)
                    HUDSlotField.LapPower ->
                        LapPowerField.previewStates(
                            LapPowerFieldConfig(slotCfg.colorMode),
                            profile,
                            zones,
                            isLastLap = false,
                        )
                    HUDSlotField.LastLapPower ->
                        LapPowerField.previewStates(
                            LapPowerFieldConfig(slotCfg.colorMode),
                            profile,
                            zones,
                            isLastLap = true,
                        )
                    HUDSlotField.PowerZone ->
                        PowerZoneField.previewStates(
                            PowerZoneFieldConfig(slotCfg.colorMode, slotCfg.zoneDisplayMode),
                            profile,
                            zones,
                        )
                    HUDSlotField.MaxPower ->
                        MaxPowerField.previewStates(
                            MaxPowerFieldConfig(slotCfg.colorMode),
                            profile,
                            zones,
                        )
                    HUDSlotField.AvgHR ->
                        AvgHRField.previewStates(HRFieldConfig(slotCfg.colorMode), profile, zones)
                    HUDSlotField.LapAvgHR ->
                        LapAvgHRField.previewStates(
                            HRFieldConfig(slotCfg.colorMode),
                            profile,
                            zones,
                        )
                    HUDSlotField.LastLapAvgHR ->
                        LastLapAvgHRField.previewStates(
                            HRFieldConfig(slotCfg.colorMode),
                            profile,
                            zones,
                        )
                    HUDSlotField.HRMaxPercent ->
                        HRMaxPercentField.previewStates(
                            HRMaxPercentFieldConfig(slotCfg.colorMode),
                            profile,
                            zones,
                        )
                    HUDSlotField.MaxHR ->
                        MaxHRField.previewStates(
                            MaxHRFieldConfig(slotCfg.colorMode),
                            profile,
                            zones,
                        )
                    HUDSlotField.HRZone ->
                        HRZoneField.previewStates(
                            HRZoneFieldConfig(slotCfg.colorMode, slotCfg.zoneDisplayMode),
                            profile,
                            zones,
                        )
                    HUDSlotField.Grade ->
                        GradeField.previewStates(
                            GradeFieldConfig(
                                slotCfg.colorMode,
                                slotCfg.gradePrecision,
                                slotCfg.gradeShowPercentSign,
                            ),
                            zones,
                        )
                    HUDSlotField.Distance -> ValueField.previewStates(ValueKind.DISTANCE, profile)
                    HUDSlotField.DistanceRemaining ->
                        ValueField.previewStates(ValueKind.DISTANCE_REMAINING, profile)
                    HUDSlotField.ElevationRemaining ->
                        ValueField.previewStates(ValueKind.ELEVATION_REMAINING, profile)
                    HUDSlotField.DescentRemaining ->
                        ValueField.previewStates(ValueKind.DESCENT_REMAINING, profile)
                    is HUDSlotField.Time -> TimeField.previewStates(timeCfg, field.kind)
                    is HUDSlotField.ETA -> ETAField.previewStates(field.kind, timeCfg.format)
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

internal data class HUDRenderInputs(
    val hudState: HUDState,
    val frame: SparklineFrame,
    val design: DataFieldDesignConfig,
    val isNightMode: Boolean,
    val transitionLookahead: Int? = null,
)

/**
 * What the HUD renders, and when: slots, strip and design sampled together on the render tick and
 * dropped when nothing changed, with a tap's [transitions] merged in after the clock so it shows at
 * once. Night mode is read per tick and counts as a change, since the render reads it too. A strip
 * with no route has no bitmap, so a steady HUD off route renders nothing new.
 */
internal fun hudRenderInputs(
    hudStates: Flow<HUDState>,
    frames: Flow<SparklineFrame>,
    design: Flow<DataFieldDesignConfig>,
    transitions: Flow<Int?>,
    isNightMode: () -> Boolean,
): Flow<HUDRenderInputs> =
    combine(
        combine(hudStates, frames, design) { hudState, frame, d ->
                HUDRenderInputs(hudState, frame, d, isNightMode())
            }
            .onRenderTick()
            .distinctUntilChanged(),
        transitions,
    ) { inputs, transitionLookahead ->
        inputs.copy(transitionLookahead = transitionLookahead)
    }
