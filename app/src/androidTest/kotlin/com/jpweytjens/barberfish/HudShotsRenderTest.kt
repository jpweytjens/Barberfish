package com.jpweytjens.barberfish

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.applyHudStrip
import com.jpweytjens.barberfish.datatype.shared.SparklineFrame
import com.jpweytjens.barberfish.datatype.shared.ViewLog
import com.jpweytjens.barberfish.datatype.shared.ZonePalette
import com.jpweytjens.barberfish.datatype.shared.previewElevationFixture
import com.jpweytjens.barberfish.datatype.shared.remoteViewsToBitmap
import com.jpweytjens.barberfish.datatype.shared.renderElevationSparkline
import com.jpweytjens.barberfish.datatype.shared.resolveClimbReveal
import com.jpweytjens.barberfish.datatype.shared.rvvClimbsFixture
import com.jpweytjens.barberfish.datatype.shared.rvvPoisFixture
import com.jpweytjens.barberfish.datatype.shared.visvalingamWhyatt
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.SparklineConfig
import com.jpweytjens.barberfish.extension.SparklineMode
import com.jpweytjens.barberfish.extension.TimeConfig
import com.jpweytjens.barberfish.extension.ZoneConfig
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.ViewConfig
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Doc renders of the HUD with its profile strip: the house layout under two other palette pairs,
 * the strip in Climbs mode in its counter and profile phases, the strip just after a tap to 2 km,
 * the HUD and the compact HUD with the strip off, and the two HUDs the docs give a road and a
 * mountain bike profile. The strip is filled by [applyHudStrip], the same code the live view uses,
 * from a frame built here, so nothing here reads the rider's DataStore. Written to
 * `previews/states`, one PNG per Karoo theme.
 *
 * Drive via `scripts/render_previews.sh` (manual `am instrument` flow, never
 * `connectedDebugAndroidTest`).
 */
@RunWith(AndroidJUnit4::class)
class HudShotsRenderTest {

    // The HUD row with its strip, as on the hero page: tall enough (18+ grid rows) for the strip.
    private val stripConfig = hudConfig.copy(gridSize = 60 to 20, viewSize = 480 to 218)

    // One HUD row on the K3 map page, as the Karoo sizes it for the HUD and for the compact HUD.
    // The two draw alike; only the Karoo's row height differs.
    private val rowConfigs =
        listOf(
            "hud_strip_off" to hudConfig.copy(gridSize = 60 to 18, viewSize = 480 to 216),
            "hud_compact_strip_off" to hudConfig.copy(gridSize = 60 to 18, viewSize = 480 to 192),
        )

    // A HUD per profile: the same row with power and grade, and without power.
    private val profileHuds =
        listOf(
            "hud_road" to
                HUDSlots(columns = 4, fourthSlot = HUDSlotConfig(field = HUDSlotField.Grade)),
            "hud_mtb" to HUDSlots(rightSlot = HUDSlotConfig(field = HUDSlotField.Grade)),
        )

    private val profile =
        UserProfile(
            weight = 70f,
            preferredUnit =
                UserProfile.PreferredUnit(
                    distance = UserProfile.PreferredUnit.UnitType.METRIC,
                    elevation = UserProfile.PreferredUnit.UnitType.METRIC,
                    temperature = UserProfile.PreferredUnit.UnitType.METRIC,
                    weight = UserProfile.PreferredUnit.UnitType.METRIC,
                ),
            maxHr = 190,
            restingHr = 60,
            heartRateZones = zones(114, 133, 152, 171, 190),
            ftp = 220,
            powerZones = zones(121, 165, 198, 231, 264, 330, 2000),
        )

    private fun zones(vararg maxes: Int) = maxes.map { UserProfile.Zone(min = 0, max = it) }

    // The pairs scripts/fixtures/zone/*.json set for the live palette shots, with Wahoo as the
    // picker offers it today (the fixture's "WAHOO" reads as the legacy palette).
    private val palettes =
        listOf(
            "palette_garmin_intervals_profile" to
                ZoneConfig(
                    hrPalette = ZonePalette.INTERVALS,
                    powerPalette = ZonePalette.INTERVALS,
                    gradePalette = GradePalette.GARMIN,
                ),
            "palette_turbo_wahoo_profile" to
                ZoneConfig(
                    hrPalette = ZonePalette.WAHOO_GEN3,
                    powerPalette = ZonePalette.WAHOO_GEN3,
                    gradePalette = GradePalette.TURBO,
                ),
        )

    private val houseZones =
        ZoneConfig(
            hrPalette = ZonePalette.BARBERFISH,
            powerPalette = ZonePalette.BARBERFISH,
            gradePalette = GradePalette.BARBERFISH,
        )

    @Test
    fun rendersHudShotPngs() {
        val baseContext = InstrumentationRegistry.getInstrumentation().targetContext
        val hud = HUDField(KarooSystemService(baseContext), HUDField.TYPE_ID)
        val outDir =
            File(baseContext.getExternalFilesDir(null), "previews/states").apply { mkdirs() }
        val elevation =
            visvalingamWhyatt(previewElevationFixture(), SparklineConfig().simplification.minAreaM2)
        val climbs = rvvClimbsFixture()
        // Counter phase: the first position before the Oude Kwaremont where the strip shows the
        // counter.
        val counterAt =
            (0..1100 step 10)
                .map { it.toFloat() }
                .first {
                    resolveClimbReveal(SparklineMode.CLIMBS, climbs, elevation, it).counterText !=
                        null
                }
        val counterText =
            resolveClimbReveal(SparklineMode.CLIMBS, climbs, elevation, counterAt).counterText

        for (mode in RenderMode.entries) {
            val context = mode.context(baseContext)
            for ((name, zoneConfig) in palettes) {
                val strip = strip(context, mode, elevation, zoneConfig.gradePalette, 3_000f, null)
                write(
                    hud,
                    context,
                    mode,
                    name,
                    zoneConfig,
                    SparklineFrame(strip, 0f, 5, true),
                    outDir,
                )
            }
            write(
                hud,
                context,
                mode,
                "climbs_counter",
                houseZones,
                SparklineFrame(null, 0f, 5, true, counterText = counterText),
                outDir,
            )
            // Profile phase: on the Oude Kwaremont, the window pinned from its foot to past its
            // summit.
            val window =
                resolveClimbReveal(SparklineMode.CLIMBS, climbs, elevation, 2_500f).windowOverride
            val climbStrip =
                strip(context, mode, elevation, houseZones.gradePalette, 2_500f, window)
            write(
                hud,
                context,
                mode,
                "climbs_profile",
                houseZones,
                SparklineFrame(climbStrip, 0f, 5, true),
                outDir,
            )
            // Just after a tap: the 2 km profile with its pill.
            val near =
                strip(context, mode, elevation, houseZones.gradePalette, 3_000f, null, 2_000f)
            write(
                hud,
                context,
                mode,
                "hud_lookahead_pill_2km",
                houseZones,
                SparklineFrame(near, 0f, 2, true),
                outDir,
                tappedLookahead = 2,
            )
            for ((name, config) in rowConfigs) {
                write(hud, context, mode, name, houseZones, SparklineFrame.OFF, outDir, config)
            }
            for ((name, slots) in profileHuds) {
                write(
                    hud,
                    context,
                    mode,
                    name,
                    houseZones,
                    SparklineFrame.OFF,
                    outDir,
                    rowConfigs.first().second,
                    slots,
                )
            }
        }
    }

    @Suppress("LongParameterList")
    private fun strip(
        context: Context,
        mode: RenderMode,
        elevation: List<Pair<Float, Float>>,
        palette: GradePalette,
        positionM: Float,
        window: Pair<Float, Float>?,
        lookaheadM: Float = SparklineConfig().lookahead * 1000f,
    ) =
        SparklineConfig().let { cfg ->
            val edges = cfg.gradeEdges(palette)
            renderElevationSparkline(
                    elevationPoints = elevation,
                    positionM = positionM,
                    widthPx = stripConfig.viewSize.first,
                    heightPx = stripHeightPx(context),
                    density = context.resources.displayMetrics.density,
                    palette = palette,
                    readable = false,
                    lookaheadM = lookaheadM,
                    climbEdge = edges.first,
                    descentEdge = edges.second,
                    minElevRangeM = cfg.yZoom.minRangeM,
                    logWarpK = cfg.warp.k,
                    positionFraction = cfg.warp.positionFraction,
                    climbRanges = rvvClimbsFixture(),
                    showClimbs = cfg.showClimbs,
                    poiDistances = rvvPoisFixture(),
                    showPois = false,
                    isNightMode = mode.isNight,
                    windowOverride = window,
                )
                .bitmap
        }

    private fun stripHeightPx(context: Context) =
        context.resources.getDimensionPixelSize(R.dimen.hud_sparkline_height)

    @Suppress("LongParameterList")
    private fun write(
        hud: HUDField,
        context: Context,
        mode: RenderMode,
        name: String,
        zoneConfig: ZoneConfig,
        frame: SparklineFrame,
        outDir: File,
        config: ViewConfig = stripConfig,
        slots: HUDSlots = HUDSlots(),
        tappedLookahead: Int? = null,
    ) {
        val state = HUDField.previewStates(slots, TimeConfig(), profile, zoneConfig)[4]
        var bitmap: android.graphics.Bitmap? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val rv =
                hud.buildHudRemoteViews(
                    state,
                    DataFieldDesignConfig(),
                    config,
                    context,
                    ViewLog(hud.typeId),
                    // As the live view: with the strip off, no room is kept for it.
                    sparklineHeightPx = if (frame.hudEnabled) stripHeightPx(context) else 0,
                )
            applyHudStrip(
                rv,
                frame,
                tappedLookahead,
                state,
                mode.isNight,
                context,
                context.resources.displayMetrics.density,
            )
            bitmap =
                remoteViewsToBitmap(
                    rv,
                    config.viewSize.first,
                    config.viewSize.second,
                    context,
                )
        }
        writeBitmap(bitmap ?: error("render produced no bitmap for $name"), name, mode, outDir)
    }
}
