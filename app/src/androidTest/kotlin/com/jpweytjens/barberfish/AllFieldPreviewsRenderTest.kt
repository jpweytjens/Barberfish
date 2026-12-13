package com.jpweytjens.barberfish

import android.content.Context
import android.content.res.Configuration
import androidx.datastore.preferences.core.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jpweytjens.barberfish.datatype.BarberfishBase
import com.jpweytjens.barberfish.datatype.ElevationSparklineField
import com.jpweytjens.barberfish.datatype.GradeField
import com.jpweytjens.barberfish.datatype.HUDDataType
import com.jpweytjens.barberfish.datatype.RouteRemainingField
import com.jpweytjens.barberfish.datatype.SparklineRender
import com.jpweytjens.barberfish.datatype.TimeField
import com.jpweytjens.barberfish.datatype.TimeKind
import com.jpweytjens.barberfish.datatype.shared.GRADE_EDGE_OFF
import com.jpweytjens.barberfish.datatype.shared.GradeReading
import com.jpweytjens.barberfish.datatype.shared.HUDState
import com.jpweytjens.barberfish.datatype.shared.ZonePalette
import com.jpweytjens.barberfish.datatype.shared.overviewPreviewBitmap
import com.jpweytjens.barberfish.datatype.shared.previewElevationFixture
import com.jpweytjens.barberfish.datatype.shared.renderElevationSparkline
import com.jpweytjens.barberfish.datatype.shared.rvvClimbsFixture
import com.jpweytjens.barberfish.datatype.shared.rvvPoisFixture
import com.jpweytjens.barberfish.datatype.shared.visvalingamWhyatt
import com.jpweytjens.barberfish.datatype.sparklineImageSize
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.ElevationZoom
import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.extension.RouteRemainingConfig
import com.jpweytjens.barberfish.extension.RouteSimplification
import com.jpweytjens.barberfish.extension.SparklineConfig
import com.jpweytjens.barberfish.extension.SparklineWarp
import com.jpweytjens.barberfish.extension.TimeFormat
import com.jpweytjens.barberfish.extension.ZoneColorMode
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.barberfishDataTypes
import com.jpweytjens.barberfish.extension.dataStore
import com.jpweytjens.barberfish.extension.saveZoneConfig
import com.jpweytjens.barberfish.extension.streamGradeFieldConfig
import com.jpweytjens.barberfish.extension.streamZoneConfig
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.ViewConfig
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Renders every registered field's preview the way the Karoo field picker does (previewFlow →
 * renderState → remoteViewsToBitmap) and writes one PNG per field to the app's external files dir
 * for adb pull:
 *
 * adb pull /sdcard/Android/data/com.jpweytjens.barberfish/files/previews
 *
 * Drive via `scripts/render_previews.sh` (manual `am instrument` flow — never
 * `connectedDebugAndroidTest`, which uninstalls the app and wipes DataStore). Renders are flattened
 * onto black (Karoo dark theme) so white header text stays visible in the PNGs.
 */
@RunWith(AndroidJUnit4::class)
class AllFieldPreviewsRenderTest {

    @Test
    fun rendersAllFieldPreviewPngs() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        // Each mode renders from its own context: the renders read night mode from the
        // context's configuration, whatever the device is set to.
        val baseContext = instrumentation.targetContext
        val karooSystem = KarooSystemService(baseContext)
        val connected = CountDownLatch(1)
        karooSystem.connect { connected.countDown() }
        assertTrue("Karoo system did not connect", connected.await(15, TimeUnit.SECONDS))

        // The docs show the defaults, not the device's settings: render from a cleared store
        // with only the palettes set, and put the rider's settings back afterwards.
        val riderSettings = runBlocking { baseContext.dataStore.data.first() }
        try {
            runBlocking {
                baseContext.dataStore.edit { it.clear() }
                baseContext.saveZoneConfig(
                    ZoneConfig(
                        hrPalette = ZonePalette.BARBERFISH,
                        powerPalette = ZonePalette.BARBERFISH,
                        gradePalette = GradePalette.BARBERFISH,
                    )
                )
            }
            val outDir = File(baseContext.getExternalFilesDir(null), "previews").apply { mkdirs() }
            val statesDir = File(outDir, "states").apply { mkdirs() }
            for (mode in RenderMode.entries) {
                renderMode(mode, mode.context(baseContext), karooSystem, outDir, statesDir)
            }
        } finally {
            runBlocking {
                baseContext.dataStore.edit {
                    it.clear()
                    it += riderSettings
                }
            }
            karooSystem.disconnect()
        }
    }

    private fun renderMode(
        mode: RenderMode,
        context: Context,
        karooSystem: KarooSystemService,
        outDir: File,
        statesDir: File,
    ) {
        val design = DataFieldDesignConfig()
        val types = barberfishDataTypes(karooSystem, MutableStateFlow(null))
        // Preview flows cycle through the shared PreviewRide fixture at 1 Hz.
        // Sampling every field at the same cycle position keeps the sheet
        // coherent: index 4 is the ride's steep climb, so power, HR, cadence,
        // and grade all describe the same moment (3-entry duration lists wrap
        // to their mid-ride snapshot). Flows are collected concurrently so one
        // drop depth bounds the wall-clock, not the sum.
        val samples = runBlocking {
            types
                .map { type ->
                    val config = if (type is HUDDataType) hudConfig else cellConfig
                    async { collectSample(type, drops = 4, config, context) }
                }
                .awaitAll()
        }
        for (sample in samples) {
            val config = if (sample.type is HUDDataType) hudConfig else cellConfig
            writePreviewPng(
                sample.withHudColumns(3),
                sample.type.typeId,
                config,
                design,
                context,
                outDir,
            )
        }

        // Second HUD render at 4 columns, so both variants land in the contact sheet.
        // HUDState carries all four slots whatever the rider's column setting, so each
        // render sets its own column count instead of reading it from the device.
        val hud = types.filterIsInstance<HUDDataType>().single()
        // The 3-col strip samples the cycle at drops = 0; land elsewhere so the
        // two HUD renders show different values.
        val fourCol = runBlocking { collectSample(hud, drops = 3, hudConfig, context) }
        writePreviewPng(
            fourCol.withHudColumns(4),
            "${hud.typeId}-4col",
            hudConfig,
            design,
            context,
            outDir,
        )

        // Doc renders: the three Grade statuses as single-cell crops for
        // docs/algorithms.md, written to a subdir so the contact-sheet grid
        // skips them. Fill mode matches the captions there. "Searching…" is
        // not part of the preview cycle, so build the states directly.
        val grade = types.filterIsInstance<GradeField>().single()
        val gradeCfg = runBlocking {
            context.streamGradeFieldConfig().first()
        }
            .copy(colorMode = ZoneColorMode.BACKGROUND)
        val gradePalette = runBlocking { context.streamZoneConfig().first() }.gradePalette
        val gradeReadings =
            listOf(
                "grade_searching" to GradeReading.Unavailable,
                "grade_color" to GradeReading.Fresh(13.0f),
                "grade_stale" to GradeReading.Stale(6.2f),
            )
        for ((name, reading) in gradeReadings) {
            val state = GradeField.toGradeFieldState(reading, gradeCfg, gradePalette)
            writePreviewPng(Sample(grade, state), name, cellConfig, design, context, statesDir)
        }

        // Threshold coloring in docs/data-fields.md is shown as generated SVG
        // strips (scripts/generate_threshold_legends.py), not device renders.

        // Pinned Profile renders for docs: fixed positions on the RvV fixture so
        // recaptures never move the windows. 3 km in, the default 5 km lookahead
        // frames the Muur and the second climb with their summit POIs.
        val sparkline = types.filterIsInstance<ElevationSparklineField>().single()
        // Descents uncolored: the doc renders are about climbs, and on the ridden side a
        // compressed steep descent otherwise leaves a dimmed sliver of fill.
        val sparkCfg = SparklineConfig(descentEdge = -GRADE_EDGE_OFF)
        val (spWidth, spHeight) = sparklineImageSize(cellConfig, context, sparkCfg.showHeader)
        val elevPoints =
            visvalingamWhyatt(previewElevationFixture(), sparkCfg.simplification.minAreaM2)
        val sparkEdges = sparkCfg.gradeEdges(gradePalette)
        fun profileRender(
            positionM: Float,
            showPois: Boolean,
            climbEdge: Double? = sparkEdges.first,
            warp: SparklineWarp = sparkCfg.warp,
            zoom: ElevationZoom = sparkCfg.yZoom,
            lookaheadKm: Int = sparkCfg.lookahead,
            pillText: String? = null,
        ): Sample<SparklineRender> {
            val (spBitmap, _) =
                renderElevationSparkline(
                    elevationPoints = elevPoints,
                    positionM = positionM,
                    widthPx = spWidth,
                    heightPx = spHeight,
                    density = context.resources.displayMetrics.density,
                    palette = gradePalette,
                    readable = false,
                    lookaheadM = lookaheadKm * 1000f,
                    climbEdge = climbEdge,
                    descentEdge = sparkEdges.second,
                    minElevRangeM = zoom.minRangeM,
                    logWarpK = warp.k,
                    positionFraction = warp.positionFraction,
                    climbRanges = rvvClimbsFixture(),
                    showClimbs = sparkCfg.showClimbs,
                    poiDistances = rvvPoisFixture(),
                    showPois = showPois,
                    isNightMode = mode.isNight,
                )
            return Sample(
                sparkline,
                SparklineRender(spBitmap, sparkCfg.showHeader, pillText = pillText),
            )
        }
        // Dot-lifecycle renders for docs/elevation-profile.md: route start (dot at
        // the left edge), mid-ride anchor, and inside the final lookahead window
        // (window pinned to the route end, dot traversing). profile_pois_off pairs
        // with profile_poi. Fixture spans 97.1..20 000 m.
        val docProfileStates =
            listOf(
                Triple("profile_poi", 3_000f, true),
                Triple("profile_pois_off", 3_000f, false),
                Triple("profile_dot_start", 100f, true),
                Triple("profile_dot_anchor", 10_000f, true),
                Triple("profile_dot_finish", 19_000f, true),
            )
        for ((name, positionM, showPois) in docProfileStates) {
            val render = profileRender(positionM, showPois)
            writePreviewPng(render, name, cellConfig, design, context, statesDir)
        }
        // Emphasis pair for docs: the route-start window with every band colored
        // vs the default one-band skip that keeps the gentle rises quiet. POIs off
        // so the fill is the only variable.
        writePreviewPng(
            profileRender(100f, false, climbEdge = 0.0),
            "profile_emphasis_off",
            cellConfig,
            design,
            context,
            statesDir,
        )
        writePreviewPng(
            profileRender(100f, false),
            "profile_emphasis_default",
            cellConfig,
            design,
            context,
            statesDir,
        )
        // Shaping renders for docs/elevation-profile.md, with POIs off. The x-warp and the pill
        // sit on the window 3 km in; the y-zoom on the gentler one 10 km in, where the climbs
        // stay under the floors it sets. The pill shows as after a tap that set 10 km.
        val shapingRenders =
            listOf(
                "profile_warp_off" to profileRender(3_000f, false, warp = SparklineWarp.NONE),
                "profile_warp_max" to profileRender(3_000f, false, warp = SparklineWarp.HEAVY),
                "profile_zoom_close" to profileRender(10_000f, false, zoom = ElevationZoom.CLOSE),
                "profile_zoom_wide" to profileRender(10_000f, false, zoom = ElevationZoom.WIDE),
                "profile_lookahead_pill" to
                    profileRender(3_000f, false, lookaheadKm = 10, pillText = "10 km"),
            )
        for ((name, render) in shapingRenders) {
            writePreviewPng(render, name, cellConfig, design, context, statesDir)
        }
        // The grid tile sampled from previewFlow lands wherever the clock-driven
        // sweep happens to be; overwrite it with the pinned render so the
        // all-fields overview shows the same bands on every recapture. POIs off:
        // at tile size the markers read as noise over the fill.
        writePreviewPng(
            profileRender(3_000f, false),
            sparkline.typeId,
            cellConfig,
            design,
            context,
            outDir,
        )

        // Overview pinned render for docs: the whole fixture route with the dot
        // at the default 45% position, at the field's default simplification.
        val overviewField = types.filterIsInstance<RouteRemainingField>().single()
        val routeCfg = RouteRemainingConfig()
        val (ovWidth, ovHeight) = sparklineImageSize(cellConfig, context, routeCfg.showHeader)
        val ovBitmap =
            checkNotNull(
                overviewPreviewBitmap(
                    widthPx = ovWidth,
                    heightPx = ovHeight,
                    isNightMode = mode.isNight,
                    targetCount = routeCfg.simplification.targetCount,
                )
            ) {
                "overview render produced no bitmap"
            }
        val overviewSample = Sample(overviewField, SparklineRender(ovBitmap, routeCfg.showHeader))
        // Same as the Profile above: the grid tile came from the live-state preview flow,
        // so the dot lands wherever the sweep and the device's route state put it (red
        // when the device sits off a loaded route). Overwrite it with the pinned render.
        writePreviewPng(
            overviewSample,
            overviewField.typeId,
            cellConfig,
            design,
            context,
            outDir,
        )
        // Overview Simplification for docs: the whole route at double width, one strip
        // per level, so the strips share an x-axis and the trimming reads straight down.
        val (wideWidth, wideHeight) = sparklineImageSize(hudConfig, context, routeCfg.showHeader)
        for (level in
            listOf(
                RouteSimplification.NONE,
                RouteSimplification.MEDIUM,
                RouteSimplification.HEAVY,
            )) {
            val bitmap =
                checkNotNull(
                    overviewPreviewBitmap(
                        widthPx = wideWidth,
                        heightPx = wideHeight,
                        isNightMode = mode.isNight,
                        targetCount = level.targetCount,
                    )
                ) {
                    "overview ${level.label} render produced no bitmap"
                }
            writePreviewPng(
                Sample(overviewField, SparklineRender(bitmap, routeCfg.showHeader)),
                "overview_${level.label.lowercase()}",
                hudConfig,
                design,
                context,
                statesDir,
            )
        }

        // Duration formats for docs/data-fields.md: Elapsed Time under and over an
        // hour, in each format.
        val elapsed =
            types.filterIsInstance<TimeField>().single { it.typeId == TimeKind.TOTAL.typeId }
        for (format in TimeFormat.entries) {
            for ((span, seconds) in listOf("short" to 1_425L, "long" to 5_025L)) {
                writePreviewPng(
                    Sample(elapsed, TimeField.toFieldState(seconds, TimeKind.TOTAL, format)),
                    "time_${format.label.lowercase()}_$span",
                    cellConfig,
                    design,
                    context,
                    statesDir,
                )
            }
        }
    }

    private fun <T> writePreviewPng(
        sample: Sample<T>,
        name: String,
        config: ViewConfig,
        design: DataFieldDesignConfig,
        context: Context,
        outDir: File,
    ) = writeRender(sample, name, modeOf(context), config, design, context, outDir)

    private fun modeOf(context: Context): RenderMode =
        if (
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        )
            RenderMode.NIGHT
        else RenderMode.DAY

    /** This sample with a HUD state drawn at [columns] columns; other samples unchanged. */
    @Suppress("UNCHECKED_CAST")
    private fun <T> Sample<T>.withHudColumns(columns: Int): Sample<T> {
        val hudState = state as? HUDState ?: return this
        return Sample(type, hudState.copy(columns = columns) as T)
    }

    private suspend fun <T> collectSample(
        type: BarberfishBase<T>,
        drops: Int,
        config: ViewConfig,
        context: Context,
    ): Sample<T> =
        Sample(
            type,
            withTimeout(20_000) { type.previewFlow(context, config).drop(drops).first() },
        )
}
