package com.jpweytjens.barberfish.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpweytjens.barberfish.color.DANGER_ORANGE
import com.jpweytjens.barberfish.color.Grey500
import com.jpweytjens.barberfish.color.RDYLGN_GREEN
import com.jpweytjens.barberfish.color.RDYLGN_RED
import com.jpweytjens.barberfish.datatype.shared.UnitConversion
import com.jpweytjens.barberfish.extension.AvgSpeedThresholdConfig
import com.jpweytjens.barberfish.extension.CadenceThresholdConfig
import com.jpweytjens.barberfish.extension.SpeedThresholdConfig
import com.jpweytjens.barberfish.extension.SpeedThresholdSource
import com.jpweytjens.barberfish.extension.ThresholdMode
import io.hammerhead.karooext.models.UserProfile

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

private val RPM_INPUT_UNIT =
    InputUnit(
        format = { it.toInt().toString() },
        parse = { it },
        keyboardType = KeyboardType.Number,
    )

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
    val speedUnit = UnitConversion.SPEED.unit(profile)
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
    val speedUnit = UnitConversion.SPEED.unit(profile)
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
