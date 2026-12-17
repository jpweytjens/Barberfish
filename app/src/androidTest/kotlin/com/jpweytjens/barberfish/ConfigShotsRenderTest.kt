package com.jpweytjens.barberfish

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.jpweytjens.barberfish.datatype.shared.Grey100
import com.jpweytjens.barberfish.datatype.shared.Grey200
import com.jpweytjens.barberfish.datatype.shared.OceanBlue
import com.jpweytjens.barberfish.datatype.shared.ZonePalette
import com.jpweytjens.barberfish.datatype.shared.mapNeutral
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.SparklineConfig
import com.jpweytjens.barberfish.extension.SparklineMode
import com.jpweytjens.barberfish.extension.SpeedThresholdConfig
import com.jpweytjens.barberfish.extension.TimeConfig
import com.jpweytjens.barberfish.extension.ZoneColorMode
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.screens.CollapsibleSection
import com.jpweytjens.barberfish.screens.ConfigSection
import com.jpweytjens.barberfish.screens.DataFieldDesignSectionContent
import com.jpweytjens.barberfish.screens.ExportCode
import com.jpweytjens.barberfish.screens.GradeBandSlider
import com.jpweytjens.barberfish.screens.HUDConfigSection
import com.jpweytjens.barberfish.screens.LabeledHelper
import com.jpweytjens.barberfish.screens.LocalDataFieldDesign
import com.jpweytjens.barberfish.screens.LocalScreenshotMode
import com.jpweytjens.barberfish.screens.PalettesSectionContent
import com.jpweytjens.barberfish.screens.SpeedThresholdControls
import io.hammerhead.karooext.models.UserProfile
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Renders the config-screen shots as isolated compositions and writes one PNG per shot to the app's
 * external files dir for adb pull:
 *
 * adb pull /sdcard/Android/data/com.jpweytjens.barberfish/files/config_shots
 *
 * Drive via `scripts/render_config_shots.sh` (manual `am instrument` flow — never
 * `connectedDebugAndroidTest`, which uninstalls the app and wipes DataStore).
 *
 * Every shot runs once per Karoo theme ([RenderMode]) and is written as `<name>_<mode>.png`. The
 * config screen itself is light in both, as on the device (the app and the Karoo OS have no dark
 * config screen); only the previews inside the cards follow the theme.
 */
@RunWith(Parameterized::class)
class ConfigShotsRenderTest(private val mode: RenderMode) {

    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    // Config screen content width: the full 480-px K3 screen at density 1.875.
    private val shotWidth = 256.dp
    // Full window height (800 px); shots taller than the window are clipped to it,
    // matching what the screen shows.
    private val windowHeight = 426.dp

    private val shotProfile =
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
            // Zone ceilings at 60/70/80/90/100 % of max HR and 55/75/90/105/120/150 % of FTP,
            // so the preview ride's moments land in distinct zones instead of all in zone 1.
            heartRateZones = zones(114, 133, 152, 171, 190),
            ftp = 220,
            powerZones = zones(121, 165, 198, 231, 264, 330, 2000),
        )

    private fun zones(vararg maxes: Int) = maxes.map { UserProfile.Zone(min = 0, max = it) }

    // The same rider on imperial units, for the one metric-vs-imperial comparison in the docs.
    private val imperialProfile =
        shotProfile.copy(
            preferredUnit =
                UserProfile.PreferredUnit(
                    distance = UserProfile.PreferredUnit.UnitType.IMPERIAL,
                    elevation = UserProfile.PreferredUnit.UnitType.IMPERIAL,
                    temperature = UserProfile.PreferredUnit.UnitType.IMPERIAL,
                    weight = UserProfile.PreferredUnit.UnitType.IMPERIAL,
                )
        )

    // The house palettes, for every shot that doesn't set out to show another one.
    private val houseZones =
        ZoneConfig(
            hrPalette = ZonePalette.BARBERFISH,
            powerPalette = ZonePalette.BARBERFISH,
            gradePalette = GradePalette.BARBERFISH,
        )

    private fun setShotContent(
        fixedHeight: Boolean = false,
        scrollable: Boolean = false,
        scrollState: ScrollState = ScrollState(0),
        content: @Composable ColumnScope.() -> Unit,
    ) {
        // Hide the status bar to reclaim its height for the capture; the shot is a synthetic
        // composition, not real chrome, so there is no status bar to preserve space for.
        composeRule.activity.runOnUiThread {
            val window = composeRule.activity.window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, window.decorView)
                .hide(WindowInsetsCompat.Type.statusBars())
        }
        val modeContext = mode.context(composeRule.activity)
        composeRule.setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(primary = OceanBlue, onPrimary = Color.White)
            ) {
                // The previews read the theme through isSystemInDarkTheme() (LocalConfiguration)
                // and render their RemoteViews from LocalContext; the chrome stays light.
                CompositionLocalProvider(
                    LocalConfiguration provides modeContext.resources.configuration,
                    LocalContext provides modeContext,
                    LocalScreenshotMode provides true,
                    LocalDataFieldDesign provides DataFieldDesignConfig(),
                ) {
                    if (scrollable) {
                        // The tagged node is a fixed window-height viewport over a
                        // verticalScroll()'d Column, which measures children unbounded so every
                        // row gets its natural size — none get squished to fit the boundary (see
                        // fixedHeight's caveat below). capture() on this shows exactly the
                        // unscrolled viewport; captureTall() pages through it via scrollState and
                        // stitches the full content.
                        Box(
                            modifier =
                                Modifier.testTag(SHOT_TAG).width(shotWidth).height(windowHeight)
                        ) {
                            Column(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .verticalScroll(scrollState)
                                        .background(Grey100)
                                        .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                content = content,
                            )
                        }
                    } else {
                        // Caveat: Modifier.height(fixed).clipToBounds() on a plain Column gives
                        // Compose's layout a shrinking "remaining budget" for later children — if
                        // content ever grows enough for a row to straddle the boundary, that row
                        // gets squished (shrunk icon, dropped text) rather than cleanly clipped.
                        // Safe today because nothing here reaches the boundary; if that changes,
                        // switch to the scrollable path above instead.
                        Column(
                            modifier =
                                Modifier.testTag(SHOT_TAG)
                                    .width(shotWidth)
                                    .then(
                                        if (fixedHeight)
                                            Modifier.height(windowHeight).clipToBounds()
                                        else Modifier
                                    )
                                    .background(Grey100)
                                    .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            content = content,
                        )
                    }
                }
            }
        }
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        val bitmap = composeRule.onNodeWithTag(SHOT_TAG).captureToImage().asAndroidBitmap()
        writePng(name, bitmap)
    }

    // Pages a scrollable shot through its window-height viewport and stitches the pages into one
    // full-height bitmap, escaping the physical display's height cap. Reused by any shot whose
    // content is taller than the K3 screen (e.g. the grade-map config shot).
    private fun captureTall(name: String, scrollState: ScrollState) {
        composeRule.waitForIdle()
        val node = composeRule.onNodeWithTag(SHOT_TAG)
        val size = node.fetchSemanticsNode().size
        val viewportPx = size.height
        val widthPx = size.width
        val totalPx = scrollState.maxValue + viewportPx

        val result = Bitmap.createBitmap(widthPx, totalPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        var k = 0
        while (true) {
            val target = minOf(k * viewportPx, scrollState.maxValue)
            composeRule.runOnIdle { runBlocking { scrollState.scrollTo(target) } }
            composeRule.waitForIdle()
            val page = composeRule.onNodeWithTag(SHOT_TAG).captureToImage().asAndroidBitmap()
            val y = k * viewportPx
            if (target == scrollState.maxValue) {
                // Final page: keep only the rows below where the previous page left off,
                // discarding the overlap with it.
                val cropY = y - target
                val cropHeight = viewportPx - cropY
                val cropped = Bitmap.createBitmap(page, 0, cropY, widthPx, cropHeight)
                canvas.drawBitmap(cropped, 0f, y.toFloat(), null)
                break
            }
            canvas.drawBitmap(page, 0f, y.toFloat(), null)
            k++
        }

        writePng(name, result)
    }

    private fun writePng(name: String, bitmap: Bitmap) {
        val outDir =
            File(composeRule.activity.getExternalFilesDir(null), "config_shots").apply { mkdirs() }
        FileOutputStream(File(outDir, "${name}_${mode.suffix}.png")).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun hudConfig() {
        // The Power column is selected so its slot card shows below the preview. With the card
        // open the section is taller than the K3 screen, so paged and stitched like the palettes.
        val scrollState = ScrollState(0)
        setShotContent(scrollable = true, scrollState = scrollState) {
            var slots by remember {
                mutableStateOf(
                    HUDSlots(
                        columns = 4,
                        // One slot per colour mode, so the shot shows all three at once.
                        leftSlot =
                            HUDSlotConfig(
                                field = HUDSlotField.Speed,
                                colorMode = ZoneColorMode.NONE,
                            ),
                        middleSlot =
                            HUDSlotConfig(field = HUDSlotField.HR, colorMode = ZoneColorMode.TEXT),
                        rightSlot =
                            HUDSlotConfig(
                                field = HUDSlotField.Power,
                                colorMode = ZoneColorMode.BACKGROUND,
                            ),
                        fourthSlot =
                            HUDSlotConfig(
                                field = HUDSlotField.Grade,
                                colorMode = ZoneColorMode.BACKGROUND,
                            ),
                    )
                )
            }
            var sparklineConfig by remember {
                mutableStateOf(SparklineConfig(mode = SparklineMode.ON))
            }
            CollapsibleSection(section = ConfigSection.HUD, expanded = true, onToggle = {}) {
                HUDConfigSection(
                    slots = slots,
                    sparklineConfig = sparklineConfig,
                    zoneConfig = houseZones,
                    timeCfg = TimeConfig(),
                    profile = shotProfile,
                    onUpdate = { slots = it },
                    onSparklineUpdate = { sparklineConfig = it },
                    initialSelectedSlot = 2,
                )
            }
        }
        captureTall("hud_config", scrollState)
    }

    // The Emphasis bar on its own, one shot per setting the algorithms page contrasts, in two
    // rows: the Profile's bar (no neutral, an outlined groove between the handles) and the Grade
    // Map card's (the map neutral painted there). One test each: the compose rule takes a single
    // setContent per test.
    private fun emphasisShot(
        name: String,
        palette: GradePalette,
        climbEdge: Double,
        descentEdge: Double?,
        neutral: Color? = null,
    ) {
        setShotContent {
            GradeBandSlider(
                palette = palette,
                climbEdge = climbEdge,
                descentEdge = descentEdge,
                onClimbEdgeChange = {},
                onDescentEdgeChange = {},
                neutral = neutral,
            )
        }
        capture(name)
    }

    // Handles met at the flat band's lower edge: every band takes a colour.
    @Test
    fun emphasisAll() =
        emphasisShot("emphasis_all", GradePalette.BARBERFISH, climbEdge = -2.0, descentEdge = -2.0)

    // The default one-band skip: the flat band between the handles stays quiet.
    @Test
    fun emphasisDefault() =
        emphasisShot(
            "emphasis_default",
            GradePalette.BARBERFISH,
            climbEdge = 2.0,
            descentEdge = -2.0,
        )

    // A one-sided palette: no descent takes a colour, so the bar has a climb handle only. The
    // handle sits at 5 so the quiet stretch below it is wide enough to read.
    @Test
    fun emphasisClimbs() =
        emphasisShot("emphasis_climbs", GradePalette.KAROO, climbEdge = 5.0, descentEdge = null)

    // The same three settings as the Grade Map card shows them: the map neutral between the
    // handles instead of the Profile's groove.
    @Test
    fun emphasisMapAll() =
        emphasisShot(
            "emphasis_map_all",
            GradePalette.BARBERFISH,
            climbEdge = -2.0,
            descentEdge = -2.0,
            neutral = mapNeutral(GradePalette.BARBERFISH, readable = false),
        )

    @Test
    fun emphasisMapDefault() =
        emphasisShot(
            "emphasis_map_default",
            GradePalette.BARBERFISH,
            climbEdge = 2.0,
            descentEdge = -2.0,
            neutral = mapNeutral(GradePalette.BARBERFISH, readable = false),
        )

    @Test
    fun emphasisMapClimbs() =
        emphasisShot(
            "emphasis_map_climbs",
            GradePalette.KAROO,
            climbEdge = 5.0,
            descentEdge = null,
            neutral = mapNeutral(GradePalette.KAROO, readable = false),
        )

    @Test
    fun paletteConfig() {
        // No CollapsibleSection header here: mirrors the card look CollapsibleSection renders
        // around its expanded content, minus the header row. The full palette content (esp.
        // Grade's three-part preview) is taller than the K3 screen even without the header, so
        // this shot pages through a scrollable viewport and captureTall() stitches it whole.
        val scrollState = ScrollState(0)
        setShotContent(scrollable = true, scrollState = scrollState) {
            // Card chrome mirrors CollapsibleSection's; keep in sync if that styling changes.
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, Grey200, RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .padding(top = 8.dp, start = 8.dp, end = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PalettesSectionContent(
                    zoneConfig = houseZones,
                    profile = shotProfile,
                    onUpdate = {},
                )
            }
        }
        captureTall("palette_config", scrollState)
    }

    @Test
    fun designBarberfish() {
        setShotContent {
            CollapsibleSection(
                section = ConfigSection.DATA_FIELD_DESIGN,
                expanded = true,
                onToggle = {},
            ) {
                DataFieldDesignSectionContent(config = DataFieldDesignConfig(), onUpdate = {})
            }
        }
        capture("design_barberfish")
    }

    // The Speed field's threshold controls: the one block with the source picker.
    @Test
    fun thresholdControls() {
        setShotContent {
            SpeedThresholdControls(
                config = SpeedThresholdConfig(thresholdKph = 30.0),
                profile = shotProfile,
                onConfigChange = {},
            )
        }
        capture("threshold_controls")
    }

    // The same controls on imperial units: the one metric-vs-imperial comparison in the docs.
    // 48.28 km/h reads as 30.0 mph, so the pair shows the same target in both units.
    @Test
    fun thresholdControlsImperial() {
        setShotContent {
            SpeedThresholdControls(
                config = SpeedThresholdConfig(thresholdKph = 48.28),
                profile = imperialProfile,
                onConfigChange = {},
            )
        }
        capture("threshold_controls_imperial")
    }

    // The export code of Report a bug, without the log server behind it. The code opens the docs
    // page
    // the shot is on, for a reader who scans it there; the address below it is made up. Nothing in
    // it
    // follows the theme, so one shot is enough.
    @Test
    fun debugExportCode() {
        assumeTrue(mode == RenderMode.DAY)
        setShotContent {
            // Card chrome mirrors CollapsibleSection's; keep in sync if that styling changes.
            Column(
                modifier =
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, Grey200, RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                LabeledHelper("EXPORT") {
                    ExportCode("192.168.1.42:8080/abc123", url = "https://barber.fish/debug-log/")
                }
            }
        }
        capture("debug_export_code")
    }

    companion object {
        private const val SHOT_TAG = "bf:shot"

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun modes(): List<RenderMode> = RenderMode.entries
    }
}
