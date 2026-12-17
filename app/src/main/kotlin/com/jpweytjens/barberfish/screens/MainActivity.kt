package com.jpweytjens.barberfish.screens

import android.os.Bundle
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.jpweytjens.barberfish.BuildConfig
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.AvgHRField
import com.jpweytjens.barberfish.datatype.AvgPowerField
import com.jpweytjens.barberfish.datatype.AvgSpeedField
import com.jpweytjens.barberfish.datatype.CadenceField
import com.jpweytjens.barberfish.datatype.EffortField
import com.jpweytjens.barberfish.datatype.GradeField
import com.jpweytjens.barberfish.datatype.HRField
import com.jpweytjens.barberfish.datatype.HRMaxPercentField
import com.jpweytjens.barberfish.datatype.HRZoneField
import com.jpweytjens.barberfish.datatype.LapAvgHRField
import com.jpweytjens.barberfish.datatype.LapPowerField
import com.jpweytjens.barberfish.datatype.LastLapAvgHRField
import com.jpweytjens.barberfish.datatype.MaxHRField
import com.jpweytjens.barberfish.datatype.MaxPowerField
import com.jpweytjens.barberfish.datatype.NPField
import com.jpweytjens.barberfish.datatype.PowerField
import com.jpweytjens.barberfish.datatype.PowerZoneField
import com.jpweytjens.barberfish.datatype.SpeedField
import com.jpweytjens.barberfish.datatype.WindField
import com.jpweytjens.barberfish.datatype.applySparklineHeaderChrome
import com.jpweytjens.barberfish.datatype.formatTime
import com.jpweytjens.barberfish.datatype.shared.BackButtonTint
import com.jpweytjens.barberfish.datatype.shared.BarberfishYellow
import com.jpweytjens.barberfish.datatype.shared.ConvertType
import com.jpweytjens.barberfish.datatype.shared.DANGER_ORANGE
import com.jpweytjens.barberfish.datatype.shared.DEFAULT_HR_ZONES
import com.jpweytjens.barberfish.datatype.shared.DEFAULT_POWER_ZONES
import com.jpweytjens.barberfish.datatype.shared.FieldColor
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.Grey100
import com.jpweytjens.barberfish.datatype.shared.Grey200
import com.jpweytjens.barberfish.datatype.shared.Grey400
import com.jpweytjens.barberfish.datatype.shared.Grey500
import com.jpweytjens.barberfish.datatype.shared.OceanBlue
import com.jpweytjens.barberfish.datatype.shared.PREVIEW_DELAY_MS
import com.jpweytjens.barberfish.datatype.shared.RDYLGN_GREEN
import com.jpweytjens.barberfish.datatype.shared.RDYLGN_RED
import com.jpweytjens.barberfish.datatype.shared.TextDark
import com.jpweytjens.barberfish.datatype.shared.ViewSizeConfig
import com.jpweytjens.barberfish.datatype.shared.ZonePalette
import com.jpweytjens.barberfish.datatype.shared.bestTextOnBackground
import com.jpweytjens.barberfish.datatype.shared.mapNeutral
import com.jpweytjens.barberfish.datatype.shared.overviewPreviewBitmap
import com.jpweytjens.barberfish.datatype.shared.remoteViewsToBitmap
import com.jpweytjens.barberfish.datatype.shared.resolveGradeMapTuning
import com.jpweytjens.barberfish.datatype.shared.withDesign
import com.jpweytjens.barberfish.datatype.shared.zoneColor
import com.jpweytjens.barberfish.datatype.shared.zoneLimit
import com.jpweytjens.barberfish.datatype.sparklineHeaderPx
import com.jpweytjens.barberfish.extension.AvailableVersion
import com.jpweytjens.barberfish.extension.AvgPowerFieldConfig
import com.jpweytjens.barberfish.extension.AvgSpeedFieldConfig
import com.jpweytjens.barberfish.extension.AvgSpeedThresholdConfig
import com.jpweytjens.barberfish.extension.CadenceFieldConfig
import com.jpweytjens.barberfish.extension.CadenceSmoothingStream
import com.jpweytjens.barberfish.extension.CadenceThresholdConfig
import com.jpweytjens.barberfish.extension.ChevronEmphasis
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.DeveloperConfig
import com.jpweytjens.barberfish.extension.ETAConfig
import com.jpweytjens.barberfish.extension.EffortFieldConfig
import com.jpweytjens.barberfish.extension.ElevationSimplification
import com.jpweytjens.barberfish.extension.GradeFieldConfig
import com.jpweytjens.barberfish.extension.GradeMapConfig
import com.jpweytjens.barberfish.extension.GradeMapWidth
import com.jpweytjens.barberfish.extension.GradePalette
import com.jpweytjens.barberfish.extension.HRFieldConfig
import com.jpweytjens.barberfish.extension.HRFieldKind
import com.jpweytjens.barberfish.extension.HRMaxPercentFieldConfig
import com.jpweytjens.barberfish.extension.HRZoneFieldConfig
import com.jpweytjens.barberfish.extension.HUDConfig
import com.jpweytjens.barberfish.extension.HUDOverride
import com.jpweytjens.barberfish.extension.HUDScope
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.KarooFilesConfig
import com.jpweytjens.barberfish.extension.LabelSize
import com.jpweytjens.barberfish.extension.LapPowerFieldConfig
import com.jpweytjens.barberfish.extension.MaxHRFieldConfig
import com.jpweytjens.barberfish.extension.MaxPowerFieldConfig
import com.jpweytjens.barberfish.extension.NPFieldConfig
import com.jpweytjens.barberfish.extension.PowerFieldConfig
import com.jpweytjens.barberfish.extension.PowerSmoothingStream
import com.jpweytjens.barberfish.extension.PowerZoneFieldConfig
import com.jpweytjens.barberfish.extension.ProfileHUDs
import com.jpweytjens.barberfish.extension.RouteRemainingConfig
import com.jpweytjens.barberfish.extension.RouteSimplification
import com.jpweytjens.barberfish.extension.SparklineConfig
import com.jpweytjens.barberfish.extension.SparklineMode
import com.jpweytjens.barberfish.extension.SpeedFieldConfig
import com.jpweytjens.barberfish.extension.SpeedSmoothingStream
import com.jpweytjens.barberfish.extension.SpeedThresholdConfig
import com.jpweytjens.barberfish.extension.SpeedThresholdSource
import com.jpweytjens.barberfish.extension.ThresholdMode
import com.jpweytjens.barberfish.extension.TimeConfig
import com.jpweytjens.barberfish.extension.TimeFormat
import com.jpweytjens.barberfish.extension.WindFieldConfig
import com.jpweytjens.barberfish.extension.WindSockConfig
import com.jpweytjens.barberfish.extension.ZoneColorMode
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.ZoneDisplayMode
import com.jpweytjens.barberfish.extension.applyHUDEdit
import com.jpweytjens.barberfish.extension.hudScopeFor
import com.jpweytjens.barberfish.extension.initialHUDSelection
import com.jpweytjens.barberfish.extension.newerThan
import com.jpweytjens.barberfish.extension.resolveHUDConfig
import com.jpweytjens.barberfish.extension.saveAvgPowerFieldConfig
import com.jpweytjens.barberfish.extension.saveAvgSpeedConfig
import com.jpweytjens.barberfish.extension.saveCadenceFieldConfig
import com.jpweytjens.barberfish.extension.saveDataFieldDesignConfig
import com.jpweytjens.barberfish.extension.saveDeveloperConfig
import com.jpweytjens.barberfish.extension.saveETAConfig
import com.jpweytjens.barberfish.extension.saveEffortFieldConfig
import com.jpweytjens.barberfish.extension.saveFieldSparklineConfig
import com.jpweytjens.barberfish.extension.saveGradeFieldConfig
import com.jpweytjens.barberfish.extension.saveGradeMapConfig
import com.jpweytjens.barberfish.extension.saveHRFieldConfig
import com.jpweytjens.barberfish.extension.saveHRMaxPercentFieldConfig
import com.jpweytjens.barberfish.extension.saveHRZoneFieldConfig
import com.jpweytjens.barberfish.extension.saveKarooFilesConfig
import com.jpweytjens.barberfish.extension.saveLapPowerFieldConfig
import com.jpweytjens.barberfish.extension.saveMaxHRFieldConfig
import com.jpweytjens.barberfish.extension.saveMaxPowerFieldConfig
import com.jpweytjens.barberfish.extension.saveNPFieldConfig
import com.jpweytjens.barberfish.extension.savePowerFieldConfig
import com.jpweytjens.barberfish.extension.savePowerZoneFieldConfig
import com.jpweytjens.barberfish.extension.saveRouteRemainingConfig
import com.jpweytjens.barberfish.extension.saveSpeedFieldConfig
import com.jpweytjens.barberfish.extension.saveTimeConfig
import com.jpweytjens.barberfish.extension.saveWindFieldConfig
import com.jpweytjens.barberfish.extension.saveWindSockConfig
import com.jpweytjens.barberfish.extension.saveZoneConfig
import com.jpweytjens.barberfish.extension.setCustom
import com.jpweytjens.barberfish.extension.setHUDCustom
import com.jpweytjens.barberfish.extension.streamConfigSnapshot
import com.jpweytjens.barberfish.extension.streamUpdateRecord
import com.jpweytjens.barberfish.extension.streamUserProfile
import com.jpweytjens.barberfish.extension.updateHUDConfig
import com.jpweytjens.barberfish.log.karooModel
import de.timklge.headwind.client.HeadwindClient
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.ViewConfig
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val STACK_ORDER_OPTIONS = listOf(false to "Distance", true to "Climb")

class MainActivity : ComponentActivity() {

    private lateinit var karooSystem: KarooSystemService

    // Re-checked on every resume: the rider may install Headwind and come straight back.
    private var headwindInstalled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set before the action bar exists, so it never decodes the app icon (ic_extension,
        // 1024 px, scaled up on Karoo densities) only to have it replaced by the bar logo.
        window.setIcon(R.drawable.ic_logo_bar)
        karooSystem = KarooSystemService(applicationContext)
        karooSystem.connect {}
        actionBar?.title =
            android.text.SpannableString(getString(R.string.extension_name)).also {
                it.setSpan(
                    android.text.style.ForegroundColorSpan(android.graphics.Color.BLACK),
                    0,
                    it.length,
                    android.text.Spannable.SPAN_INCLUSIVE_INCLUSIVE,
                )
            }
        actionBar?.setIcon(R.drawable.action_bar_logo)
        actionBar?.setDisplayShowHomeEnabled(true)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(primary = OceanBlue, onPrimary = Color.White)
            ) {
                ConfigScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        headwindInstalled = isHeadwindInstalled()
    }

    // The two-argument overload is the one that runs on the Karoo's Android versions;
    // the flags overload exists only from API 33. A disabled Headwind cannot serve its forecast
    // either, so it counts as absent. The client library's manifest makes the package visible.
    @Suppress("DEPRECATION")
    private fun isHeadwindInstalled(): Boolean = runCatching {
        packageManager.getApplicationInfo(HeadwindClient.SERVICE_PACKAGE, 0).enabled
    }
        .getOrDefault(false)

    override fun onDestroy() {
        karooSystem.disconnect()
        super.onDestroy()
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun ConfigScreen() {
        var hudSlots by remember { mutableStateOf(HUDSlots()) }
        var hudStrip by remember { mutableStateOf(SparklineConfig()) }
        var hudOverrides by remember { mutableStateOf(emptyMap<String, HUDOverride>()) }
        var discoveredProfiles by remember { mutableStateOf(emptyMap<String, String>()) }
        var activeProfileId by remember { mutableStateOf<String?>(null) }
        // The profile whose HUD the card edits; null is Shared. Set once from the first snapshot.
        var hudProfileId by remember { mutableStateOf<String?>(null) }
        var hudProfileChosen by remember { mutableStateOf(false) }
        val pendingHUDWrites = remember { PendingHUDWrites() }
        var fieldSparklineConfig by remember { mutableStateOf(SparklineConfig()) }
        var gradeMapConfig by remember { mutableStateOf(GradeMapConfig()) }
        var karooFilesConfig by remember { mutableStateOf(KarooFilesConfig()) }
        var developerConfig by remember { mutableStateOf(DeveloperConfig()) }
        var powerFieldConfig by remember { mutableStateOf(PowerFieldConfig()) }
        var hrFieldConfig by remember { mutableStateOf(HRFieldConfig()) }
        var avgHrFieldConfig by remember { mutableStateOf(HRFieldConfig()) }
        var lapAvgHrFieldConfig by remember { mutableStateOf(HRFieldConfig()) }
        var lastLapAvgHrFieldConfig by remember { mutableStateOf(HRFieldConfig()) }
        var hrMaxPercentFieldConfig by remember { mutableStateOf(HRMaxPercentFieldConfig()) }
        var maxHrFieldConfig by remember { mutableStateOf(MaxHRFieldConfig()) }
        var hrZoneFieldConfig by remember { mutableStateOf(HRZoneFieldConfig()) }
        var speedFieldConfig by remember { mutableStateOf(SpeedFieldConfig()) }
        var cadenceFieldConfig by remember { mutableStateOf(CadenceFieldConfig()) }
        var windFieldConfig by remember { mutableStateOf(WindFieldConfig()) }
        var windSockConfig by remember { mutableStateOf(WindSockConfig()) }
        var avgPowerFieldConfig by remember { mutableStateOf(AvgPowerFieldConfig()) }
        var npFieldConfig by remember { mutableStateOf(NPFieldConfig()) }
        var lapPowerFieldConfig by remember { mutableStateOf(LapPowerFieldConfig()) }
        var lastLapPowerFieldConfig by remember { mutableStateOf(LapPowerFieldConfig()) }
        var powerZoneFieldConfig by remember { mutableStateOf(PowerZoneFieldConfig()) }
        var maxPowerFieldConfig by remember { mutableStateOf(MaxPowerFieldConfig()) }
        var gradeFieldConfig by remember { mutableStateOf(GradeFieldConfig()) }
        var avgTotalConfig by remember { mutableStateOf(AvgSpeedFieldConfig()) }
        var avgMovingConfig by remember { mutableStateOf(AvgSpeedFieldConfig()) }
        var timeConfig by remember { mutableStateOf(TimeConfig()) }
        var etaConfig by remember { mutableStateOf(ETAConfig()) }
        var effortFieldConfig by remember { mutableStateOf(EffortFieldConfig()) }
        var routeRemainingConfig by remember { mutableStateOf(RouteRemainingConfig()) }
        var zoneConfig by remember { mutableStateOf(ZoneConfig()) }
        var dataFieldDesignConfig by remember { mutableStateOf(DataFieldDesignConfig()) }
        var userProfile by remember {
            mutableStateOf(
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
                    heartRateZones = emptyList(),
                    ftp = 250,
                    powerZones = emptyList(),
                )
            )
        }

        var fieldsExpanded by remember { mutableStateOf(false) }
        var hudExpanded by remember { mutableStateOf(false) }
        var mapExpanded by remember { mutableStateOf(false) }
        var karooFilesExpanded by remember { mutableStateOf(false) }
        var bugReportExpanded by remember { mutableStateOf(false) }
        var etaExpanded by remember { mutableStateOf(false) }
        var palettesExpanded by remember { mutableStateOf(false) }
        var timeExpanded by remember { mutableStateOf(false) }
        var designExpanded by remember { mutableStateOf(false) }
        var availableUpdate by remember { mutableStateOf<AvailableVersion?>(null) }

        LaunchedEffect(Unit) {
            launch {
                streamConfigSnapshot().collect { snapshot ->
                    if (pendingHUDWrites.idle) {
                        hudSlots = snapshot.hud
                        hudStrip = snapshot.hudSparkline
                        hudOverrides = snapshot.hudOverrides
                    }
                    fieldSparklineConfig = snapshot.fieldSparkline
                    gradeMapConfig = snapshot.gradeMap
                    karooFilesConfig = snapshot.karooFiles
                    developerConfig = snapshot.developer
                    powerFieldConfig = snapshot.powerField
                    hrFieldConfig = snapshot.hrField
                    avgHrFieldConfig = snapshot.avgHrField
                    lapAvgHrFieldConfig = snapshot.lapAvgHrField
                    lastLapAvgHrFieldConfig = snapshot.lastLapAvgHrField
                    hrMaxPercentFieldConfig = snapshot.hrMaxPercentField
                    maxHrFieldConfig = snapshot.maxHrField
                    hrZoneFieldConfig = snapshot.hrZoneField
                    speedFieldConfig = snapshot.speedField
                    cadenceFieldConfig = snapshot.cadenceField
                    windFieldConfig = snapshot.windField
                    windSockConfig = snapshot.windSock
                    avgPowerFieldConfig = snapshot.avgPowerField
                    npFieldConfig = snapshot.npField
                    lapPowerFieldConfig = snapshot.lapPowerField
                    lastLapPowerFieldConfig = snapshot.lastLapPowerField
                    powerZoneFieldConfig = snapshot.powerZoneField
                    maxPowerFieldConfig = snapshot.maxPowerField
                    gradeFieldConfig = snapshot.gradeField
                    avgTotalConfig = snapshot.avgSpeedTotal
                    avgMovingConfig = snapshot.avgSpeedMoving
                    timeConfig = snapshot.time
                    etaConfig = snapshot.eta
                    effortFieldConfig = snapshot.effortField
                    routeRemainingConfig = snapshot.routeRemaining
                    zoneConfig = snapshot.zone
                    dataFieldDesignConfig = snapshot.dataFieldDesign
                    discoveredProfiles = snapshot.discoveredProfiles
                    activeProfileId = snapshot.activeProfileId
                    if (!hudProfileChosen) {
                        hudProfileId =
                            initialHUDSelection(snapshot.activeProfileId, snapshot.hudOverrides)
                        hudProfileChosen = true
                    }
                }
            }
            launch { karooSystem.streamUserProfile().collect { userProfile = it } }
            launch {
                streamUpdateRecord().collect {
                    availableUpdate = it.newerThan(BuildConfig.VERSION_CODE)
                }
            }
        }

        val screenshotMode = remember { intent?.getBooleanExtra("screenshot", false) == true }
        CompositionLocalProvider(
            LocalDataFieldDesign provides dataFieldDesignConfig,
            LocalScreenshotMode provides screenshotMode,
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Grey100)) {
                Column(
                    modifier =
                        Modifier.semantics { testTagsAsResourceId = true }
                            .fillMaxSize()
                            .padding(6.dp)
                            .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Left out of screenshots, which must not depend on the published version.
                    availableUpdate
                        ?.takeUnless { screenshotMode }
                        ?.let { UpdateCard(it) { startActivity(storeIntent()) } }

                    CollapsibleSection(
                        section = ConfigSection.PALETTES,
                        expanded = palettesExpanded,
                        onToggle = { palettesExpanded = !palettesExpanded },
                    ) {
                        PalettesSectionContent(zoneConfig, userProfile) { updated ->
                            zoneConfig = updated
                            lifecycleScope.launch { saveZoneConfig(updated) }
                        }
                    } // end Palettes

                    CollapsibleSection(
                        section = ConfigSection.HUD,
                        expanded = hudExpanded,
                        onToggle = { hudExpanded = !hudExpanded },
                    ) {
                        val sharedHud = HUDConfig(hudSlots, hudStrip)
                        val shown = resolveHUDConfig(hudProfileId, hudOverrides, sharedHud)
                        // Applies an edit to the screen's state at once, so a second quick edit
                        // builds on the first, then writes the same change to fresh preferences.
                        fun editHUD(transform: (HUDConfig) -> HUDConfig) {
                            val scope = hudScopeFor(hudProfileId, hudOverrides)
                            val edited =
                                applyHUDEdit(ProfileHUDs(sharedHud, hudOverrides), scope, transform)
                            hudSlots = edited.shared.slots
                            hudStrip = edited.shared.strip
                            hudOverrides = edited.overrides
                            pendingHUDWrites.begin()
                            lifecycleScope.launch {
                                try {
                                    updateHUDConfig(scope, transform)
                                } finally {
                                    pendingHUDWrites.end()
                                }
                            }
                        }
                        HUDProfilePicker(
                            selectedId = hudProfileId,
                            discovered = discoveredProfiles,
                            overrides = hudOverrides,
                            activeId = activeProfileId,
                            onSelect = { hudProfileId = it },
                            onCustomChange = { custom ->
                                hudProfileId?.let { id ->
                                    hudOverrides = setCustom(hudOverrides, id, custom, sharedHud)
                                    pendingHUDWrites.begin()
                                    lifecycleScope.launch {
                                        try {
                                            setHUDCustom(id, custom)
                                        } finally {
                                            pendingHUDWrites.end()
                                        }
                                    }
                                }
                            },
                        )
                        HorizontalDivider(color = Grey200)
                        // Keyed on the profile so switching closes any open slot or strip card.
                        key(hudProfileId) {
                            HUDConfigSection(
                                slots = shown.slots,
                                // Screenshot mode forces the elevation profile On so the HUD shot
                                // always shows it, regardless of the device's stored setting.
                                sparklineConfig =
                                    if (screenshotMode) shown.strip.copy(mode = SparklineMode.ON)
                                    else shown.strip,
                                zoneConfig = zoneConfig,
                                timeCfg = timeConfig,
                                profile = userProfile,
                                onUpdate = { updated -> editHUD { it.copy(slots = updated) } },
                                onSparklineUpdate = { updated ->
                                    editHUD { it.copy(strip = updated) }
                                },
                                enabled =
                                    hudProfileId == null ||
                                        hudScopeFor(hudProfileId, hudOverrides) is HUDScope.Profile,
                            )
                        }
                    } // end HUD

                    CollapsibleSection(
                        section = ConfigSection.DATA_FIELDS,
                        expanded = fieldsExpanded,
                        onToggle = { fieldsExpanded = !fieldsExpanded },
                    ) {
                        var selectedDataField by remember { mutableStateOf<String?>(null) }

                        val powerPreviewStates =
                            remember(powerFieldConfig, userProfile, zoneConfig) {
                                PowerField.previewStates(powerFieldConfig, userProfile, zoneConfig)
                            }
                        val hrPreviewStates =
                            remember(hrFieldConfig, userProfile, zoneConfig) {
                                HRField.previewStates(hrFieldConfig, userProfile, zoneConfig)
                            }
                        val avgHrPreviewStates =
                            remember(avgHrFieldConfig, userProfile, zoneConfig) {
                                AvgHRField.previewStates(avgHrFieldConfig, userProfile, zoneConfig)
                            }
                        val lapAvgHrPreviewStates =
                            remember(lapAvgHrFieldConfig, userProfile, zoneConfig) {
                                LapAvgHRField.previewStates(
                                    lapAvgHrFieldConfig,
                                    userProfile,
                                    zoneConfig,
                                )
                            }
                        val lastLapAvgHrPreviewStates =
                            remember(lastLapAvgHrFieldConfig, userProfile, zoneConfig) {
                                LastLapAvgHRField.previewStates(
                                    lastLapAvgHrFieldConfig,
                                    userProfile,
                                    zoneConfig,
                                )
                            }
                        val hrMaxPercentPreviewStates =
                            remember(hrMaxPercentFieldConfig, userProfile, zoneConfig) {
                                HRMaxPercentField.previewStates(
                                    hrMaxPercentFieldConfig,
                                    userProfile,
                                    zoneConfig,
                                )
                            }
                        val maxHrPreviewStates =
                            remember(maxHrFieldConfig, userProfile, zoneConfig) {
                                MaxHRField.previewStates(maxHrFieldConfig, userProfile, zoneConfig)
                            }
                        val hrZonePreviewStates =
                            remember(hrZoneFieldConfig, userProfile, zoneConfig) {
                                HRZoneField.previewStates(
                                    hrZoneFieldConfig,
                                    userProfile,
                                    zoneConfig,
                                )
                            }
                        val speedPreviewStates =
                            remember(speedFieldConfig, userProfile) {
                                SpeedField.previewStates(speedFieldConfig, userProfile)
                            }
                        val cadencePreviewStates =
                            remember(cadenceFieldConfig) {
                                CadenceField.previewStates(cadenceFieldConfig)
                            }
                        val windPreviewStates =
                            remember(windFieldConfig) { WindField.previewStates(windFieldConfig) }
                        val avgPowerPreviewStates =
                            remember(avgPowerFieldConfig, userProfile, zoneConfig) {
                                AvgPowerField.previewStates(
                                    avgPowerFieldConfig,
                                    userProfile,
                                    zoneConfig,
                                )
                            }
                        val npPreviewStates =
                            remember(npFieldConfig, userProfile, zoneConfig) {
                                NPField.previewStates(npFieldConfig, userProfile, zoneConfig)
                            }
                        val lapPowerPreviewStates =
                            remember(lapPowerFieldConfig, userProfile, zoneConfig) {
                                LapPowerField.previewStates(
                                    lapPowerFieldConfig,
                                    userProfile,
                                    zoneConfig,
                                    isLastLap = false,
                                )
                            }
                        val lastLapPowerPreviewStates =
                            remember(lastLapPowerFieldConfig, userProfile, zoneConfig) {
                                LapPowerField.previewStates(
                                    lastLapPowerFieldConfig,
                                    userProfile,
                                    zoneConfig,
                                    isLastLap = true,
                                )
                            }
                        val powerZonePreviewStates =
                            remember(powerZoneFieldConfig, userProfile, zoneConfig) {
                                PowerZoneField.previewStates(
                                    powerZoneFieldConfig,
                                    userProfile,
                                    zoneConfig,
                                )
                            }
                        val maxPowerPreviewStates =
                            remember(maxPowerFieldConfig, userProfile, zoneConfig) {
                                MaxPowerField.previewStates(
                                    maxPowerFieldConfig,
                                    userProfile,
                                    zoneConfig,
                                )
                            }
                        val gradePreviewStates =
                            remember(gradeFieldConfig, zoneConfig) {
                                GradeField.previewStates(gradeFieldConfig, zoneConfig)
                            }
                        val effortPreviewStates =
                            remember(effortFieldConfig, userProfile) {
                                EffortField.previewStates(userProfile, effortFieldConfig.climbFirst)
                            }

                        ControlLabel("POWER")
                        FieldCard(
                            title = "POWER",
                            typeId = PowerField.TYPE_ID,
                            description = "Current power output",
                            previewFields = powerPreviewStates,
                            colorMode = powerFieldConfig.colorMode,
                            selected = selectedDataField == "POWER",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "POWER") null else "POWER"
                            },
                        ) {
                            ControlLabel("SMOOTHING")
                            SmoothingSlider(
                                options = PowerSmoothingStream.entries,
                                selected = powerFieldConfig.smoothing,
                                label = { it.label },
                                thumbIcon = R.drawable.ic_col_power,
                                onSelected = { stream ->
                                    powerFieldConfig = powerFieldConfig.copy(smoothing = stream)
                                    lifecycleScope.launch { savePowerFieldConfig(powerFieldConfig) }
                                },
                            )
                            ZoneColorSlider(
                                selected = powerFieldConfig.colorMode,
                                onSelected = { mode ->
                                    powerFieldConfig = powerFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch { savePowerFieldConfig(powerFieldConfig) }
                                },
                            )
                        }

                        FieldCard(
                            title = "AVG POWER",
                            typeId = AvgPowerField.TYPE_ID,
                            description = "Average power with zone coloring.",
                            previewFields = avgPowerPreviewStates,
                            colorMode = avgPowerFieldConfig.colorMode,
                            selected = selectedDataField == "AVG POWER",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "AVG POWER") null else "AVG POWER"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = avgPowerFieldConfig.colorMode,
                                onSelected = { mode ->
                                    avgPowerFieldConfig = avgPowerFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveAvgPowerFieldConfig(avgPowerFieldConfig)
                                    }
                                },
                            )
                        }

                        FieldCard(
                            title = "NORMALIZED POWER",
                            typeId = NPField.TYPE_ID,
                            description = "Normalized power with zone coloring.",
                            previewFields = npPreviewStates,
                            colorMode = npFieldConfig.colorMode,
                            selected = selectedDataField == "NP",
                            onSelect = {
                                selectedDataField = if (selectedDataField == "NP") null else "NP"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = npFieldConfig.colorMode,
                                onSelected = { mode ->
                                    npFieldConfig = npFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch { saveNPFieldConfig(npFieldConfig) }
                                },
                            )
                        }

                        FieldCard(
                            title = "LAP AVG POWER",
                            typeId = LapPowerField.typeId(isLastLap = false),
                            description = "Average power this lap with zone coloring.",
                            previewFields = lapPowerPreviewStates,
                            colorMode = lapPowerFieldConfig.colorMode,
                            selected = selectedDataField == "LAP AVG POWER",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "LAP AVG POWER") null
                                    else "LAP AVG POWER"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = lapPowerFieldConfig.colorMode,
                                onSelected = { mode ->
                                    lapPowerFieldConfig = lapPowerFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveLapPowerFieldConfig(
                                            isLastLap = false,
                                            lapPowerFieldConfig,
                                        )
                                    }
                                },
                            )
                        }

                        FieldCard(
                            title = "LAST LAP AVG POWER",
                            typeId = LapPowerField.typeId(isLastLap = true),
                            description = "Average power from the previous lap with zone coloring.",
                            previewFields = lastLapPowerPreviewStates,
                            colorMode = lastLapPowerFieldConfig.colorMode,
                            selected = selectedDataField == "LAST LAP AVG POWER",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "LAST LAP AVG POWER") null
                                    else "LAST LAP AVG POWER"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = lastLapPowerFieldConfig.colorMode,
                                onSelected = { mode ->
                                    lastLapPowerFieldConfig =
                                        lastLapPowerFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveLapPowerFieldConfig(
                                            isLastLap = true,
                                            lastLapPowerFieldConfig,
                                        )
                                    }
                                },
                            )
                        }

                        FieldCard(
                            title = "POWER ZONE",
                            typeId = PowerZoneField.TYPE_ID,
                            description = "Current power zone, with zone coloring.",
                            previewFields = powerZonePreviewStates,
                            colorMode = powerZoneFieldConfig.colorMode,
                            selected = selectedDataField == "POWER ZONE",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "POWER ZONE") null else "POWER ZONE"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = powerZoneFieldConfig.colorMode,
                                onSelected = { mode ->
                                    powerZoneFieldConfig =
                                        powerZoneFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        savePowerZoneFieldConfig(powerZoneFieldConfig)
                                    }
                                },
                            )
                            ZoneDisplaySlider(
                                selected = powerZoneFieldConfig.zoneDisplayMode,
                                onSelected = { mode ->
                                    powerZoneFieldConfig =
                                        powerZoneFieldConfig.copy(zoneDisplayMode = mode)
                                    lifecycleScope.launch {
                                        savePowerZoneFieldConfig(powerZoneFieldConfig)
                                    }
                                },
                            )
                        }

                        FieldCard(
                            title = "MAX POWER",
                            typeId = MaxPowerField.TYPE_ID,
                            description = "Maximum power reached this ride, with zone coloring.",
                            previewFields = maxPowerPreviewStates,
                            colorMode = maxPowerFieldConfig.colorMode,
                            selected = selectedDataField == "MAX POWER",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "MAX POWER") null else "MAX POWER"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = maxPowerFieldConfig.colorMode,
                                onSelected = { mode ->
                                    maxPowerFieldConfig = maxPowerFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveMaxPowerFieldConfig(maxPowerFieldConfig)
                                    }
                                },
                            )
                        }

                        ControlLabel("HEART RATE", modifier = Modifier.padding(top = 8.dp))
                        FieldCard(
                            title = "HEART RATE",
                            typeId = HRField.TYPE_ID,
                            description = "Current heart rate",
                            previewFields = hrPreviewStates,
                            colorMode = hrFieldConfig.colorMode,
                            selected = selectedDataField == "HEART RATE",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "HEART RATE") null else "HEART RATE"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = hrFieldConfig.colorMode,
                                onSelected = { mode ->
                                    hrFieldConfig = hrFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveHRFieldConfig(config = hrFieldConfig)
                                    }
                                },
                            )
                        }

                        FieldCard(
                            title = "AVG HR",
                            typeId = AvgHRField.TYPE_ID,
                            description = "Average heart rate with zone coloring.",
                            previewFields = avgHrPreviewStates,
                            colorMode = avgHrFieldConfig.colorMode,
                            selected = selectedDataField == "AVG HR",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "AVG HR") null else "AVG HR"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = avgHrFieldConfig.colorMode,
                                onSelected = { mode ->
                                    avgHrFieldConfig = avgHrFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveHRFieldConfig(HRFieldKind.AVG, avgHrFieldConfig)
                                    }
                                },
                            )
                        }

                        FieldCard(
                            title = "LAP AVG HR",
                            typeId = LapAvgHRField.TYPE_ID,
                            description = "Average heart rate this lap with zone coloring.",
                            previewFields = lapAvgHrPreviewStates,
                            colorMode = lapAvgHrFieldConfig.colorMode,
                            selected = selectedDataField == "LAP AVG HR",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "LAP AVG HR") null else "LAP AVG HR"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = lapAvgHrFieldConfig.colorMode,
                                onSelected = { mode ->
                                    lapAvgHrFieldConfig = lapAvgHrFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveHRFieldConfig(HRFieldKind.LAP_AVG, lapAvgHrFieldConfig)
                                    }
                                },
                            )
                        }

                        FieldCard(
                            title = "LAST LAP AVG HR",
                            typeId = LastLapAvgHRField.TYPE_ID,
                            description =
                                "Average heart rate from the previous lap with zone coloring.",
                            previewFields = lastLapAvgHrPreviewStates,
                            colorMode = lastLapAvgHrFieldConfig.colorMode,
                            selected = selectedDataField == "LAST LAP AVG HR",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "LAST LAP AVG HR") null
                                    else "LAST LAP AVG HR"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = lastLapAvgHrFieldConfig.colorMode,
                                onSelected = { mode ->
                                    lastLapAvgHrFieldConfig =
                                        lastLapAvgHrFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveHRFieldConfig(
                                            HRFieldKind.LAST_LAP_AVG,
                                            lastLapAvgHrFieldConfig,
                                        )
                                    }
                                },
                            )
                        }

                        FieldCard(
                            title = "%MAX HR",
                            typeId = HRMaxPercentField.TYPE_ID,
                            description =
                                "Current heart rate as a percentage of max HR, with zone coloring.",
                            previewFields = hrMaxPercentPreviewStates,
                            colorMode = hrMaxPercentFieldConfig.colorMode,
                            selected = selectedDataField == "%MAX HR",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "%MAX HR") null else "%MAX HR"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = hrMaxPercentFieldConfig.colorMode,
                                onSelected = { mode ->
                                    hrMaxPercentFieldConfig =
                                        hrMaxPercentFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveHRMaxPercentFieldConfig(hrMaxPercentFieldConfig)
                                    }
                                },
                            )
                        }

                        FieldCard(
                            title = "MAX HR",
                            typeId = MaxHRField.TYPE_ID,
                            description =
                                "Maximum heart rate reached this ride, with zone coloring.",
                            previewFields = maxHrPreviewStates,
                            colorMode = maxHrFieldConfig.colorMode,
                            selected = selectedDataField == "MAX HR",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "MAX HR") null else "MAX HR"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = maxHrFieldConfig.colorMode,
                                onSelected = { mode ->
                                    maxHrFieldConfig = maxHrFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch { saveMaxHRFieldConfig(maxHrFieldConfig) }
                                },
                            )
                        }

                        FieldCard(
                            title = "HR ZONE",
                            typeId = HRZoneField.TYPE_ID,
                            description = "Current heart rate zone, with zone coloring.",
                            previewFields = hrZonePreviewStates,
                            colorMode = hrZoneFieldConfig.colorMode,
                            selected = selectedDataField == "HR ZONE",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "HR ZONE") null else "HR ZONE"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = hrZoneFieldConfig.colorMode,
                                onSelected = { mode ->
                                    hrZoneFieldConfig = hrZoneFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveHRZoneFieldConfig(hrZoneFieldConfig)
                                    }
                                },
                            )
                            ZoneDisplaySlider(
                                selected = hrZoneFieldConfig.zoneDisplayMode,
                                onSelected = { mode ->
                                    hrZoneFieldConfig =
                                        hrZoneFieldConfig.copy(zoneDisplayMode = mode)
                                    lifecycleScope.launch {
                                        saveHRZoneFieldConfig(hrZoneFieldConfig)
                                    }
                                },
                            )
                        }

                        ControlLabel("SPEED", modifier = Modifier.padding(top = 8.dp))
                        FieldCard(
                            title = "SPEED",
                            typeId = SpeedField.TYPE_ID,
                            description = "Current speed",
                            previewFields = speedPreviewStates,
                            colorMode = speedFieldConfig.colorMode,
                            selected = selectedDataField == "SPEED",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "SPEED") null else "SPEED"
                            },
                        ) {
                            ControlLabel("SMOOTHING")
                            SmoothingSlider(
                                options = SpeedSmoothingStream.entries,
                                selected = speedFieldConfig.smoothing,
                                label = { it.label },
                                thumbIcon = R.drawable.ic_col_speed,
                                onSelected = { stream ->
                                    speedFieldConfig = speedFieldConfig.copy(smoothing = stream)
                                    lifecycleScope.launch { saveSpeedFieldConfig(speedFieldConfig) }
                                },
                            )
                            ZoneColorSlider(
                                selected = speedFieldConfig.colorMode,
                                onSelected = { mode ->
                                    speedFieldConfig = speedFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch { saveSpeedFieldConfig(speedFieldConfig) }
                                },
                            )
                            SpeedThresholdControls(
                                config = speedFieldConfig.threshold,
                                profile = userProfile,
                                onConfigChange = { cfg ->
                                    speedFieldConfig = speedFieldConfig.copy(threshold = cfg)
                                    lifecycleScope.launch { saveSpeedFieldConfig(speedFieldConfig) }
                                },
                            )
                        }

                        val avgTotalPreviewStates =
                            remember(avgTotalConfig, userProfile) {
                                AvgSpeedField.previewStates(
                                    avgTotalConfig,
                                    userProfile,
                                    includePaused = true,
                                )
                            }

                        FieldCard(
                            title = "AVG SPEED (TOTAL)",
                            typeId = AvgSpeedField.typeId(includePaused = true),
                            description = "Average speed including paused time.",
                            previewFields = avgTotalPreviewStates,
                            colorMode = avgTotalConfig.colorMode,
                            selected = selectedDataField == "AVG SPEED (TOTAL)",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "AVG SPEED (TOTAL)") null
                                    else "AVG SPEED (TOTAL)"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = avgTotalConfig.colorMode,
                                onSelected = { mode ->
                                    avgTotalConfig = avgTotalConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveAvgSpeedConfig(includePaused = true, avgTotalConfig)
                                    }
                                },
                            )
                            AvgSpeedThresholdControls(
                                config = avgTotalConfig.threshold,
                                profile = userProfile,
                                onConfigChange = { cfg ->
                                    avgTotalConfig = avgTotalConfig.copy(threshold = cfg)
                                    lifecycleScope.launch {
                                        saveAvgSpeedConfig(includePaused = true, avgTotalConfig)
                                    }
                                },
                            )
                        }

                        val avgMovingPreviewStates =
                            remember(avgMovingConfig, userProfile) {
                                AvgSpeedField.previewStates(
                                    avgMovingConfig,
                                    userProfile,
                                    includePaused = false,
                                )
                            }

                        FieldCard(
                            title = "AVG SPEED (MOVING)",
                            typeId = AvgSpeedField.typeId(includePaused = false),
                            description = "Average speed excluding paused time.",
                            previewFields = avgMovingPreviewStates,
                            colorMode = avgMovingConfig.colorMode,
                            selected = selectedDataField == "AVG SPEED (MOVING)",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "AVG SPEED (MOVING)") null
                                    else "AVG SPEED (MOVING)"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = avgMovingConfig.colorMode,
                                onSelected = { mode ->
                                    avgMovingConfig = avgMovingConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveAvgSpeedConfig(includePaused = false, avgMovingConfig)
                                    }
                                },
                            )
                            AvgSpeedThresholdControls(
                                config = avgMovingConfig.threshold,
                                profile = userProfile,
                                onConfigChange = { cfg ->
                                    avgMovingConfig = avgMovingConfig.copy(threshold = cfg)
                                    lifecycleScope.launch {
                                        saveAvgSpeedConfig(includePaused = false, avgMovingConfig)
                                    }
                                },
                            )
                        }

                        ControlLabel("CADENCE", modifier = Modifier.padding(top = 8.dp))
                        FieldCard(
                            title = "CADENCE",
                            typeId = CadenceField.TYPE_ID,
                            description = "Current cadence with threshold coloring.",
                            previewFields = cadencePreviewStates,
                            colorMode = cadenceFieldConfig.colorMode,
                            selected = selectedDataField == "CADENCE",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "CADENCE") null else "CADENCE"
                            },
                        ) {
                            ControlLabel("SMOOTHING")
                            SmoothingSlider(
                                options = CadenceSmoothingStream.entries,
                                selected = cadenceFieldConfig.smoothing,
                                label = { it.label },
                                thumbIcon = R.drawable.ic_cadence,
                                onSelected = { stream ->
                                    cadenceFieldConfig = cadenceFieldConfig.copy(smoothing = stream)
                                    lifecycleScope.launch {
                                        saveCadenceFieldConfig(cadenceFieldConfig)
                                    }
                                },
                            )
                            ZoneColorSlider(
                                selected = cadenceFieldConfig.colorMode,
                                onSelected = { mode ->
                                    cadenceFieldConfig = cadenceFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch {
                                        saveCadenceFieldConfig(cadenceFieldConfig)
                                    }
                                },
                            )
                            CadenceThresholdControls(
                                config = cadenceFieldConfig.threshold,
                                onConfigChange = { cfg ->
                                    cadenceFieldConfig = cadenceFieldConfig.copy(threshold = cfg)
                                    lifecycleScope.launch {
                                        saveCadenceFieldConfig(cadenceFieldConfig)
                                    }
                                },
                            )
                        }

                        ControlLabel("WIND", modifier = Modifier.padding(top = 8.dp))
                        Box(Modifier.alpha(if (headwindInstalled) 1f else 0.45f)) {
                            FieldCard(
                                title = "WIND",
                                typeId = WindField.TYPE_ID,
                                description =
                                    "Headwind speed and direction, from the Headwind extension.",
                                previewFields = windPreviewStates,
                                colorMode = windFieldConfig.colorMode,
                                selected = selectedDataField == "WIND",
                                onSelect = {
                                    selectedDataField =
                                        if (selectedDataField == "WIND") null else "WIND"
                                },
                            ) {
                                if (!headwindInstalled) {
                                    HelperText("Install the Headwind extension to use wind.")
                                } else {
                                    HelperText(
                                        "Speed bins assume the Headwind extension's default unit " +
                                            "for your profile (km/h or mph)."
                                    )
                                    ZoneColorSlider(
                                        selected = windFieldConfig.colorMode,
                                        onSelected = { mode ->
                                            windFieldConfig = windFieldConfig.copy(colorMode = mode)
                                            lifecycleScope.launch {
                                                saveWindFieldConfig(windFieldConfig)
                                            }
                                        },
                                    )
                                    BoolToggleRow(
                                        label = "SHOW ON MAP",
                                        value = windSockConfig.enabled,
                                        onChange = { on ->
                                            windSockConfig = windSockConfig.copy(enabled = on)
                                            lifecycleScope.launch {
                                                saveWindSockConfig(windSockConfig)
                                            }
                                        },
                                        help =
                                            "A windsock ahead of your position, longer with more " +
                                                "wind. On a north-up map it shows true wind " +
                                                "direction.",
                                    )
                                }
                            }
                        }

                        ControlLabel("CLIMBING", modifier = Modifier.padding(top = 8.dp))
                        FieldCard(
                            title = "GRADE",
                            typeId = GradeField.TYPE_ID,
                            description = "Road gradient with color coding.",
                            previewFields = gradePreviewStates,
                            colorMode = gradeFieldConfig.colorMode,
                            selected = selectedDataField == "GRADE",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "GRADE") null else "GRADE"
                            },
                        ) {
                            ZoneColorSlider(
                                selected = gradeFieldConfig.colorMode,
                                onSelected = { mode ->
                                    gradeFieldConfig = gradeFieldConfig.copy(colorMode = mode)
                                    lifecycleScope.launch { saveGradeFieldConfig(gradeFieldConfig) }
                                },
                            )
                            ChoiceRow(
                                label = "DECIMALS",
                                options =
                                    listOf(
                                        ZoneDisplayMode.INTEGER to "Integer",
                                        ZoneDisplayMode.FLOAT to "Decimal",
                                    ),
                                selected = gradeFieldConfig.precision,
                                onSelect = { mode ->
                                    gradeFieldConfig = gradeFieldConfig.copy(precision = mode)
                                    lifecycleScope.launch { saveGradeFieldConfig(gradeFieldConfig) }
                                },
                            )
                            BoolToggleRow(
                                label = "PERCENT SIGN",
                                value = gradeFieldConfig.showPercentSign,
                                onChange = { on ->
                                    gradeFieldConfig = gradeFieldConfig.copy(showPercentSign = on)
                                    lifecycleScope.launch { saveGradeFieldConfig(gradeFieldConfig) }
                                },
                            )
                        }
                        SparklineCard(
                            config = fieldSparklineConfig,
                            zoneConfig = zoneConfig,
                            profile = userProfile,
                            selected = selectedDataField == "PROFILE",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "PROFILE") null else "PROFILE"
                            },
                            onUpdate = { updated ->
                                fieldSparklineConfig = updated
                                lifecycleScope.launch { saveFieldSparklineConfig(updated) }
                            },
                        )

                        ControlLabel("NAVIGATION", modifier = Modifier.padding(top = 8.dp))
                        FieldCard(
                            title = "RIDE REMAINING",
                            typeId = EffortField.TYPE_ID,
                            description = "Distance and ascent remaining, stacked.",
                            previewFields = effortPreviewStates,
                            colorMode = ZoneColorMode.NONE,
                            selected = selectedDataField == "RIDE REMAINING",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "RIDE REMAINING") null
                                    else "RIDE REMAINING"
                            },
                        ) {
                            ChoiceRow(
                                label = "STACK ORDER",
                                options = STACK_ORDER_OPTIONS,
                                selected = effortFieldConfig.climbFirst,
                                onSelect = {
                                    effortFieldConfig = effortFieldConfig.copy(climbFirst = it)
                                    lifecycleScope.launch {
                                        saveEffortFieldConfig(effortFieldConfig)
                                    }
                                },
                            )
                        }

                        RouteRemainingCard(
                            config = routeRemainingConfig,
                            selected = selectedDataField == "OVERVIEW",
                            onSelect = {
                                selectedDataField =
                                    if (selectedDataField == "OVERVIEW") null else "OVERVIEW"
                            },
                            onUpdate = { updated ->
                                routeRemainingConfig = updated
                                lifecycleScope.launch { saveRouteRemainingConfig(updated) }
                            },
                        )
                    } // end Fields

                    CollapsibleSection(
                        section = ConfigSection.MAP,
                        expanded = mapExpanded,
                        onToggle = { mapExpanded = !mapExpanded },
                    ) {
                        var gradeMapExpanded by remember { mutableStateOf(false) }
                        GradeMapCard(
                            config = gradeMapConfig,
                            sparklineConfig = fieldSparklineConfig,
                            gradePalette = zoneConfig.gradePalette,
                            selected = gradeMapExpanded,
                            onSelect = { gradeMapExpanded = !gradeMapExpanded },
                            onUpdate = { updated ->
                                gradeMapConfig = updated
                                lifecycleScope.launch { saveGradeMapConfig(updated) }
                            },
                        )
                    } // end Map

                    CollapsibleSection(
                        section = ConfigSection.ETA,
                        expanded = etaExpanded,
                        onToggle = { etaExpanded = !etaExpanded },
                    ) {
                        ControlLabel("PRIOR SPEED")
                        HelperText(
                            "Initial average speed (${ConvertType.SPEED.unit(userProfile)}) used for ETA until enough ride data is collected. " +
                                "Set to 0 to disable."
                        )
                        NumberInput(
                            value = etaConfig.priorSpeedKph,
                            unit = speedInputUnit(userProfile),
                            placeholder = "Speed (${ConvertType.SPEED.unit(userProfile)})",
                            onValueChange = { kph ->
                                etaConfig = ETAConfig(priorSpeedKph = kph)
                                lifecycleScope.launch { saveETAConfig(etaConfig) }
                            },
                        )
                    }

                    CollapsibleSection(
                        section = ConfigSection.TIME,
                        expanded = timeExpanded,
                        onToggle = { timeExpanded = !timeExpanded },
                    ) {
                        TimeFormatPills(
                            selected = timeConfig.format,
                            onSelected = { format ->
                                timeConfig = TimeConfig(format)
                                lifecycleScope.launch { saveTimeConfig(timeConfig) }
                            },
                        )
                        TimeFormatPreview(format = timeConfig.format)
                    } // end Time
                    CollapsibleSection(
                        section = ConfigSection.DATA_FIELD_DESIGN,
                        expanded = designExpanded,
                        onToggle = { designExpanded = !designExpanded },
                    ) {
                        DataFieldDesignSectionContent(dataFieldDesignConfig) { updated ->
                            dataFieldDesignConfig = updated
                            lifecycleScope.launch { saveDataFieldDesignConfig(updated) }
                        }
                    } // end Data Field Design
                    CollapsibleSection(
                        section = ConfigSection.KAROO_FILES,
                        expanded = karooFilesExpanded,
                        onToggle = { karooFilesExpanded = !karooFilesExpanded },
                    ) {
                        val saveKarooFiles: suspend (KarooFilesConfig) -> Unit = { updated ->
                            karooFilesConfig = updated
                            saveKarooFilesConfig(updated)
                        }
                        KarooFilesSection(
                            config = karooFilesConfig,
                            onUpdate = { updated ->
                                lifecycleScope.launch { saveKarooFiles(updated) }
                            },
                            save = saveKarooFiles,
                        )
                    } // end Karoo files
                    CollapsibleSection(
                        section = ConfigSection.BUG_REPORT,
                        expanded = bugReportExpanded,
                        onToggle = { bugReportExpanded = !bugReportExpanded },
                    ) {
                        BugReportSection(
                            config = developerConfig,
                            onUpdate = { updated ->
                                developerConfig = updated
                                lifecycleScope.launch { saveDeveloperConfig(updated) }
                            },
                            model = { karooModel(karooSystem.hardwareType) },
                        )
                    } // end Report a bug
                    ConfigFooter(screenshotMode)
                }
                if (!screenshotMode) {
                    // Hidden in screenshot mode so it never overlaps a field's config in a shot.
                    Box(
                        modifier =
                            Modifier.align(Alignment.BottomStart)
                                .padding(bottom = 16.dp)
                                .offset(x = (-8).dp)
                                .size(width = 62.dp, height = 50.dp)
                                .clip(RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp))
                                .background(BackButtonTint)
                                .clickable { finish() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = "Back",
                            modifier = Modifier.size(18.dp),
                            tint = Color.Black,
                        )
                    }
                }
            } // end Box
        }
    }
}

// Duration (ms) of expand/shrink/chevron animations for collapsible sections and cards.
internal const val SECTION_ANIM_MS = 200

private val GRADE_MAP_TUNING_OPTIONS = listOf(true to "Sync", false to "Independent")

@Composable
internal fun GradeMapCard(
    config: GradeMapConfig,
    sparklineConfig: SparklineConfig,
    gradePalette: GradePalette,
    selected: Boolean,
    onSelect: () -> Unit,
    onUpdate: (GradeMapConfig) -> Unit,
) {
    ExpandableCard(
        title = "GRADE MAP",
        selected = selected,
        onSelect = onSelect,
        headerExtra = {
            HelperText("Gradient-colour upcoming climbs along the route on the map.")
        },
    ) {
        BoolToggleRow(
            label = "ENABLED",
            value = config.enabled,
            onChange = { onUpdate(config.copy(enabled = it)) },
        )

        // Always shown: when off it draws the route the way the Karoo map does, so the toggle
        // compares the two looks in place.
        GradeMapPreview(
            config = config,
            sparklineConfig = sparklineConfig,
            gradePalette = gradePalette,
        )

        if (config.enabled) {
            ChoiceRow(
                label = "TUNING",
                options = GRADE_MAP_TUNING_OPTIONS,
                selected = config.syncWithSparkline,
                onSelect = { onUpdate(config.copy(syncWithSparkline = it)) },
                help = "Tune the map with the Profile field in Data fields, or set it on its own.",
            )

            if (config.syncWithSparkline) {
                // Display only: the edges are the sparkline's, resolved exactly as the overlay
                // renders them, so the bar shows which bands the map paints and which fall
                // back to the map neutral.
                val effTuning = resolveGradeMapTuning(config, sparklineConfig, gradePalette)
                GradeBandSlider(
                    palette = gradePalette,
                    climbEdge = effTuning.climbEdge,
                    descentEdge = effTuning.descentEdge,
                    onClimbEdgeChange = {},
                    onDescentEdgeChange = {},
                    neutral = mapNeutral(gradePalette, readable = false),
                    enabled = false,
                )
            } else {
                // Effective edges, not the map's own resolution: per resolveGradeMapTuning's
                // contract the unsynced overlay keeps following the sparkline's descent edge
                // until something deliberately writes GradeMapConfig.descentEdge. The handles
                // sit at the grades the fill actually starts at, and each side is written only
                // when its own handle moves, so dragging the climb handle never pins the
                // descent side.
                val effTuning = resolveGradeMapTuning(config, sparklineConfig, gradePalette)
                LabeledHelper("EMPHASIS") {
                    HelperText(
                        "Filter out gentle grades so meaningful climbs and descents stand out. " +
                            "Grades between the handles keep the map's neutral colour."
                    )
                }
                GradeBandSlider(
                    palette = gradePalette,
                    climbEdge = effTuning.climbEdge,
                    descentEdge = effTuning.descentEdge,
                    onClimbEdgeChange = { onUpdate(config.copy(climbEdge = it)) },
                    onDescentEdgeChange = { onUpdate(config.copy(descentEdge = it)) },
                    neutral = mapNeutral(gradePalette, readable = false),
                )

                LabeledHelper("SIMPLIFICATION") {
                    HelperText("Merges small elevation wiggles into larger same-colour blocks.")
                }
                SegmentedRow(
                    options = ElevationSimplification.entries.map { it to it.label },
                    selected = config.simplification,
                    onSelect = { onUpdate(config.copy(simplification = it)) },
                )
            }

            ChoiceRow(
                label = "WIDTH",
                options = GradeMapWidth.entries.map { it to it.label },
                selected = config.width,
                onSelect = { onUpdate(config.copy(width = it)) },
                help =
                    "Narrow leaves the Karoo's arrows in view. Medium covers most of them " +
                        "with its own chevrons. Wide covers them all.",
            )

            // The narrow band draws no chevrons, so their spacing has nothing to act on.
            if (config.width.drawsChevrons) {
                ChoiceRow(
                    label = "CHEVRON SPACING",
                    options = ChevronEmphasis.entries.map { it to it.label },
                    selected = ChevronEmphasis.nearest(config.chevronBlend),
                    onSelect = { onUpdate(config.copy(chevronBlend = it.alpha)) },
                    help = "Bunch chevrons on the steepest ramps, or where the gradient shifts.",
                )
            }
        }
    }
}

@Composable
internal fun ControlLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = TextDark,
    )
}

@Composable
internal fun HelperText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, fontSize = 12.sp, lineHeight = 14.sp, color = Grey500)
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, fontSize = 10.sp, lineHeight = 12.sp, color = Grey500)
}

@Composable
internal fun LabeledHelper(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        ControlLabel(label)
        content()
    }
}

@Composable
internal fun <T> ChoiceRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    help: String? = null,
    trackColor: Color = Color.White,
    labelModifier: Modifier = Modifier,
) {
    if (help != null) LabeledHelper(label, labelModifier) { HelperText(help) }
    else ControlLabel(label, labelModifier)
    SegmentedRow(
        options = options,
        selected = selected,
        onSelect = onSelect,
        trackColor = trackColor,
    )
}

@Composable
internal fun BoolToggleRow(
    label: String,
    value: Boolean,
    onChange: (Boolean) -> Unit,
    help: String? = null,
    trackColor: Color = Color.White,
    labelModifier: Modifier = Modifier,
) =
    ChoiceRow(
        label,
        listOf(false to "Off", true to "On"),
        value,
        onChange,
        help,
        trackColor,
        labelModifier,
    )

@Composable
internal fun <T> SmoothingSlider(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelected: (T) -> Unit,
    thumbIcon: Int? = null,
) {
    val density = LocalDensity.current
    val thumbSizeDp = 40.dp
    val dotSizeDp = 10.dp
    val trackHeightDp = 18.dp // slightly taller than dotSizeDp

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BoxWithConstraints(
            modifier =
                Modifier.fillMaxWidth().height(thumbSizeDp).pointerInput(options, onSelected) {
                    val slotWidthPx = size.width.toFloat() / options.size
                    fun idxAt(x: Float) = ((x / slotWidthPx).toInt()).coerceIn(0, options.size - 1)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        onSelected(options[idxAt(down.position.x)])
                        var event = awaitPointerEvent()
                        while (event.changes.any { it.pressed }) {
                            val change = event.changes.firstOrNull() ?: break
                            change.consume()
                            onSelected(options[idxAt(change.position.x)])
                            event = awaitPointerEvent()
                        }
                    }
                }
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat()
            val slotWidthPx = totalWidthPx / options.size
            val thumbSizePx = with(density) { thumbSizeDp.toPx() }
            val dotSizePx = with(density) { dotSizeDp.toPx() }
            val selectedIdx = options.indexOf(selected).coerceAtLeast(0)
            val thumbCenterX = (selectedIdx + 0.5f) * slotWidthPx

            // White pill track
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(trackHeightDp)
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
            )
            // Dots at each stop position
            options.forEachIndexed { index, _ ->
                val cx = (index + 0.5f) * slotWidthPx
                Box(
                    modifier =
                        Modifier.size(dotSizeDp)
                            .align(Alignment.CenterStart)
                            .offset { IntOffset((cx - dotSizePx / 2).toInt(), 0) }
                            .clip(CircleShape)
                            .background(Grey400)
                )
            }
            // Thumb on top
            Box(
                modifier =
                    Modifier.size(thumbSizeDp)
                        .align(Alignment.CenterStart)
                        .offset { IntOffset((thumbCenterX - thumbSizePx / 2).toInt(), 0) }
                        .clip(CircleShape)
                        .background(Grey400),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbIcon != null) {
                    Icon(
                        painter = painterResource(thumbIcon),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        // Labels — equal-weight slots aligned with dots
        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { option ->
                Text(
                    text = label(option),
                    modifier = Modifier.weight(1f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    color = TextDark,
                    fontWeight = if (option == selected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

// The config screen's seven sections, in on-screen order. Titles, tags, descriptions,
// and icons live here once; ConfigScreen and the screenshot render test both draw from it.
internal enum class ConfigSection(
    val title: String,
    val tag: String,
    val description: String,
    val icon: Int,
) {
    PALETTES(
        "Palettes",
        "palettes",
        "Zone and grade color palettes",
        R.drawable.ic_section_palette,
    ),
    HUD("HUD", "hud", "Slots and layout for the heads-up display", R.drawable.ic_section_hud),
    DATA_FIELDS(
        "Data fields",
        "data-fields",
        "Per-field settings for the standalone fields",
        R.drawable.ic_section_fields,
    ),
    MAP("Map", "map", "Overlays drawn on the Karoo map", R.drawable.ic_section_map),
    ETA("ETA", "eta", "Time of arrival estimation", R.drawable.ic_finish_flag),
    TIME("Time", "time", "Format for time and duration fields", R.drawable.ic_stopwatch),
    DATA_FIELD_DESIGN(
        "Data Field Design",
        "data-field-design",
        "Match Karoo's icon and label-size settings for Barberfish fields",
        R.drawable.ic_section_grid,
    ),
    KAROO_FILES(
        "Karoo files",
        "karoo-files",
        "Offline maps read from the Karoo",
        R.drawable.ic_section_files,
    ),
    BUG_REPORT(
        "Report a bug",
        "bug-report",
        "Debug log, kept on this Karoo",
        R.drawable.ic_section_bug_report,
    ),
}

/** Tells the rider a newer version is in their channel; a tap opens the extension store. */
@Composable
private fun UpdateCard(version: AvailableVersion, onOpen: () -> Unit) {
    Column(
        modifier =
            Modifier.testTag("bf:update")
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(BarberfishYellow)
                .clickable(onClick = onOpen)
                .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            "${stringResource(R.string.extension_name)} ${version.name} is available".uppercase(),
            color = Color.Black,
            style =
                MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
        )
        Text(
            "Tap to update in the extension store.",
            color = Color.Black,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
internal fun CollapsibleSection(
    section: ConfigSection,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            Modifier.testTag("bf:section:${section.tag}")
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, Grey200, RoundedCornerShape(6.dp))
                .background(Color.White)
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .pointerInput(onToggle) { detectTapGestures(onTap = { onToggle() }) }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = painterResource(section.icon),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        section.title.uppercase(),
                        style =
                            MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                    )
                }
                HelperText(section.description)
            }
            val rotation by
                animateFloatAsState(
                    if (expanded) 0f else 90f,
                    label = "chevron",
                    animationSpec = tween(SECTION_ANIM_MS),
                )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = if (expanded) "Collapse" else "Expand",
                modifier = Modifier.size(32.dp).rotate(rotation),
            )
        }
        var everExpanded by remember { mutableStateOf(expanded) }
        if (expanded) everExpanded = true
        if (everExpanded) {
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = tween(SECTION_ANIM_MS)),
                exit = shrinkVertically(animationSpec = tween(SECTION_ANIM_MS)),
            ) {
                Column(
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    content = content,
                )
            }
        }
    }
}

internal val LocalDataFieldDesign = staticCompositionLocalOf { DataFieldDesignConfig() }

// True while the config screen is driven by the screenshot capture tool (launched with the
// `bfCapture` intent extra). Freezes the HUD preview animation so shots are reproducible; inert
// in normal use.
internal val LocalScreenshotMode = staticCompositionLocalOf { false }

private val FIELD_PREVIEW_WIDTH = 120.dp
private val FIELD_PREVIEW_HEIGHT = 80.dp

@Composable
private fun FieldPreviewBox(previewFields: List<FieldState>, colorMode: ZoneColorMode) {
    val densityValue = LocalDensity.current.density
    val widthPx = (FIELD_PREVIEW_WIDTH.value * densityValue).toInt()
    val heightPx = (FIELD_PREVIEW_HEIGHT.value * densityValue).toInt()
    val design = LocalDataFieldDesign.current
    val sizeConfig =
        remember(widthPx, design) {
            ViewSizeConfig.STANDARD.copy(cellWidthPxOverride = widthPx.toFloat()).withDesign(design)
        }
    var index by remember { mutableIntStateOf(0) }
    val screenshotMode = LocalScreenshotMode.current
    LaunchedEffect(previewFields, screenshotMode) {
        index = 0
        if (screenshotMode)
            return@LaunchedEffect // freeze on the first state for reproducible shots
        while (true) {
            delay(PREVIEW_DELAY_MS)
            index = (index + 1) % previewFields.size
        }
    }
    val field = previewFields[index.coerceAtMost(previewFields.size - 1)]
    val bitmap = rememberFieldPreviewBitmap(field, colorMode, sizeConfig, widthPx, heightPx)
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        modifier =
            Modifier.width(FIELD_PREVIEW_WIDTH)
                .height(FIELD_PREVIEW_HEIGHT)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isSystemInDarkTheme()) Color.Black else Color.White),
        contentScale = ContentScale.FillBounds,
    )
}

// Position dot sweeps start→end on a loop; quantized to OVERVIEW_PREVIEW_STEPS so the field
// bitmap re-rasterizes at ~10 fps rather than every animation frame.
private const val OVERVIEW_PREVIEW_SWEEP_MS = 6000
private const val OVERVIEW_PREVIEW_STEPS = 60

@Composable
private fun OverviewPreviewBox(targetCount: Int, showHeader: Boolean) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val isNight = isSystemInDarkTheme()
    val widthPx = (FIELD_PREVIEW_WIDTH.value * density).toInt()
    val heightPx = (FIELD_PREVIEW_HEIGHT.value * density).toInt()

    val transition = rememberInfiniteTransition(label = "overviewDot")
    val sweep by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation =
                        tween(durationMillis = OVERVIEW_PREVIEW_SWEEP_MS, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "overviewDotFraction",
        )
    val step = (sweep * OVERVIEW_PREVIEW_STEPS).toInt().coerceIn(0, OVERVIEW_PREVIEW_STEPS)

    // Rasterize the same field RemoteViews the live cell uses (header + full-bleed profile), at
    // the standard preview size, so the preview matches the live field and the other previews.
    val bitmap =
        remember(widthPx, heightPx, isNight, targetCount, step, showHeader) {
            val positionFraction = step / OVERVIEW_PREVIEW_STEPS.toFloat()
            val sizeConfig = ViewSizeConfig.STANDARD.copy(cellWidthPxOverride = widthPx.toFloat())
            val headerPx = if (showHeader) sparklineHeaderPx(sizeConfig, density) else 0
            val imgH = (heightPx - headerPx).coerceAtLeast(1)
            val spark = overviewPreviewBitmap(widthPx, imgH, isNight, targetCount, positionFraction)
            val rv = RemoteViews(context.packageName, R.layout.barberfish_sparkline)
            if (showHeader) {
                applySparklineHeaderChrome(
                    rv,
                    context.getString(R.string.route_remaining_name),
                    R.drawable.ic_landscape,
                    sizeConfig,
                    ViewConfig.Alignment.RIGHT,
                    context,
                )
            } else {
                rv.setViewVisibility(R.id.field_header, android.view.View.GONE)
            }
            if (spark != null) rv.setImageViewBitmap(R.id.sparkline_image, spark)
            remoteViewsToBitmap(rv, widthPx, heightPx, context)
        }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        modifier =
            Modifier.width(FIELD_PREVIEW_WIDTH)
                .height(FIELD_PREVIEW_HEIGHT)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isNight) Color.Black else Color.White),
        contentScale = ContentScale.FillBounds,
    )
}

@Composable
private fun RouteRemainingCard(
    config: RouteRemainingConfig,
    selected: Boolean,
    onSelect: () -> Unit,
    onUpdate: (RouteRemainingConfig) -> Unit,
) {
    ExpandableCard(
        title = "OVERVIEW",
        selected = selected,
        onSelect = onSelect,
        testTag = "bf:field:route-remaining",
        headerExtra = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HelperText(
                    "Whole-route elevation profile with your position.",
                    modifier = Modifier.weight(1f),
                )
                OverviewPreviewBox(config.simplification.targetCount, config.showHeader)
            }
        },
    ) {
        ChoiceRow(
            label = "SIMPLIFICATION",
            options = RouteSimplification.entries.map { it to it.label },
            selected = config.simplification,
            onSelect = { onUpdate(config.copy(simplification = it)) },
            help = "Smooths the whole-route profile into broader strokes.",
        )
        BoolToggleRow(
            label = "HEADER",
            value = config.showHeader,
            onChange = { onUpdate(config.copy(showHeader = it)) },
            help = "Show the field name and icon above the profile.",
        )
    }
}

// Shared expand/collapse shell for FieldCard and SparklineCard. The header shows
// `title` always; `headerExtra` (description + preview) animates in while selected,
// and `controls` is the Grey200 body revealed below. The everSelected gate lazy-mounts
// the animated regions so the collapse animation can play on first deselect.
@Composable
internal fun ExpandableCard(
    title: String,
    selected: Boolean,
    onSelect: () -> Unit,
    testTag: String? = null,
    headerExtra: (@Composable () -> Unit)? = null,
    controls: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, Grey200, RoundedCornerShape(6.dp))
    ) {
        var everSelected by remember { mutableStateOf(selected) }
        if (selected) everSelected = true
        Column(
            modifier =
                Modifier.fillMaxWidth().background(Grey100).padding(12.dp).pointerInput(onSelect) {
                    detectTapGestures(onTap = { onSelect() })
                },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ControlLabel(title)
            if (everSelected && headerExtra != null) {
                AnimatedVisibility(
                    visible = selected,
                    enter = expandVertically(animationSpec = tween(SECTION_ANIM_MS)),
                    exit = shrinkVertically(animationSpec = tween(SECTION_ANIM_MS)),
                ) {
                    headerExtra()
                }
            }
        }
        if (everSelected) {
            AnimatedVisibility(
                visible = selected,
                enter = expandVertically(animationSpec = tween(SECTION_ANIM_MS)),
                exit = shrinkVertically(animationSpec = tween(SECTION_ANIM_MS)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().background(Grey200).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = controls,
                )
            }
        }
    }
}

@Composable
private fun FieldCard(
    title: String,
    typeId: String,
    description: String,
    previewFields: List<FieldState>,
    colorMode: ZoneColorMode,
    selected: Boolean,
    onSelect: () -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
) {
    ExpandableCard(
        title = title,
        selected = selected,
        onSelect = onSelect,
        testTag = "bf:field:$typeId",
        headerExtra = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HelperText(description, modifier = Modifier.weight(1f))
                FieldPreviewBox(previewFields, colorMode)
            }
        },
        controls = controls,
    )
}

@Composable
private fun ThresholdLegend() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Target\n") }
                withStyle(SpanStyle(color = RDYLGN_RED)) { append("red") }
                append(" · target · ")
                withStyle(SpanStyle(color = RDYLGN_GREEN)) { append("green") }
            },
            fontSize = 12.sp,
            color = Grey500,
        )
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Min / Max\n") }
                withStyle(SpanStyle(color = RDYLGN_RED)) { append("red") }
                append(" · ")
                withStyle(SpanStyle(color = DANGER_ORANGE)) { append("orange") }
                append(" · min · ")
                withStyle(SpanStyle(color = RDYLGN_GREEN)) { append("green") }
                append(" · max · ")
                withStyle(SpanStyle(color = DANGER_ORANGE)) { append("orange") }
                append(" · ")
                withStyle(SpanStyle(color = RDYLGN_RED)) { append("red") }
            },
            fontSize = 12.sp,
            color = Grey500,
        )
        HelperText("Leave fields empty to disable.")
    }
}

@Composable
internal fun ZoneColorSlider(selected: ZoneColorMode, onSelected: (ZoneColorMode) -> Unit) =
    ChoiceRow(
        "ZONE COLOR",
        ZoneColorMode.entries.map { it to it.label },
        selected,
        onSelected,
        labelModifier = Modifier.testTag("bf:field:zone-color"),
    )

@Composable
internal fun ZoneDisplaySlider(selected: ZoneDisplayMode, onSelected: (ZoneDisplayMode) -> Unit) =
    ChoiceRow("ZONE DISPLAY", ZoneDisplayMode.entries.map { it to it.label }, selected, onSelected)

@Composable
private fun TimeFormatPills(selected: TimeFormat, onSelected: (TimeFormat) -> Unit) {
    SegmentedRow(
        options = TimeFormat.entries.map { it to it.label },
        selected = selected,
        onSelect = onSelected,
        trackColor = Grey100,
    )
}

@Composable
internal fun PalettesSectionContent(
    zoneConfig: ZoneConfig,
    profile: UserProfile,
    onUpdate: (ZoneConfig) -> Unit,
) {
    EnumDropdown(
        title = "Power zones",
        entries = ZonePalette.entries,
        selected = zoneConfig.powerPalette,
        label = ::zonePaletteLabel,
        onSelected = { palette -> onUpdate(zoneConfig.copy(powerPalette = palette)) },
    )
    ZonePalettePreview(
        palette = zoneConfig.powerPalette,
        isHr = false,
        zoneCount = zoneLimit(profile.powerZones, DEFAULT_POWER_ZONES),
    )

    EnumDropdown(
        title = "HR zones",
        entries = ZonePalette.entries,
        selected = zoneConfig.hrPalette,
        label = ::zonePaletteLabel,
        onSelected = { palette -> onUpdate(zoneConfig.copy(hrPalette = palette)) },
    )
    ZonePalettePreview(
        palette = zoneConfig.hrPalette,
        isHr = true,
        zoneCount = zoneLimit(profile.heartRateZones, DEFAULT_HR_ZONES),
    )

    EnumDropdown(
        title = "Grade",
        entries = GradePalette.entries,
        selected = zoneConfig.gradePalette,
        label = { it.label },
        onSelected = { palette -> onUpdate(zoneConfig.copy(gradePalette = palette)) },
    )
    GradePalettePreview(palette = zoneConfig.gradePalette)
}

@Composable
internal fun DataFieldDesignSectionContent(
    config: DataFieldDesignConfig,
    onUpdate: (DataFieldDesignConfig) -> Unit,
) {
    BoolToggleRow(
        label = "DATA ICONS",
        value = config.showIcons,
        onChange = { on -> onUpdate(config.copy(showIcons = on)) },
        help = "Show the icon in each field header.",
        trackColor = Grey100,
        labelModifier = Modifier.testTag("bf:dfd:data-icons"),
    )

    ControlLabel("LABEL SIZE")
    HelperText("Header label size on dense (2-column) pages.")
    SegmentedRow(
        options = LabelSize.entries.map { it to it.label },
        selected = config.labelSize,
        onSelect = { size -> onUpdate(config.copy(labelSize = size)) },
        modifier = Modifier.testTag("bf:dfd:label-size"),
        trackColor = Grey100,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun <T> EnumDropdown(
    title: String,
    entries: List<T>,
    selected: T,
    label: (T) -> String,
    onSelected: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = label(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text(title) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier =
                Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            entries.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(label(entry)) },
                    onClick = {
                        onSelected(entry)
                        expanded = false
                    },
                )
            }
        }
    }
}

private fun zonePaletteLabel(palette: ZonePalette) =
    when (palette) {
        ZonePalette.KAROO -> "Karoo"
        ZonePalette.BARBERFISH -> "Barberfish"
        ZonePalette.WAHOO_GEN3 -> "Wahoo"
        ZonePalette.WAHOO_LEGACY -> "Wahoo (legacy)"
        ZonePalette.INTERVALS -> "Intervals.icu"
        ZonePalette.ZWIFT -> "Zwift"
        ZonePalette.HSLUV -> "HSLuv"
    }

// Two-row preview demonstrating how the selected palette renders in each
// color mode. Top row (Text): palette color drawn as text on the datafield
// dark bg, using the contrast-tuned variant. Bottom row (Fill): palette
// color as cell fill with auto-picked text on top via bestTextOnBackground.
@Composable
private fun ZonePalettePreview(palette: ZonePalette, isHr: Boolean, zoneCount: Int) {
    val labels = (1..zoneCount).map { "Z$it" }
    val isNightMode = isSystemInDarkTheme()
    val textColors =
        (1..zoneCount).map { z ->
            zoneColor(
                FieldColor.Zone(z, zoneCount, palette, isHr),
                readable = true,
                isNightMode = isNightMode,
            )
        }
    val fillColors =
        (1..zoneCount).map { z ->
            zoneColor(FieldColor.Zone(z, zoneCount, palette, isHr), readable = false)
        }
    DualRowPalettePreview(labels = labels, textRowColors = textColors, fillRowColors = fillColors)
}

@Composable
private fun GradePalettePreview(palette: GradePalette) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Caption("Text mode (top) · Fill mode (bottom)")
        Spacer(modifier = Modifier.height(2.dp))
        ProportionalGradePreview(palette)
    }
}

@Composable
private fun DualRowPalettePreview(
    labels: List<String>,
    textRowColors: List<Color>,
    fillRowColors: List<Color>,
) {
    val textRowBg = if (isSystemInDarkTheme()) Color.Black else Color.White
    Column(modifier = Modifier.fillMaxWidth()) {
        Caption("Text mode (top) · Fill mode (bottom)")
        Spacer(modifier = Modifier.height(2.dp))
        Row(modifier = Modifier.fillMaxWidth().height(28.dp).background(textRowBg)) {
            labels.forEachIndexed { i, label ->
                PreviewSwatch(label = label, bg = textRowBg, text = textRowColors[i])
            }
        }
        Row(modifier = Modifier.fillMaxWidth().height(28.dp)) {
            labels.forEachIndexed { i, label ->
                val fill = fillRowColors[i]
                PreviewSwatch(label = label, bg = fill, text = bestTextOnBackground(fill))
            }
        }
    }
}

@Composable
private fun RowScope.PreviewSwatch(label: String, bg: Color, text: Color) {
    Box(
        modifier = Modifier.weight(1f).fillMaxHeight().background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, fontSize = 10.sp, color = text, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TimeFormatPreview(format: TimeFormat) {
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .background(
                    if (isSystemInDarkTheme()) Color.Black else Color.White,
                    RoundedCornerShape(6.dp),
                )
                .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = formatTime(5025L, format),
            style =
                MaterialTheme.typography.displaySmall.copy(
                    color = if (isSystemInDarkTheme()) Color.White else Color.Black
                ),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CommitOnFocusLossTextField(
    text: String,
    onTextChange: (String) -> Unit,
    onCommit: () -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
) {
    val focusManager = LocalFocusManager.current
    var wasFocused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        placeholder = {
            Text(placeholder, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions =
            KeyboardActions(
                onDone = {
                    onCommit()
                    focusManager.clearFocus()
                }
            ),
        modifier =
            Modifier.fillMaxWidth().onFocusChanged { state ->
                if (wasFocused && !state.isFocused) onCommit()
                wasFocused = state.isFocused
            },
    )
}

/** How a number is shown to and read from the rider: display units, formatting, keyboard. */
private class InputUnit(
    val format: (Double) -> String,
    val parse: (Double) -> Double,
    val keyboardType: KeyboardType,
)

/** A stored speed as a speed input shows it: display units, one decimal like the speed fields. */
internal fun formatSpeedInput(valueKph: Double, profile: UserProfile): String =
    "%.1f".format(Locale.ROOT, ConvertType.SPEED.toDisplay(valueKph, profile))

private fun speedInputUnit(profile: UserProfile) =
    InputUnit(
        format = { formatSpeedInput(it, profile) },
        parse = { ConvertType.SPEED.fromDisplay(it, profile) },
        keyboardType = KeyboardType.Decimal,
    )

private val RPM_INPUT_UNIT =
    InputUnit(
        format = { it.toInt().toString() },
        parse = { it },
        keyboardType = KeyboardType.Number,
    )

/**
 * The text a number field stores when it loses focus, or null when the rider left [shown] as it
 * was. The shown text is rounded for display, so parsing it back would move the stored value: 25
 * km/h shows as 15.53 mph, which reads back as 24.99 km/h.
 */
internal fun textToCommit(shown: String, text: String): String? = text.takeIf { it != shown }

/** A value where 0 means unset and shows as an empty field. */
@Composable
private fun NumberInput(
    value: Double,
    unit: InputUnit,
    placeholder: String,
    onValueChange: (Double) -> Unit,
) {
    val shown = if (value == 0.0) "" else unit.format(value)
    var text by remember(value) { mutableStateOf(shown) }
    CommitOnFocusLossTextField(
        text = text,
        onTextChange = { text = it },
        onCommit = {
            textToCommit(shown, text)?.let { onValueChange(unit.parse(it.toDoubleOrNull() ?: 0.0)) }
        },
        placeholder = placeholder,
        keyboardType = unit.keyboardType,
    )
}

/** A value where an empty field means disabled. */
@Composable
private fun NullableNumberInput(
    value: Double?,
    unit: InputUnit,
    placeholder: String,
    onValueChange: (Double?) -> Unit,
) {
    val shown = value?.let(unit.format).orEmpty()
    var text by remember(value) { mutableStateOf(shown) }
    CommitOnFocusLossTextField(
        text = text,
        onTextChange = { text = it },
        onCommit = {
            textToCommit(shown, text)?.let { onValueChange(it.toDoubleOrNull()?.let(unit.parse)) }
        },
        placeholder = placeholder,
        keyboardType = unit.keyboardType,
    )
}

@Composable
private fun RangeInput(value: Double, onValueChange: (Double) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    CommitOnFocusLossTextField(
        text = text,
        onTextChange = { text = it },
        onCommit = { text.toDoubleOrNull()?.let { onValueChange(it) } },
        placeholder = "Range (%)",
        keyboardType = KeyboardType.Decimal,
    )
}

/** The under / over percentage band around the threshold. */
@Composable
private fun RangeRow(
    below: Double,
    above: Double,
    onBelowChange: (Double) -> Unit,
    onAboveChange: (Double) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            ControlLabel("UNDER (%)")
            RangeInput(value = below, onValueChange = onBelowChange)
        }
        Column(modifier = Modifier.weight(1f)) {
            ControlLabel("OVER (%)")
            RangeInput(value = above, onValueChange = onAboveChange)
        }
    }
}

private val THRESHOLD_MODE_OPTIONS =
    listOf(ThresholdMode.TARGET to "Target", ThresholdMode.MIN_MAX to "Min / Max")

@Composable
private fun ThresholdModeRow(mode: ThresholdMode, onSelect: (ThresholdMode) -> Unit) {
    ControlLabel("THRESHOLD", Modifier.testTag("bf:field:threshold"))
    ThresholdLegend()
    SegmentedRow(options = THRESHOLD_MODE_OPTIONS, selected = mode, onSelect = onSelect)
}

private val SPEED_THRESHOLD_SOURCE_OPTIONS =
    listOf(
        SpeedThresholdSource.FIXED to "Fixed",
        SpeedThresholdSource.AVG_TOTAL to "Avg total",
        SpeedThresholdSource.AVG_MOVING to "Avg moving",
    )

@Composable
internal fun SpeedThresholdControls(
    config: SpeedThresholdConfig,
    profile: UserProfile,
    onConfigChange: (SpeedThresholdConfig) -> Unit,
) {
    ControlLabel("THRESHOLD SOURCE")
    SegmentedRow(
        options = SPEED_THRESHOLD_SOURCE_OPTIONS,
        selected = config.source,
        onSelect = { onConfigChange(config.copy(source = it)) },
    )
    val speedUnit = ConvertType.SPEED.unit(profile)
    if (config.source == SpeedThresholdSource.FIXED) {
        ControlLabel("TARGET (${speedUnit.uppercase()})")
        NumberInput(
            value = config.thresholdKph,
            unit = speedInputUnit(profile),
            placeholder = "Target ($speedUnit)",
            onValueChange = { onConfigChange(config.copy(thresholdKph = it)) },
        )
    }
    RangeRow(
        below = config.rangePercentBelow,
        above = config.rangePercentAbove,
        onBelowChange = { onConfigChange(config.copy(rangePercentBelow = it)) },
        onAboveChange = { onConfigChange(config.copy(rangePercentAbove = it)) },
    )
}

@Composable
internal fun AvgSpeedThresholdControls(
    config: AvgSpeedThresholdConfig,
    profile: UserProfile,
    onConfigChange: (AvgSpeedThresholdConfig) -> Unit,
) {
    ThresholdModeRow(mode = config.mode, onSelect = { onConfigChange(config.copy(mode = it)) })
    val speedUnit = ConvertType.SPEED.unit(profile)
    val unit = speedInputUnit(profile)
    if (config.mode == ThresholdMode.TARGET) {
        ControlLabel("TARGET (${speedUnit.uppercase()})")
        NumberInput(
            value = config.thresholdKph,
            unit = unit,
            placeholder = "Target ($speedUnit)",
            onValueChange = { onConfigChange(config.copy(thresholdKph = it)) },
        )
    } else {
        ControlLabel("MIN SPEED (${speedUnit.uppercase()})")
        NullableNumberInput(
            value = config.minKph,
            unit = unit,
            placeholder = "Min ($speedUnit)",
            onValueChange = { onConfigChange(config.copy(minKph = it)) },
        )
        ControlLabel("MAX SPEED (${speedUnit.uppercase()})")
        NullableNumberInput(
            value = config.maxKph,
            unit = unit,
            placeholder = "Max ($speedUnit)",
            onValueChange = { onConfigChange(config.copy(maxKph = it)) },
        )
    }
    RangeRow(
        below = config.rangePercentBelow,
        above = config.rangePercentAbove,
        onBelowChange = { onConfigChange(config.copy(rangePercentBelow = it)) },
        onAboveChange = { onConfigChange(config.copy(rangePercentAbove = it)) },
    )
}

@Composable
internal fun CadenceThresholdControls(
    config: CadenceThresholdConfig,
    onConfigChange: (CadenceThresholdConfig) -> Unit,
) {
    ThresholdModeRow(mode = config.mode, onSelect = { onConfigChange(config.copy(mode = it)) })
    if (config.mode == ThresholdMode.TARGET) {
        ControlLabel("TARGET (RPM)")
        NumberInput(
            value = config.thresholdRpm,
            unit = RPM_INPUT_UNIT,
            placeholder = "Target (rpm)",
            onValueChange = { onConfigChange(config.copy(thresholdRpm = it)) },
        )
    } else {
        ControlLabel("MIN CADENCE (RPM)")
        NullableNumberInput(
            value = config.minRpm,
            unit = RPM_INPUT_UNIT,
            placeholder = "Min (rpm)",
            onValueChange = { onConfigChange(config.copy(minRpm = it)) },
        )
        ControlLabel("MAX CADENCE (RPM)")
        NullableNumberInput(
            value = config.maxRpm,
            unit = RPM_INPUT_UNIT,
            placeholder = "Max (rpm)",
            onValueChange = { onConfigChange(config.copy(maxRpm = it)) },
        )
    }
    RangeRow(
        below = config.rangePercentBelow,
        above = config.rangePercentAbove,
        onBelowChange = { onConfigChange(config.copy(rangePercentBelow = it)) },
        onAboveChange = { onConfigChange(config.copy(rangePercentAbove = it)) },
    )
}

internal fun formatGradePct(d: Double) = "%.0f".format(Locale.ROOT, d)
