package com.jpweytjens.barberfish.extension

import com.jpweytjens.barberfish.color.ZoneColorMode
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonTransformingSerializer

/**
 * What a HUD slot shows: a [field], in the slot's own [colorMode]. [configs] keeps the settings of
 * every field with settings, so switching to another field and back loses none. [windShowSpeed]
 * stacks the ride speed above the wind.
 */
@OptIn(ExperimentalSerializationApi::class)
@KeepGeneratedSerializer
@Serializable(with = HUDSlotConfigSerializer::class)
data class HUDSlotConfig(
    val field: HUDSlotField = HUDSlotField.Power,
    val colorMode: ZoneColorMode = ZoneColorMode.TEXT,
    val configs: HUDFieldConfigs = HUDFieldConfigs(),
    val windShowSpeed: Boolean = false,
) {
    /** This slot with [edit] applied to its field settings. */
    fun withConfigs(edit: HUDFieldConfigs.() -> HUDFieldConfigs) = copy(configs = configs.edit())
}

/**
 * A HUD slot's own settings for each field that has any, in the types the data fields use. Their
 * color mode is not read: the slot's applies to whichever field it shows. Avg Speed shares one
 * entry with and without pauses, and the speed above the wind takes its smoothing from [speed].
 */
@Serializable
data class HUDFieldConfigs(
    val power: PowerFieldConfig = PowerFieldConfig(),
    val speed: SpeedFieldConfig = SpeedFieldConfig(),
    val avgSpeed: AvgSpeedFieldConfig = AvgSpeedFieldConfig(),
    val cadence: CadenceFieldConfig = CadenceFieldConfig(),
    val grade: GradeFieldConfig = GradeFieldConfig(),
    val powerZone: PowerZoneFieldConfig = PowerZoneFieldConfig(),
    val hrZone: HRZoneFieldConfig = HRZoneFieldConfig(),
)

/**
 * Reads slots saved before 6.0 too. Those held every field's options side by side, which move here
 * to the field they belong to. An option missing from the saved slot keeps its default.
 */
@OptIn(ExperimentalSerializationApi::class)
internal object HUDSlotConfigSerializer :
    JsonTransformingSerializer<HUDSlotConfig>(HUDSlotConfig.generatedSerializer()) {
    override fun transformDeserialize(element: JsonElement): JsonElement {
        if (element !is JsonObject || "configs" in element) return element
        fun config(vararg options: Pair<String, String>) =
            JsonObject(options.mapNotNull { (new, old) -> element[old]?.let { new to it } }.toMap())
        val configs =
            mapOf(
                "power" to config("smoothing" to "powerSmoothing"),
                "speed" to config("smoothing" to "speedSmoothing", "threshold" to "speedThreshold"),
                "avgSpeed" to config("threshold" to "avgSpeedThreshold"),
                "cadence" to
                    config("smoothing" to "cadenceSmoothing", "threshold" to "cadenceThreshold"),
                "grade" to
                    config(
                        "precision" to "gradePrecision",
                        "showPercentSign" to "gradeShowPercentSign",
                    ),
                "powerZone" to config("zoneDisplayMode" to "zoneDisplayMode"),
                "hrZone" to config("zoneDisplayMode" to "zoneDisplayMode"),
            )
        return JsonObject(element + ("configs" to JsonObject(configs)))
    }
}
