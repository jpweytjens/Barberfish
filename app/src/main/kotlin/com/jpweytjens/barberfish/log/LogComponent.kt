package com.jpweytjens.barberfish.log

/** The `component` written for a line whose tag names no [LogComponent]. */
const val OTHER_COMPONENT = "other"

/**
 * The parts of Barberfish that write to the debug log. A line reaches a user's log only when its
 * call site names one of these with `Timber.tag(component.key)`, so an entry is added once that
 * component's lines have been checked for private data. The Developer section lists the [contents]
 * of every entry as what the log contains.
 */
enum class LogComponent(val key: String, val contents: List<String>) {
    APP("app", listOf("Versions and Karoo model", "Crashes")),
    CONFIG("config", listOf("Your Barberfish settings")),
    GRADEMAP("grademap", listOf("Grade map activity"));

    companion object {
        fun fromKey(key: String?): LogComponent? = entries.firstOrNull { it.key == key }
    }
}
