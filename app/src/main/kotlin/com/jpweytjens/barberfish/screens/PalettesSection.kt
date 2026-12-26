package com.jpweytjens.barberfish.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpweytjens.barberfish.color.FieldColor
import com.jpweytjens.barberfish.color.GradePalette
import com.jpweytjens.barberfish.color.ZonePalette
import com.jpweytjens.barberfish.color.bestTextOnBackground
import com.jpweytjens.barberfish.color.zoneColor
import com.jpweytjens.barberfish.datatype.shared.DEFAULT_HR_ZONES
import com.jpweytjens.barberfish.datatype.shared.DEFAULT_POWER_ZONES
import com.jpweytjens.barberfish.datatype.shared.zoneLimit
import com.jpweytjens.barberfish.extension.ZoneConfig
import io.hammerhead.karooext.models.UserProfile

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
        label = ZonePalette::label,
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
        label = ZonePalette::label,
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
                FieldColor.Zone(z, zoneCount, isHr),
                palette,
                forText = true,
                isNightMode = isNightMode,
            )
        }
    val fillColors =
        (1..zoneCount).map { z ->
            zoneColor(FieldColor.Zone(z, zoneCount, isHr), palette, forText = false)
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
