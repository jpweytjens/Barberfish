package com.jpweytjens.barberfish.datatype.shared

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
enum class ZonePalette(val label: String) {
    KAROO("Karoo"),
    // Betas stored this palette as SURGEONFISH before it took the house name.
    @JsonNames("SURGEONFISH") BARBERFISH("Barberfish"),
    WAHOO_GEN3("Wahoo"),
    // The only Wahoo palette before the Wahoo app's colors were added, stored as WAHOO.
    @SerialName("WAHOO") WAHOO_LEGACY("Wahoo (legacy)"),
    INTERVALS("Intervals.icu"),
    ZWIFT("Zwift"),
    HSLUV("HSLuv"),
}
