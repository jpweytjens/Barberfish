package com.jpweytjens.barberfish.log

/** The `component` written for a line whose tag names no [LogComponent]. */
const val OTHER_COMPONENT = "other"

/**
 * The parts of Barberfish that write to the debug log. A line reaches a user's log only when its
 * call site names one of these with `Timber.tag(component.key)`, so an entry is added once that
 * component's lines have been checked for private data. The Developer section lists these
 * descriptions as what the log contains.
 */
enum class LogComponent(val key: String, val description: String) {
    APP("app", "Barberfish version, Karoo model and Android version at each start, and crashes"),
    CONFIG("config", "Your Barberfish settings, with ride profiles by id only"),
    GRADEMAP("grademap", "Grade map: zoom, progress along the route, and what was drawn");

    companion object {
        fun fromKey(key: String?): LogComponent? = entries.firstOrNull { it.key == key }
    }
}
