package com.jpweytjens.barberfish.extension

import io.hammerhead.karooext.models.RideState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** A version offered by the update channel's manifest. */
@Serializable data class AvailableVersion(val name: String, val code: Int)

/**
 * What the last update check found, and the version the rider was last told about. Both survive
 * restarts, so a rider hears of each version once and the config screen can show it offline.
 */
@Serializable
data class UpdateRecord(val latest: AvailableVersion? = null, val notifiedCode: Int? = null)

/** The latest version, if it is newer than the one installed. */
fun UpdateRecord.newerThan(installedCode: Int): AvailableVersion? = latest?.takeIf {
    it.code > installedCode
}

@Serializable private data class Manifest(val latestVersion: String, val latestVersionCode: Int)

private val manifestJson = Json { ignoreUnknownKeys = true }

/** The version a manifest offers, or null when it names none. */
fun parseManifest(body: ByteArray): AvailableVersion? =
    try {
        manifestJson.decodeFromString<Manifest>(body.decodeToString()).let {
            AvailableVersion(it.latestVersion, it.latestVersionCode)
        }
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

/**
 * Checks the update channel once and tells the rider about a newer version once. The result is
 * recorded right away, for the config screen, through [editRecord], which applies a change to the
 * stored record and returns the result; the banner waits until no ride is recording or paused, and
 * is skipped for a version already announced.
 */
suspend fun announceUpdate(
    installedCode: Int,
    fetchLatest: suspend () -> AvailableVersion?,
    rideStates: Flow<RideState>,
    editRecord: suspend ((UpdateRecord) -> UpdateRecord) -> UpdateRecord,
    post: (AvailableVersion) -> Unit,
) {
    val latest = fetchLatest() ?: return
    val record = editRecord { it.copy(latest = latest) }
    if (latest.code <= maxOf(installedCode, record.notifiedCode ?: 0)) return
    rideStates.first { it is RideState.Idle }
    post(latest)
    editRecord { it.copy(notifiedCode = latest.code) }
}
