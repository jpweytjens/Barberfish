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

/** The first record of every log: which Barberfish, on which Android, next to which rideapp. */
fun startRecordMessage(
    versionName: String,
    versionCode: Int,
    beta: Boolean,
    androidVersion: String,
    rideappVersion: String?,
): String =
    START_RECORD_PREFIX +
        "Barberfish $versionName ($versionCode) ${if (beta) "beta" else "stable"}, " +
        "Android $androidVersion, rideapp ${rideappVersion ?: "unknown"}"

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
        tree.enabled = enabled
        if (enabled && !wasOn) {
            tree.writeHeader(LogComponent.APP, Log.INFO, startMessage)
            lastConfig = null
        }
        // Every time, not only when switched off: a log left by a process stopped mid-way goes too.
        if (!enabled) tree.clear()
        if (enabled && snapshot != lastConfig) {
            tree.writeHeader(LogComponent.CONFIG, Log.INFO, configRecordMessage(snapshot))
            lastConfig = snapshot
        }
    }

    /** Writes an uncaught exception to the log before the process dies, then lets it die. */
    fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            tree.write(LogComponent.APP, Log.ERROR, "uncaught exception", e)
            tree.flush()
            previous?.uncaughtException(thread, e)
        }
    }
}
