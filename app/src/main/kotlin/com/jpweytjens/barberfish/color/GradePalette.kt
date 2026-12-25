package com.jpweytjens.barberfish.color

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/**
 * The grade palettes a rider can pick; [gradeBands] has their colors. Settings store the value's
 * name.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class GradePalette(val label: String) {
    // Betas stored this palette as SURGEONFISH before it took the house name.
    @JsonNames("SURGEONFISH") BARBERFISH("Barberfish"),
    KAROO("Karoo"),
    WAHOO("Wahoo"),
    GARMIN("Garmin"),
    HSLUV("HSLuv"),
    ZWIFT("Zwift"),
    TURBO("Turbo"),
}
