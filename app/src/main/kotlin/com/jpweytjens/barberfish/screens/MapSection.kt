package com.jpweytjens.barberfish.screens

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import com.jpweytjens.barberfish.color.GradePalette
import com.jpweytjens.barberfish.color.mapNeutral
import com.jpweytjens.barberfish.extension.ChevronEmphasis
import com.jpweytjens.barberfish.extension.ElevationSimplification
import com.jpweytjens.barberfish.extension.GradeMapConfig
import com.jpweytjens.barberfish.extension.GradeMapWidth
import com.jpweytjens.barberfish.extension.SparklineConfig
import com.jpweytjens.barberfish.map.resolveGradeMapTuning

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
                    neutral = mapNeutral(gradePalette, forText = false),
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
                    neutral = mapNeutral(gradePalette, forText = false),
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
