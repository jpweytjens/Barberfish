package com.jpweytjens.barberfish.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.color.Grey100
import com.jpweytjens.barberfish.color.Grey200
import com.jpweytjens.barberfish.color.Grey400
import com.jpweytjens.barberfish.color.Grey500
import com.jpweytjens.barberfish.color.TextDark
import com.jpweytjens.barberfish.color.ZoneColorMode
import com.jpweytjens.barberfish.datatype.shared.UnitConversion
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.ZoneDisplayMode
import io.hammerhead.karooext.models.UserProfile
import java.util.Locale

// Duration (ms) of expand/shrink/chevron animations for collapsible sections and cards.
internal const val SECTION_ANIM_MS = 200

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
internal fun CommitOnFocusLossTextField(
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
internal class InputUnit(
    val format: (Double) -> String,
    val parse: (Double) -> Double,
    val keyboardType: KeyboardType,
)

/** A stored speed as a speed input shows it: display units, one decimal like the speed fields. */
internal fun formatSpeedInput(valueKph: Double, profile: UserProfile): String =
    "%.1f".format(Locale.ROOT, UnitConversion.SPEED.toDisplay(valueKph, profile))

internal fun speedInputUnit(profile: UserProfile) =
    InputUnit(
        format = { formatSpeedInput(it, profile) },
        parse = { UnitConversion.SPEED.fromDisplay(it, profile) },
        keyboardType = KeyboardType.Decimal,
    )

/**
 * The text a number field stores when it loses focus, or null when the rider left [shown] as it
 * was. The shown text is rounded for display, so parsing it back would move the stored value: 25
 * km/h shows as 15.53 mph, which reads back as 24.99 km/h.
 */
internal fun textToCommit(shown: String, text: String): String? = text.takeIf { it != shown }

/** A value where 0 means unset and shows as an empty field. */
@Composable
internal fun NumberInput(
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
