package com.jpweytjens.barberfish.log

import android.util.Log
import com.jpweytjens.barberfish.extension.ConfigSnapshot
import io.hammerhead.karooext.models.HardwareType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

private val snapshotJson = Json { encodeDefaults = true }

/** The Karoo model as the log and the download name write it. */
fun karooModel(type: HardwareType?): String =
    when (type) {
        HardwareType.K2 -> "K2"
        HardwareType.KAROO -> "K3"
        else -> "unknown"
    }

/** How every start record begins; the share page finds the starts by it. */
const val START_RECORD_PREFIX = "debug log started: "

/** Written for a version that could not be read. */
const val UNKNOWN_VERSION = "unknown"

/**
 * Which Barberfish wrote the log and what it ran on, as the start record carries them: [channel] is
 * `stable` or `beta`, [karooSoftware] the Karoo software build version Hammerhead's change logs
 * name, [rideapp] the ride app's own version, and [utcOffset] the Karoo's offset from UTC (such as
 * `+01:00`), so the export page can show the log's UTC times in local time.
 */
data class Versions(
    val barberfish: String,
    val build: Int,
    val channel: String,
    val karooSoftware: String,
    val android: String,
    val rideapp: String,
    val utcOffset: String,
) {
    /** The start record's message: the prefix, then each version as a logfmt field. */
    fun startMessage(): String =
        START_RECORD_PREFIX +
            logfmtFields(
                listOf(
                    "barberfish" to barberfish,
                    "build" to build.toString(),
                    "channel" to channel,
                    "karoo_software" to karooSoftware,
                    "android" to android,
                    "rideapp" to rideapp,
                    "utc_offset" to utcOffset,
                )
            )

    companion object {
        /** The versions in a [startMessage], or null when [message] is not one. */
        fun fromStartMessage(message: String): Versions? {
            if (!message.startsWith(START_RECORD_PREFIX)) return null
            val f = parseLogfmt(message.removePrefix(START_RECORD_PREFIX))
            val build = f["build"]?.toIntOrNull()
            return if (build == null) null
            else
                Versions(
                    barberfish = f["barberfish"] ?: UNKNOWN_VERSION,
                    build = build,
                    channel = f["channel"] ?: UNKNOWN_VERSION,
                    karooSoftware = f["karoo_software"] ?: UNKNOWN_VERSION,
                    android = f["android"] ?: UNKNOWN_VERSION,
                    rideapp = f["rideapp"] ?: UNKNOWN_VERSION,
                    utcOffset = f["utc_offset"] ?: UNKNOWN_VERSION,
                )
        }
    }
}

/** The settings as one JSON object, with ride profiles by id only: their names are the rider's. */
fun configRecordMessage(snapshot: ConfigSnapshot): String {
    val settings = snapshotJson.encodeToJsonElement(snapshot).jsonObject
    val profileIds = JsonArray(snapshot.discoveredProfiles.keys.map(::JsonPrimitive))
    return JsonObject(settings + ("discoveredProfiles" to profileIds)).toString()
}

/**
 * The debug log's own records. Each time the log is switched on, it opens with the start record and
 * the settings; while on, the settings are written again whenever they change; switching it off
 * deletes the log.
 */
class DeveloperLog(private val tree: FileTree, private val startMessage: String) {
    private var on = false
    private var lastConfig: ConfigSnapshot? = null

    fun onConfig(enabled: Boolean, snapshot: ConfigSnapshot) {
        val wasOn = on
        on = enabled
        if (enabled && !wasOn) {
            // Before anything that waits for the switch, such as the Karoo context, can write.
            tree.switchOn(LogComponent.APP, Log.INFO, startMessage)
            lastConfig = null
        }
        tree.enabled = enabled
        // Every time, not only when switched off: a log left by a process stopped mid-way goes too.
        if (!enabled) tree.clear()
        if (enabled && snapshot != lastConfig) {
            tree.writeHeader(LogComponent.CONFIG, Log.INFO, configRecordMessage(snapshot))
            lastConfig = snapshot
        }
    }

    companion object {
        /**
         * Writes an uncaught exception to [tree] before the process dies, then lets it die. It
         * needs only the tree, so it is in place before the versions are read.
         */
        fun installCrashHandler(tree: FileTree) {
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, e ->
                tree.write(LogComponent.APP, Log.ERROR, "uncaught exception", e)
                tree.flush()
                previous?.uncaughtException(thread, e)
            }
        }
    }
}
