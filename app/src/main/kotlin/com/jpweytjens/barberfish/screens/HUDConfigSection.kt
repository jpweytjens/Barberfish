package com.jpweytjens.barberfish.screens

import android.widget.RemoteViews
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.BarberfishYellow
import com.jpweytjens.barberfish.color.Grey100
import com.jpweytjens.barberfish.color.Grey200
import com.jpweytjens.barberfish.color.Grey500
import com.jpweytjens.barberfish.color.TextDark
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.datatype.ETAKind
import com.jpweytjens.barberfish.datatype.HUDField
import com.jpweytjens.barberfish.datatype.TimeKind
import com.jpweytjens.barberfish.datatype.applySparklineHeaderChrome
import com.jpweytjens.barberfish.datatype.hudSlotWidthPx
import com.jpweytjens.barberfish.datatype.shared.CellSizing
import com.jpweytjens.barberfish.datatype.shared.FieldState
import com.jpweytjens.barberfish.datatype.shared.PREVIEW_DELAY_MS
import com.jpweytjens.barberfish.datatype.shared.UnitConversion
import com.jpweytjens.barberfish.datatype.shared.distanceUnitM
import com.jpweytjens.barberfish.datatype.sparklineHeaderPx
import com.jpweytjens.barberfish.extension.CadenceSmoothingStream
import com.jpweytjens.barberfish.extension.ElevationSimplification
import com.jpweytjens.barberfish.extension.ElevationZoom
import com.jpweytjens.barberfish.extension.HUDOverride
import com.jpweytjens.barberfish.extension.HUDSlotConfig
import com.jpweytjens.barberfish.extension.HUDSlotField
import com.jpweytjens.barberfish.extension.HUDSlots
import com.jpweytjens.barberfish.extension.LOOKAHEAD_OPTIONS
import com.jpweytjens.barberfish.extension.PowerSmoothingStream
import com.jpweytjens.barberfish.extension.SparklineConfig
import com.jpweytjens.barberfish.extension.SparklineMode
import com.jpweytjens.barberfish.extension.SparklineWarp
import com.jpweytjens.barberfish.extension.SpeedSmoothingStream
import com.jpweytjens.barberfish.extension.TimeConfig
import com.jpweytjens.barberfish.extension.ZoneConfig
import com.jpweytjens.barberfish.extension.ZoneDisplayMode
import com.jpweytjens.barberfish.extension.profileMenuIds
import com.jpweytjens.barberfish.extension.sharedProfileCount
import com.jpweytjens.barberfish.profile.colDeRatesClimbsFixture
import com.jpweytjens.barberfish.profile.colDeRatesElevationFixture
import com.jpweytjens.barberfish.profile.colDeRatesPoisFixture
import com.jpweytjens.barberfish.profile.previewElevationFixture
import com.jpweytjens.barberfish.profile.renderElevationSparkline
import com.jpweytjens.barberfish.profile.resolveClimbReveal
import com.jpweytjens.barberfish.profile.rvvClimbsFixture
import com.jpweytjens.barberfish.profile.rvvPoisFixture
import com.jpweytjens.barberfish.route.visvalingamWhyatt
import io.hammerhead.karooext.models.UserProfile
import io.hammerhead.karooext.models.ViewConfig
import kotlinx.coroutines.delay

private sealed interface HudSelection {
    data class Slot(val index: Int) : HudSelection

    data object Strip : HudSelection
}

// Total height of the HUD preview container (3 or 4 cells side-by-side + sparkline strip).
private val HUD_PREVIEW_HEIGHT = 90.dp
private const val DISABLED_ALPHA = 0.38f
private const val ORPHAN_ID_CHARS = 8

// Sweep position the preview freezes at in screenshot mode (LocalScreenshotMode): on the steep
// ramp of the second climb of the On-mode RvV fixture (12 to 16 % between 6663 and 6750 m), so
// the dot sits in the orange band and agrees with the climb moment's 13 % grade
// (SCREENSHOT_MOMENT_INDEX).
private const val SCREENSHOT_SWEEP_POSITION_M = 6690f

// Preview moment the slot row freezes at in screenshot mode: the steep climb of the preview ride
// (PreviewRide index 4), where power, heart rate and grade all sit in coloured bands rather than
// the uniform zone 1 of the warm-up moment.
private const val SCREENSHOT_MOMENT_INDEX = 4

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HUDConfigSection(
    slots: HUDSlots,
    sparklineConfig: SparklineConfig,
    zoneConfig: ZoneConfig,
    timeCfg: TimeConfig,
    profile: UserProfile,
    onUpdate: (HUDSlots) -> Unit,
    onSparklineUpdate: (SparklineConfig) -> Unit,
    initialSelectedSlot: Int? = null,
    // False while a profile uses the Shared HUD: the controls show Shared's values, greyed and
    // inert, until the profile is switched to Custom.
    enabled: Boolean = true,
) {
    // initialSelectedSlot is the column selected when the section first composes, so a screenshot
    // can show a slot's card open. The config screen leaves it null: nothing is selected until
    // the user taps.
    var selection by remember {
        mutableStateOf<HudSelection?>(initialSelectedSlot?.let { HudSelection.Slot(it) })
    }
    val selectedSlot = (selection as? HudSelection.Slot)?.index?.takeIf { enabled }
    val stripSelected = enabled && selection is HudSelection.Strip

    Column(
        modifier = Modifier.alpha(if (enabled) 1f else DISABLED_ALPHA),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ControlLabel("NUMBER OF COLUMNS")
        ColumnCountToggle(
            columns = slots.columns,
            onSelect = { cols ->
                if (enabled && cols != slots.columns) {
                    selection = null
                    onUpdate(slots.copy(columns = cols))
                }
            },
        )
        SparklineModeToggle(
            mode = sparklineConfig.hudMode,
            onSelect = { mode ->
                if (enabled) {
                    if (mode == SparklineMode.OFF && stripSelected) selection = null
                    onSparklineUpdate(sparklineConfig.copy(mode = mode))
                }
            },
        )
        HelperText(hudHelperText(enabled, sparklineConfig.hudMode))
        HUDPreview(
            slots = slots,
            sparklineConfig = sparklineConfig,
            zoneConfig = zoneConfig,
            timeCfg = timeCfg,
            profile = profile,
            selectedSlot = selectedSlot,
            onSlotSelected = { idx ->
                if (enabled) selection = if (selectedSlot == idx) null else HudSelection.Slot(idx)
            },
            stripSelected = stripSelected,
            onStripSelected = {
                if (enabled) selection = if (stripSelected) null else HudSelection.Strip
            },
            modifier = Modifier.testTag("bf:hud:preview"),
        )

        HUDSlotEditor(slots, selectedSlot, profile, onUpdate)
        if (stripSelected && sparklineConfig.hudMode != SparklineMode.OFF) {
            HUDStripEditor(sparklineConfig, zoneConfig, profile, onSparklineUpdate)
        }
    }
}

private fun hudHelperText(enabled: Boolean, mode: SparklineMode): String =
    when {
        !enabled -> "Switch to Custom to change this profile's HUD."
        mode != SparklineMode.OFF -> "Tap a column or the elevation profile to configure it."
        else -> "Tap a column to configure it."
    }

/** The elevation strip's options, shown while the strip is selected. */
@Composable
private fun HUDStripEditor(
    sparklineConfig: SparklineConfig,
    zoneConfig: ZoneConfig,
    profile: UserProfile,
    onSparklineUpdate: (SparklineConfig) -> Unit,
) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, Grey200, RoundedCornerShape(6.dp))
                .background(Grey200)
                .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SparklineOptionsControls(
            config = sparklineConfig,
            zoneConfig = zoneConfig,
            profile = profile,
            onUpdate = onSparklineUpdate,
        )
    }
}

/** The card for the selected column, if one is selected and visible. */
@Composable
private fun HUDSlotEditor(
    slots: HUDSlots,
    selectedSlot: Int?,
    profile: UserProfile,
    onUpdate: (HUDSlots) -> Unit,
) {
    val slot =
        when (selectedSlot) {
            0 -> slots.leftSlot
            1 -> slots.middleSlot
            2 -> slots.rightSlot
            3 -> if (slots.columns == 4) slots.fourthSlot else null
            else -> null
        } ?: return
    HUDSlotFieldCard(
        slot = slot,
        profile = profile,
        onUpdate = { updated ->
            onUpdate(
                when (selectedSlot) {
                    0 -> slots.copy(leftSlot = updated)
                    1 -> slots.copy(middleSlot = updated)
                    2 -> slots.copy(rightSlot = updated)
                    else -> slots.copy(fourthSlot = updated)
                }
            )
        },
    )
}

/**
 * Counts the config screen's HUD writes still in flight. While any is pending, DataStore snapshots
 * are held back: a snapshot from an earlier write lacks the later edits, and showing it would let
 * the next edit build on stale values and write them back.
 */
internal class PendingHUDWrites {
    private var count = 0
    val idle: Boolean
        get() = count == 0

    fun begin() {
        count++
    }

    fun end() {
        count--
    }
}

/**
 * Right-aligned dropdown tag for a profile: marks the exceptions, so a profile on Shared is bare.
 */
internal fun profileTag(
    id: String,
    overrides: Map<String, HUDOverride>,
    activeId: String?,
): String =
    listOfNotNull(
            "custom".takeIf { overrides[id]?.custom == true },
            "current".takeIf { id == activeId },
        )
        .joinToString(" · ")

/** Half the tag's 14 sp line, by which it hangs below the field's bottom border. */
private val PROFILE_TAG_HALF_HEIGHT = 7.dp

/** The Shared entry's tag. Only Shared carries a count, so it stays distinct from any profile. */
internal fun sharedTag(count: Int): String = if (count == 1) "1 profile" else "$count profiles"

/**
 * Picks which HUD the card below edits: Shared ([selectedId] null) or one profile's. For a profile
 * it also shows the Shared | Custom toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HUDProfilePicker(
    selectedId: String?,
    discovered: Map<String, String>,
    overrides: Map<String, HUDOverride>,
    activeId: String?,
    onSelect: (String?) -> Unit,
    onCustomChange: (Boolean) -> Unit,
) {
    // Orphaned overrides (profiles never seen, or deleted) show a short id prefix.
    fun nameOf(id: String) = discovered[id] ?: id.take(ORPHAN_ID_CHARS)
    val sharedLabel = sharedTag(sharedProfileCount(discovered, overrides))
    var expanded by remember { mutableStateOf(false) }
    val tag = selectedId?.let { profileTag(it, overrides, activeId) } ?: sharedLabel
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        // The tag sits in the bottom border, across from the label in the top one, not beside the
        // name, so a long name keeps its width. The bottom padding leaves room for its lower half.
        Box(Modifier.fillMaxWidth().padding(bottom = PROFILE_TAG_HALF_HEIGHT)) {
            OutlinedTextField(
                value = selectedId?.let(::nameOf) ?: "Shared",
                onValueChange = {},
                readOnly = true,
                label = { Text("Profile") },
                singleLine = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier =
                    Modifier.testTag("bf:hud:profile-picker")
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
            )
            if (tag.isNotEmpty()) {
                Text(
                    tag,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    color = Grey500,
                    modifier =
                        Modifier.align(Alignment.BottomEnd)
                            .offset(x = (-12).dp, y = PROFILE_TAG_HALF_HEIGHT)
                            .background(Color.White)
                            .padding(horizontal = 4.dp),
                )
            }
        }
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ProfileMenuItem("Shared", sharedLabel) {
                onSelect(null)
                expanded = false
            }
            HorizontalDivider()
            profileMenuIds(discovered, overrides).forEach { id ->
                ProfileMenuItem(nameOf(id), profileTag(id, overrides, activeId)) {
                    onSelect(id)
                    expanded = false
                }
            }
        }
    }
    if (selectedId == null) {
        HelperText("Missing a profile? Swipe through your profiles on the Karoo home screen.")
    } else {
        ControlLabel("HUD FOR ${nameOf(selectedId).uppercase()}")
        SegmentedRow(
            options = listOf(false to "Shared", true to "Custom"),
            selected = overrides[selectedId]?.custom == true,
            onSelect = onCustomChange,
            modifier = Modifier.testTag("bf:hud:profile-custom"),
            trackColor = Grey200,
        )
    }
}

@Composable
private fun ProfileMenuItem(name: String, tag: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, modifier = Modifier.weight(1f))
                Text(tag, fontSize = 12.sp, color = Grey500)
            }
        },
        onClick = onClick,
    )
}

// Matches the data-field header font (ibm-plex-sans-condensed) used in the rendered cells.
private val HudHeaderFontFamily = FontFamily(Font(DeviceFontFamilyName("ibm-plex-sans-condensed")))

@Composable
internal fun SparklinePreview(
    sparklineConfig: SparklineConfig,
    zoneConfig: ZoneConfig,
    profile: UserProfile,
    previewSweepSeconds: Int = 10,
    onVisibleChange: (Boolean) -> Unit = {},
    spaceReserved: Boolean = true,
) {
    val density = LocalDensity.current.density
    val isNightMode = isSystemInDarkTheme()
    var boxWidthPx by remember { mutableIntStateOf(0) }
    var boxHeightPx by remember { mutableIntStateOf(0) }

    // Climbs mode previews against a real climb (Col de Rates); other modes keep the mixed RvV
    // terrain.
    val climbsMode = sparklineConfig.hudMode == SparklineMode.CLIMBS
    val elevationPoints =
        if (climbsMode) colDeRatesElevationFixture() else previewElevationFixture()
    val climbRanges = if (climbsMode) colDeRatesClimbsFixture() else rvvClimbsFixture()
    val poiDistances = if (climbsMode) colDeRatesPoisFixture() else rvvPoisFixture()

    // Animate position: sweep from route start to end, then loop. In screenshot mode, freeze at a
    // fixed point between the two climbs so the shot is reproducible (see
    // SCREENSHOT_SWEEP_POSITION_M).
    val screenshotMode = LocalScreenshotMode.current
    val startM = if (screenshotMode) SCREENSHOT_SWEEP_POSITION_M else elevationPoints.first().first
    var positionM by remember { mutableFloatStateOf(startM) }
    var lastPositionM by remember { mutableFloatStateOf(startM) }
    var displayedRange by remember { mutableFloatStateOf(0f) }
    val routeEndM = remember(elevationPoints) { elevationPoints.last().first }
    // Total seconds to complete one full sweep at 30 fps.
    val speedMPerTick =
        remember(elevationPoints, previewSweepSeconds) {
            (routeEndM - elevationPoints.first().first) / (previewSweepSeconds * 30f)
        }
    LaunchedEffect(elevationPoints, screenshotMode) {
        if (screenshotMode) {
            positionM = SCREENSHOT_SWEEP_POSITION_M
            lastPositionM = SCREENSHOT_SWEEP_POSITION_M
            displayedRange = 0f
            return@LaunchedEffect
        }
        positionM = elevationPoints.first().first
        lastPositionM = elevationPoints.first().first
        displayedRange = 0f
        while (true) {
            delay(33L) // ~30fps
            positionM += speedMPerTick
            if (positionM > routeEndM) {
                positionM = elevationPoints.first().first
                lastPositionM = elevationPoints.first().first
                displayedRange = 0f
            }
        }
    }

    // VW runs once per (fixture, preset) change — not once per animation frame.
    val simplifiedElevationPoints =
        remember(elevationPoints, sparklineConfig.simplification) {
            visvalingamWhyatt(elevationPoints, sparklineConfig.simplification.minAreaM2)
        }

    val reveal =
        resolveClimbReveal(
            sparklineConfig.hudMode,
            climbRanges,
            simplifiedElevationPoints,
            positionM,
        )
    // Tell the HUD preview whether the strip is currently showing, so it can reclaim the row
    // (matching on-device, where the area collapses to the Off-mode layout when no climb is near).
    LaunchedEffect(reveal.visible) { onVisibleChange(reveal.visible) }

    val sparklineBitmap =
        remember(
            sparklineConfig,
            zoneConfig,
            boxWidthPx,
            boxHeightPx,
            isNightMode,
            simplifiedElevationPoints,
            positionM,
            climbRanges,
            poiDistances,
            spaceReserved,
        ) {
            if (
                boxWidthPx <= 0 ||
                    boxHeightPx <= 0 ||
                    !reveal.visible ||
                    reveal.counterText != null ||
                    !spaceReserved
            )
                null
            else {
                val distanceDeltaM = (positionM - lastPositionM).coerceAtLeast(0f)
                lastPositionM = positionM
                val (climbEdge, descentEdge) = sparklineConfig.gradeEdges(zoneConfig.gradePalette)
                val (bitmap, newRange) =
                    renderElevationSparkline(
                        elevationPoints = simplifiedElevationPoints,
                        positionM = positionM,
                        widthPx = boxWidthPx,
                        heightPx = boxHeightPx,
                        density = density,
                        palette = zoneConfig.gradePalette,
                        // Sparkline always renders as a fill; use brand colors.
                        forText = false,
                        lookaheadM = (sparklineConfig.lookahead * distanceUnitM(profile)).toFloat(),
                        climbEdge = climbEdge,
                        descentEdge = descentEdge,
                        displayedRange = displayedRange,
                        distanceDeltaM = distanceDeltaM,
                        isNightMode = isNightMode,
                        minElevRangeM = sparklineConfig.yZoom.minRangeM,
                        logWarpK = sparklineConfig.warp.k,
                        positionFraction = sparklineConfig.warp.positionFraction,
                        climbRanges = climbRanges,
                        showClimbs = sparklineConfig.showClimbs,
                        poiDistances = poiDistances,
                        showPois = sparklineConfig.showPois,
                        windowOverride = reveal.windowOverride,
                    )
                displayedRange = newRange
                bitmap
            }
        }

    Box(
        modifier =
            Modifier.fillMaxSize().onSizeChanged {
                boxWidthPx = it.width
                boxHeightPx = it.height
            }
    ) {
        if (sparklineBitmap != null) {
            Image(
                bitmap = sparklineBitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
        } else if (reveal.counterText != null && spaceReserved) {
            Text(
                text = reveal.counterText,
                color = if (isNightMode) Color.White else Color.Black,
                fontSize = 14.sp,
                fontFamily = HudHeaderFontFamily,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun HUDPreview(
    slots: HUDSlots,
    sparklineConfig: SparklineConfig,
    zoneConfig: ZoneConfig,
    timeCfg: TimeConfig,
    profile: UserProfile,
    selectedSlot: Int?,
    onSlotSelected: (Int) -> Unit,
    stripSelected: Boolean,
    onStripSelected: () -> Unit,
    modifier: Modifier = Modifier,
    previewSweepSeconds: Int = 10,
) {
    val states =
        remember(slots, timeCfg, profile) {
            HUDField.previewStates(slots, timeCfg, profile)
        }
    val screenshotMode = LocalScreenshotMode.current
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(states, screenshotMode) {
        index = 0
        if (screenshotMode) {
            // Freeze on the climb moment for reproducible shots (see SCREENSHOT_MOMENT_INDEX).
            index = SCREENSHOT_MOMENT_INDEX.coerceIn(states.indices)
            return@LaunchedEffect
        }
        while (true) {
            delay(PREVIEW_DELAY_MS)
            index = (index + 1) % states.size
        }
    }
    val current = states[index.coerceIn(states.indices)]
    // Driven by the sparkline sweep: in Climbs mode the strip is hidden between climbs, and the
    // columns then reclaim the row exactly as on-device.
    var sparklineVisible by remember { mutableStateOf(false) }
    val showSparkline = sparklineConfig.hudMode != SparklineMode.OFF && sparklineVisible

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(HUD_PREVIEW_HEIGHT)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSystemInDarkTheme()) Color.Black else Color.White)
    ) {
        Row(Modifier.fillMaxSize()) {
            buildList {
                add(Triple(0, current.left.field, current.left.colorMode))
                add(Triple(1, current.middle.field, current.middle.colorMode))
                add(Triple(2, current.right.field, current.right.colorMode))
                if (slots.columns == 4)
                    add(Triple(3, current.fourth.field, current.fourth.colorMode))
            }
                .forEach { (idx, field, colorMode) ->
                    HUDPreviewCell(
                        field = field,
                        colorMode = colorMode,
                        selected = selectedSlot == idx,
                        onClick = { onSlotSelected(idx) },
                        modifier = Modifier.weight(1f),
                        columns = slots.columns,
                        reserveSparklineSpace = showSparkline,
                    )
                }
        }
        if (sparklineConfig.hudMode != SparklineMode.OFF) {
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(30.dp)
                        .align(Alignment.BottomCenter)
                        .pointerInput(onStripSelected) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onStripSelected()
                            }
                        }
                        .then(
                            if (stripSelected)
                                Modifier.border(2.dp, BarberfishYellow, RoundedCornerShape(6.dp))
                            else Modifier
                        )
            ) {
                SparklinePreview(
                    sparklineConfig = sparklineConfig,
                    zoneConfig = zoneConfig,
                    profile = profile,
                    previewSweepSeconds = previewSweepSeconds,
                    onVisibleChange = { sparklineVisible = it },
                    spaceReserved = showSparkline,
                )
            }
        }
    }
}

@Composable
private fun HUDPreviewCell(
    field: FieldState,
    colorMode: ZoneColorMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 3,
    reserveSparklineSpace: Boolean = true,
) {
    val baseConfig = if (columns == 4) CellSizing.HUD_FOUR else CellSizing.HUD_THREE
    BoxWithConstraints(
        modifier =
            modifier
                .pointerInput(onClick) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        onClick()
                    }
                }
                .then(
                    if (selected) Modifier.border(2.dp, BarberfishYellow, RoundedCornerShape(6.dp))
                    else Modifier
                )
    ) {
        val density = LocalDensity.current.density
        val widthPx = (maxWidth.value * density).toInt()
        val heightPx = (maxHeight.value * density).toInt()
        // Vertical space reserved inside each HUD preview cell for the sparkline strip below,
        // read from the dimen the live overlay strip is sized with. The strip itself here is
        // rendered at 30.dp — the 4dp difference is an unresolved cosmetic mismatch
        // (see audit #24); the reservation matches the live experience so cells size correctly.
        val sparklineReservationPx =
            LocalResources.current.getDimensionPixelSize(R.dimen.hud_sparkline_height)
        val sparklineMarginPx = if (reserveSparklineSpace) sparklineReservationPx.toFloat() else 0f
        val slotHeightPx = heightPx - sparklineMarginPx.toInt()
        val design = LocalFieldStyle.current.design
        // Render at the live HUD's slot width (the strip spans the screen) and let FillWidth
        // scale it into this cell, so every size and shrink decision matches the device.
        val liveWidthPx =
            hudSlotWidthPx(
                    LocalResources.current.displayMetrics.widthPixels,
                    columns,
                    density,
                )
                .toInt()
                .coerceAtLeast(1)
        val renderHeightPx =
            (slotHeightPx.toLong() * liveWidthPx / widthPx.coerceAtLeast(1)).toInt()
        val sizing =
            remember(baseConfig, liveWidthPx, renderHeightPx, sparklineMarginPx, design) {
                baseConfig.copy(
                    cellWidthPxOverride = liveWidthPx.toFloat(),
                    showIcons = design.showIcons,
                )
            }
        val bitmap =
            rememberFieldPreviewBitmap(field, colorMode, sizing, liveWidthPx, renderHeightPx)
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            contentScale = ContentScale.FillWidth,
        )
    }
}

private val HUD_COLUMN_OPTIONS = listOf(3 to "3", 4 to "4")

@Composable
private fun ColumnCountToggle(columns: Int, onSelect: (Int) -> Unit) {
    SegmentedRow(
        options = HUD_COLUMN_OPTIONS,
        selected = columns,
        onSelect = onSelect,
        modifier = Modifier.testTag("bf:hud:columns"),
        trackColor = Grey200,
    )
}

@Composable
private fun SparklineModeToggle(mode: SparklineMode, onSelect: (SparklineMode) -> Unit) {
    ControlLabel("ELEVATION PROFILE")
    SegmentedRow(
        options =
            listOf(
                SparklineMode.OFF to "Off",
                SparklineMode.CLIMBS to "Climbs",
                SparklineMode.ON to "On",
            ),
        selected = mode,
        onSelect = onSelect,
        modifier = Modifier.testTag("bf:hud:profile"),
        trackColor = Grey200,
    )
}

/** Whether a slot holding this field can be coloured, and so offers the None/Text/Fill choice. */
private val HUDSlotField.hasColorMode: Boolean
    get() =
        when (this) {
            HUDSlotField.Power,
            HUDSlotField.AvgPower,
            HUDSlotField.NP,
            HUDSlotField.LapPower,
            HUDSlotField.LastLapPower,
            HUDSlotField.PowerZone,
            HUDSlotField.MaxPower,
            HUDSlotField.HR,
            HUDSlotField.AvgHR,
            HUDSlotField.LapAvgHR,
            HUDSlotField.LastLapAvgHR,
            HUDSlotField.HRMaxPercent,
            HUDSlotField.MaxHR,
            HUDSlotField.HRZone,
            HUDSlotField.Grade,
            HUDSlotField.Wind,
            HUDSlotField.Cadence,
            HUDSlotField.Speed,
            is HUDSlotField.AvgSpeed -> true
            HUDSlotField.Distance,
            HUDSlotField.DistanceRemaining,
            HUDSlotField.ElevationRemaining,
            HUDSlotField.DescentRemaining,
            is HUDSlotField.Time,
            is HUDSlotField.ETA -> false
        }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HUDSlotFieldCard(
    slot: HUDSlotConfig,
    profile: UserProfile,
    onUpdate: (HUDSlotConfig) -> Unit,
) {
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, Grey200, RoundedCornerShape(6.dp))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Grey100).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HUDFieldTypeDropdown(slot = slot, onUpdate = onUpdate)
        }
        Column(
            modifier = Modifier.fillMaxWidth().background(Grey200).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (slot.field) {
                HUDSlotField.Power -> HUDPowerCard(slot, onUpdate)
                HUDSlotField.AvgPower -> {}
                HUDSlotField.NP -> {}
                HUDSlotField.LapPower -> {}
                HUDSlotField.LastLapPower -> {}
                HUDSlotField.PowerZone -> {}
                HUDSlotField.MaxPower -> {}
                HUDSlotField.HR -> {}
                HUDSlotField.AvgHR -> {}
                HUDSlotField.LapAvgHR -> {}
                HUDSlotField.LastLapAvgHR -> {}
                HUDSlotField.HRMaxPercent -> {}
                HUDSlotField.MaxHR -> {}
                HUDSlotField.HRZone -> {}
                HUDSlotField.Speed -> HUDSpeedCard(slot, profile, onUpdate)
                is HUDSlotField.AvgSpeed ->
                    AvgSpeedThresholdControls(
                        config = slot.configs.avgSpeed.threshold,
                        profile = profile,
                        onConfigChange = {
                            onUpdate(
                                slot.withConfigs { copy(avgSpeed = avgSpeed.copy(threshold = it)) }
                            )
                        },
                    )
                HUDSlotField.Cadence -> HUDCadenceCard(slot, onUpdate)
                HUDSlotField.Grade -> HUDGradeCard(slot, onUpdate)
                HUDSlotField.Wind -> HUDWindCard(slot, onUpdate)
                HUDSlotField.Distance -> {}
                HUDSlotField.DistanceRemaining -> {}
                HUDSlotField.ElevationRemaining -> {}
                HUDSlotField.DescentRemaining -> {}
                is HUDSlotField.Time -> {}
                is HUDSlotField.ETA -> {}
            }
            if (slot.field.hasColorMode) {
                ZoneColorSlider(
                    selected = slot.colorMode,
                    onSelected = { onUpdate(slot.copy(colorMode = it)) },
                )
            }
            if (slot.field == HUDSlotField.PowerZone) {
                ZoneDisplaySlider(
                    selected = slot.configs.powerZone.zoneDisplayMode,
                    onSelected = {
                        onUpdate(
                            slot.withConfigs {
                                copy(powerZone = powerZone.copy(zoneDisplayMode = it))
                            }
                        )
                    },
                )
            }
            if (slot.field == HUDSlotField.HRZone) {
                ZoneDisplaySlider(
                    selected = slot.configs.hrZone.zoneDisplayMode,
                    onSelected = {
                        onUpdate(
                            slot.withConfigs { copy(hrZone = hrZone.copy(zoneDisplayMode = it)) }
                        )
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HUDFieldTypeDropdown(slot: HUDSlotConfig, onUpdate: (HUDSlotConfig) -> Unit) {
    val fieldLabel =
        when (val f = slot.field) {
            HUDSlotField.Power -> "Power"
            HUDSlotField.AvgPower -> "Avg Power"
            HUDSlotField.NP -> "Normalized Power"
            HUDSlotField.LapPower -> "Lap Power"
            HUDSlotField.LastLapPower -> "Last Lap Power"
            HUDSlotField.PowerZone -> "Power Zone"
            HUDSlotField.MaxPower -> "Max Power"
            HUDSlotField.HR -> "Heart rate"
            HUDSlotField.AvgHR -> "Avg heart rate"
            HUDSlotField.LapAvgHR -> "Lap avg heart rate"
            HUDSlotField.LastLapAvgHR -> "Last lap avg heart rate"
            HUDSlotField.HRMaxPercent -> "%Max HR"
            HUDSlotField.MaxHR -> "Max HR"
            HUDSlotField.HRZone -> "HR Zone"
            HUDSlotField.Speed -> "Speed"
            is HUDSlotField.AvgSpeed ->
                if (f.includePaused) "Avg Speed (Total)" else "Avg Speed (Moving)"
            HUDSlotField.Cadence -> "Cadence"
            HUDSlotField.Grade -> "Grade"
            HUDSlotField.Wind -> "Wind"
            HUDSlotField.Distance -> "Distance"
            HUDSlotField.DistanceRemaining -> "Distance remaining"
            HUDSlotField.ElevationRemaining -> "Ascent remaining"
            HUDSlotField.DescentRemaining -> "Descent remaining"
            is HUDSlotField.Time -> f.kind.label.replace("\n", " ")
            is HUDSlotField.ETA -> f.kind.label.replace("\n", " ")
        }
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = fieldLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text("Data field") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier =
                Modifier.testTag("bf:hud:data-field")
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val groups =
                listOf(
                    "Power" to
                        listOf(
                            "Power" to HUDSlotField.Power,
                            "Avg Power" to HUDSlotField.AvgPower,
                            "Normalized Power" to HUDSlotField.NP,
                            "Lap Power" to HUDSlotField.LapPower,
                            "Last Lap Power" to HUDSlotField.LastLapPower,
                            "Power Zone" to HUDSlotField.PowerZone,
                            "Max Power" to HUDSlotField.MaxPower,
                        ),
                    "Heart rate" to
                        listOf(
                            "Heart rate" to HUDSlotField.HR,
                            "Avg heart rate" to HUDSlotField.AvgHR,
                            "Lap avg heart rate" to HUDSlotField.LapAvgHR,
                            "Last lap avg heart rate" to HUDSlotField.LastLapAvgHR,
                            "%Max HR" to HUDSlotField.HRMaxPercent,
                            "Max HR" to HUDSlotField.MaxHR,
                            "HR Zone" to HUDSlotField.HRZone,
                        ),
                    "Speed" to
                        listOf(
                            "Speed" to HUDSlotField.Speed,
                            "Avg Speed (Total)" to HUDSlotField.AvgSpeed(includePaused = true),
                            "Avg Speed (Moving)" to HUDSlotField.AvgSpeed(includePaused = false),
                        ),
                    "Cadence" to listOf("Cadence" to HUDSlotField.Cadence),
                    "Wind" to listOf("Wind" to HUDSlotField.Wind),
                    "Climbing" to listOf("Grade" to HUDSlotField.Grade),
                    "Navigation" to
                        listOf(
                            "Distance" to HUDSlotField.Distance,
                            "Distance remaining" to HUDSlotField.DistanceRemaining,
                            "Ascent remaining" to HUDSlotField.ElevationRemaining,
                            "Descent remaining" to HUDSlotField.DescentRemaining,
                        ),
                    "Time" to
                        listOf(
                            "Elapsed time" to HUDSlotField.Time(TimeKind.TOTAL),
                            "Moving time" to HUDSlotField.Time(TimeKind.RIDING),
                            "Paused time" to HUDSlotField.Time(TimeKind.PAUSED),
                            "Lap time" to HUDSlotField.Time(TimeKind.LAP),
                            "Last lap time" to HUDSlotField.Time(TimeKind.LAST_LAP),
                        ),
                    "ETA" to
                        listOf(
                            "Remaining ride time" to HUDSlotField.ETA(ETAKind.REMAINING_RIDE_TIME),
                            "To destination" to HUDSlotField.ETA(ETAKind.TIME_TO_DESTINATION),
                            "ETA" to HUDSlotField.ETA(ETAKind.TIME_OF_ARRIVAL),
                        ),
                    "Daylight" to
                        listOf(
                            "Sunrise" to HUDSlotField.Time(TimeKind.TIME_TO_SUNRISE),
                            "Sunset" to HUDSlotField.Time(TimeKind.TIME_TO_SUNSET),
                            "Dawn" to HUDSlotField.Time(TimeKind.TIME_TO_CIVIL_DAWN),
                            "Dusk" to HUDSlotField.Time(TimeKind.TIME_TO_CIVIL_DUSK),
                        ),
                )
            groups.forEachIndexed { groupIndex, (groupLabel, fields) ->
                if (groupIndex > 0) HorizontalDivider()
                Caption(
                    groupLabel,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
                fields.forEach { (label, field) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onUpdate(slot.copy(field = field))
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HUDSpeedCard(
    slot: HUDSlotConfig,
    profile: UserProfile,
    onUpdate: (HUDSlotConfig) -> Unit,
) {
    ControlLabel("SMOOTHING")
    SmoothingSlider(
        options = SpeedSmoothingStream.entries,
        selected = slot.configs.speed.smoothing,
        label = { it.label },
        onSelected = { onUpdate(slot.withConfigs { copy(speed = speed.copy(smoothing = it)) }) },
        thumbIcon = R.drawable.ic_col_speed,
    )
    SpeedThresholdControls(
        config = slot.configs.speed.threshold,
        profile = profile,
        onConfigChange = {
            onUpdate(slot.withConfigs { copy(speed = speed.copy(threshold = it)) })
        },
    )
}

@Composable
private fun HUDPowerCard(slot: HUDSlotConfig, onUpdate: (HUDSlotConfig) -> Unit) {
    ControlLabel("SMOOTHING")
    SmoothingSlider(
        options = PowerSmoothingStream.entries,
        selected = slot.configs.power.smoothing,
        label = { it.label },
        onSelected = { onUpdate(slot.withConfigs { copy(power = power.copy(smoothing = it)) }) },
        thumbIcon = R.drawable.ic_col_power,
    )
}

@Composable
private fun HUDCadenceCard(slot: HUDSlotConfig, onUpdate: (HUDSlotConfig) -> Unit) {
    ControlLabel("SMOOTHING")
    SmoothingSlider(
        options = CadenceSmoothingStream.entries,
        selected = slot.configs.cadence.smoothing,
        label = { it.label },
        onSelected = {
            onUpdate(slot.withConfigs { copy(cadence = cadence.copy(smoothing = it)) })
        },
        thumbIcon = R.drawable.ic_cadence,
    )
    CadenceThresholdControls(
        config = slot.configs.cadence.threshold,
        onConfigChange = {
            onUpdate(slot.withConfigs { copy(cadence = cadence.copy(threshold = it)) })
        },
    )
}

@Composable
private fun HUDGradeCard(slot: HUDSlotConfig, onUpdate: (HUDSlotConfig) -> Unit) {
    ChoiceRow(
        label = "DECIMALS",
        options =
            listOf(
                ZoneDisplayMode.INTEGER to "Integer",
                ZoneDisplayMode.FLOAT to "Decimal",
            ),
        selected = slot.configs.grade.precision,
        onSelect = { onUpdate(slot.withConfigs { copy(grade = grade.copy(precision = it)) }) },
    )
    BoolToggleRow(
        label = "PERCENT SIGN",
        value = slot.configs.grade.showPercentSign,
        onChange = {
            onUpdate(slot.withConfigs { copy(grade = grade.copy(showPercentSign = it)) })
        },
    )
}

@Composable
internal fun SparklineOptionsControls(
    config: SparklineConfig,
    zoneConfig: ZoneConfig,
    profile: UserProfile,
    onUpdate: (SparklineConfig) -> Unit,
) {
    // Lookahead is inert in Climbs mode: the window is pinned to the climb, not your position.
    if (config.hudMode != SparklineMode.CLIMBS) {
        ChoiceRow(
            label = "LOOKAHEAD",
            options =
                LOOKAHEAD_OPTIONS.map { it to "$it ${UnitConversion.DISTANCE.unit(profile)}" },
            selected = config.lookahead,
            onSelect = { onUpdate(config.copy(lookahead = it)) },
            help = "Distance shown ahead of your position.",
        )
    }
    // Read through gradeEdges, the same resolution the renderers use, so the bar and handles
    // show exactly which bands the profile colours.
    val (climbEdge, descentEdge) = config.gradeEdges(zoneConfig.gradePalette)
    LabeledHelper("EMPHASIS") {
        HelperText(
            "Filter out gentle grades so meaningful climbs and descents stand out. " +
                "Grades between the handles draw only the outline, no fill."
        )
    }
    // The profile paints no grade fill inside the edges (its faint silhouette shows through),
    // so the filtered region renders as an outlined groove rather than a colour.
    GradeBandSlider(
        palette = zoneConfig.gradePalette,
        climbEdge = climbEdge,
        descentEdge = descentEdge,
        onClimbEdgeChange = { onUpdate(config.copy(climbEdge = it)) },
        onDescentEdgeChange = { onUpdate(config.copy(descentEdge = it)) },
        neutral = null,
    )
    ChoiceRow(
        label = "SIMPLIFICATION",
        options = ElevationSimplification.entries.map { it to it.label },
        selected = config.simplification,
        onSelect = { onUpdate(config.copy(simplification = it)) },
        help = "Merges small elevation wiggles into larger same-colour blocks.",
    )
    // X-warp is inert in Climbs mode: the climb frame uses a linear axis, not a fisheye.
    if (config.hudMode != SparklineMode.CLIMBS) {
        ChoiceRow(
            label = "X-WARP",
            options = SparklineWarp.entries.map { it to it.label },
            selected = config.warp,
            onSelect = { onUpdate(config.copy(warp = it)) },
            help = "Fisheye magnification around the position dot.",
        )
    }
    ChoiceRow(
        label = "Y-ZOOM",
        options = ElevationZoom.entries.map { it to it.label },
        selected = config.yZoom,
        onSelect = { onUpdate(config.copy(yZoom = it)) },
        help = "Zoom in on elevation changes. Close amplifies minor bumps, wide smooths them out.",
    )
    BoolToggleRow(
        label = "CLIMBS",
        value = config.showClimbs,
        onChange = { onUpdate(config.copy(showClimbs = it)) },
        help = "Tint the outline blue on climbs as detected by Karoo Climber.",
    )
    BoolToggleRow(
        label = "POIs",
        value = config.showPois,
        onChange = { onUpdate(config.copy(showPois = it)) },
        help = "Mark points of interest (POIs) along the elevation profile.",
    )
}

@Composable
internal fun SparklineCard(
    config: SparklineConfig,
    zoneConfig: ZoneConfig,
    profile: UserProfile,
    selected: Boolean,
    onSelect: () -> Unit,
    onUpdate: (SparklineConfig) -> Unit,
) {
    ExpandableCard(
        title = "PROFILE",
        selected = selected,
        onSelect = onSelect,
        testTag = "bf:field:elevation-sparkline",
        headerExtra = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HelperText("Elevation profile shown ahead when a route is loaded.")
                val context = LocalContext.current
                val density = LocalDensity.current.density
                val isNight = isSystemInDarkTheme()
                BoxWithConstraints(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isNight) Color.Black else Color.White)
                ) {
                    val widthPx = (maxWidth.value * density).toInt().coerceAtLeast(1)
                    val sizing = CellSizing.STANDARD.copy(cellWidthPxOverride = widthPx.toFloat())
                    val headerPx = sparklineHeaderPx(sizing, density)
                    // Header drawn by the same chrome the live cell uses, so the preview's icon
                    // and label match the data field exactly; the body below stays the animated
                    // Compose sparkline.
                    val headerBitmap =
                        remember(widthPx, headerPx, isNight) {
                            val rv = RemoteViews(context.packageName, R.layout.barberfish_sparkline)
                            applySparklineHeaderChrome(
                                rv,
                                context.getString(R.string.elevation_sparkline_name),
                                R.drawable.ic_grade,
                                sizing,
                                ViewConfig.Alignment.RIGHT,
                                context,
                            )
                            remoteViewsToBitmap(rv, widthPx, headerPx, context)
                        }
                    Column {
                        if (config.showHeader) {
                            Image(
                                bitmap = headerBitmap.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxWidth().height((headerPx / density).dp),
                                contentScale = ContentScale.FillBounds,
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(40.dp)) {
                            SparklinePreview(
                                sparklineConfig = config,
                                zoneConfig = zoneConfig,
                                profile = profile,
                            )
                        }
                    }
                }
            }
        },
    ) {
        SparklineOptionsControls(
            config = config,
            zoneConfig = zoneConfig,
            profile = profile,
            onUpdate = onUpdate,
        )
        // Only the standalone Profile field draws a header; the HUD strip ignores showHeader.
        BoolToggleRow(
            label = "HEADER",
            value = config.showHeader,
            onChange = { onUpdate(config.copy(showHeader = it)) },
            help = "Show the field name and icon above the profile.",
        )
    }
}

@Composable
internal fun <T> SegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.White,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .padding(3.dp)
                .pointerInput(options, onSelect) {
                    val slotWidthPx = size.width.toFloat() / options.size
                    fun idxAt(x: Float) = (x / slotWidthPx).toInt().coerceIn(0, options.lastIndex)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        onSelect(options[idxAt(down.position.x)].first)
                        var event = awaitPointerEvent()
                        while (event.changes.any { it.pressed }) {
                            val change = event.changes.firstOrNull() ?: break
                            change.consume()
                            onSelect(options[idxAt(change.position.x)].first)
                            event = awaitPointerEvent()
                        }
                    }
                }
    ) {
        options.forEach { (value, label) ->
            val isSelected = selected == value
            Box(
                modifier =
                    Modifier.weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) BarberfishYellow else Color.Transparent)
                        .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = TextDark,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}
