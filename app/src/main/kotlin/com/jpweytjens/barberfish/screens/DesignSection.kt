package com.jpweytjens.barberfish.screens

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.jpweytjens.barberfish.color.Grey100
import com.jpweytjens.barberfish.extension.DataFieldDesignConfig
import com.jpweytjens.barberfish.extension.LabelSize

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
