package com.jpweytjens.barberfish.color

import kotlinx.serialization.Serializable

/** How a field shows its color. Settings store the value's name. */
@Serializable
enum class ZoneColorMode(val label: String) {
    NONE("None"),
    TEXT("Text"),
    BACKGROUND("Fill"),
}
