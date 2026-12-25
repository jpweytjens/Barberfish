package com.jpweytjens.barberfish.datatype

import android.content.Context
import com.jpweytjens.barberfish.BuildConfig
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.GradePalette
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.GradeSmoother
import com.jpweytjens.barberfish.datatype.shared.PreviewRide
import com.jpweytjens.barberfish.datatype.shared.cyclePreview
import com.jpweytjens.barberfish.extension.GradeFieldConfig
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.ZoneDisplayMode
import com.jpweytjens.barberfish.extension.streamDataFlow
import com.jpweytjens.barberfish.extension.streamGradeFieldConfig
import com.jpweytjens.barberfish.extension.streamGradePin
import com.jpweytjens.barberfish.extension.streamZoneConfig
import com.jpweytjens.barberfish.log.LogComponent
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.DataType
import io.hammerhead.karooext.models.StreamState
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import timber.log.Timber

/** What the grade smoother last delivered. */
sealed interface GradeReading {
    /** No value yet — initial warm-up or stream not Streaming and never has been. */
    data object Unavailable : GradeReading

    /** Last known value, but the smoother is currently greyed. */
    data class Stale(val percent: Float) : GradeReading

    /** Current value from the smoother. */
    data class Fresh(val percent: Float) : GradeReading
}

/** Pure scan reducer used by `gradeOlsFlow`. Visible for testing. */
internal fun gradeReadingReducer(acc: GradeReading, fresh: Float?): GradeReading =
    when {
        fresh != null -> GradeReading.Fresh(fresh)
        acc is GradeReading.Fresh -> GradeReading.Stale(acc.percent)
        else -> acc
    }

@OptIn(ExperimentalCoroutinesApi::class)
class GradeField(private val karooSystem: KarooSystemService) :
    BarberfishDataType("barberfish", TYPE_ID) {

    override fun liveFlow(context: Context): Flow<FieldState> =
        combine(context.streamGradeFieldConfig(), context.streamZoneConfig()) { cfg, zones ->
                cfg to zones
            }
            .flatMapLatest { (cfg, zones) ->
                gradeFlow(context, karooSystem).map { reading ->
                    toGradeFieldState(
                        reading,
                        cfg,
                        zones.gradePalette,
                    )
                }
            }

    override fun previewFlow(context: Context): Flow<FieldState> =
        combine(context.streamGradeFieldConfig(), context.streamZoneConfig()) { cfg, zones ->
                cfg to zones
            }
            .flatMapLatest { (cfg, zones) -> cyclePreview(previewStates(cfg, zones)) }

    companion object {
        const val TYPE_ID = "grade"

        /**
         * The live grade reading: the OLS fit, or on debug builds the pinned reading while one is
         * set (see [pinnedOrLive]).
         */
        fun gradeFlow(context: Context, karooSystem: KarooSystemService): Flow<GradeReading> =
            if (!BuildConfig.DEBUG) gradeOlsFlow(karooSystem)
            else
                pinnedOrLive(context.streamGradePin().map { it.percent }, gradeOlsFlow(karooSystem))

        /**
         * [live] while [pin] is null; a fresh reading at the pinned percent otherwise. Switching
         * the pin restarts [live], so the OLS window rebuilds once the pin clears.
         */
        fun pinnedOrLive(pin: Flow<Float?>, live: Flow<GradeReading>): Flow<GradeReading> =
            pin.flatMapLatest { percent ->
                if (percent == null) live else flowOf(GradeReading.Fresh(percent))
            }

        fun gradeOlsFlow(karooSystem: KarooSystemService): Flow<GradeReading> {
            val elevFlow =
                karooSystem.streamDataFlow(DataType.Type.PRESSURE_ELEVATION_CORRECTION).map { state
                    ->
                    (state as? StreamState.Streaming)
                        ?.dataPoint
                        ?.values
                        ?.get(DataType.Field.PRESSURE_ELEVATION)
                        ?.toFloat()
                }
            val distFlow =
                karooSystem.streamDataFlow(DataType.Type.DISTANCE).map { state ->
                    (state as? StreamState.Streaming)
                        ?.dataPoint
                        ?.values
                        ?.get(DataType.Field.DISTANCE)
                        ?.toFloat()
                }
            val speedFlow =
                karooSystem.streamDataFlow(DataType.Type.SPEED).map { state ->
                    (state as? StreamState.Streaming)
                        ?.dataPoint
                        ?.values
                        ?.get(DataType.Field.SPEED)
                        ?.toFloat()
                }
            val smoother =
                GradeSmoother(onPhase = { Timber.tag(LogComponent.GRADE.key).i("grade phase=$it") })
            return combine(elevFlow, distFlow, speedFlow) { e, d, v ->
                    if (e == null || d == null || v == null) null else smoother.update(e, d, v)
                }
                .scan<Float?, GradeReading>(GradeReading.Unavailable) { acc, fresh ->
                    gradeReadingReducer(acc, fresh)
                }
        }

        fun previewStates(cfg: GradeFieldConfig, zones: ZoneConfig): List<FieldState> =
            PreviewRide.gradePercent.map { percent ->
                toGradeFieldState(
                    GradeReading.Fresh(percent.toFloat()),
                    cfg,
                    zones.gradePalette,
                )
            } + toGradeFieldState(GradeReading.Stale(6.2f), cfg, zones.gradePalette)

        private fun formatGrade(percent: Double, cfg: GradeFieldConfig): String {
            val num =
                when (cfg.precision) {
                    ZoneDisplayMode.INTEGER -> "%.0f".format(Locale.ROOT, percent)
                    ZoneDisplayMode.FLOAT -> "%.1f".format(Locale.ROOT, percent)
                }
            return if (cfg.showPercentSign) "$num%" else num
        }

        fun toGradeFieldState(
            reading: GradeReading,
            cfg: GradeFieldConfig,
            palette: GradePalette,
        ): FieldState =
            when (reading) {
                is GradeReading.Unavailable ->
                    // Warm-up (the first ~30 m, before a trusted reading) shows "Searching…"
                    // rather than "Not available", matching Cadence. Grade never returns here
                    // once it has had a value; it greys (Stale) instead.
                    FieldState.searching("Grade", R.drawable.ic_grade)
                is GradeReading.Stale ->
                    FieldState(
                        primary = formatGrade(reading.percent.toDouble(), cfg),
                        label = "Grade",
                        color = FieldColor.Muted,
                        iconRes = R.drawable.ic_grade,
                        colorMode = cfg.colorMode,
                    )
                is GradeReading.Fresh -> {
                    val color =
                        if (cfg.colorMode == ZoneColorMode.NONE) FieldColor.Default
                        else FieldColor.Grade(reading.percent.toDouble(), palette)
                    FieldState(
                        formatGrade(reading.percent.toDouble(), cfg),
                        label = "Grade",
                        color = color,
                        iconRes = R.drawable.ic_grade,
                        colorMode = cfg.colorMode,
                    )
                }
            }
    }
}
