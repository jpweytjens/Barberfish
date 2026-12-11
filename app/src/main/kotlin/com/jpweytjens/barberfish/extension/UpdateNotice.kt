package com.jpweytjens.barberfish.extension

import android.content.Context
import android.content.pm.PackageManager
import com.jpweytjens.barberfish.BuildConfig
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.screens.OpenStoreActivity
import io.hammerhead.karooext.KarooSystemService
import io.hammerhead.karooext.models.RideState
import io.hammerhead.karooext.models.SystemNotification
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import timber.log.Timber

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

// Checks the update channel this build polls, the one the Karoo's store reads from our own
// manifest, and tells the rider once about each newer version.
suspend fun Context.checkForUpdate(karooSystem: KarooSystemService) {
    @Suppress("DEPRECATION") // the flags overload needs API 33; the K3 runs 32
    val url =
        packageManager
            .getApplicationInfo(packageName, PackageManager.GET_META_DATA)
            .metaData
            ?.getString("io.hammerhead.karooext.MANIFEST_URL") ?: return
    // A failed write must not crash the extension, which hosts every field.
    try {
        announceUpdate(
            installedCode = BuildConfig.VERSION_CODE,
            fetchLatest = { karooSystem.fetch(url)?.let(::parseManifest) },
            rideStates = karooSystem.streamRideState(),
            editRecord = { applicationContext.editUpdateRecord(it) },
            post = { postUpdateBanner(karooSystem, it) },
        )
    } catch (e: IOException) {
        Timber.w(e, "Could not record the update check")
    }
}

private fun Context.postUpdateBanner(karooSystem: KarooSystemService, version: AvailableVersion) {
    val name = getString(R.string.extension_name)
    karooSystem.dispatch(
        SystemNotification(
            id = "barberfish-update",
            message = "Version ${version.name} is available. Update in the extension store.",
            header = name,
            style = SystemNotification.Style.SETUP,
            action = "Update",
            actionIntent = OpenStoreActivity.ACTION,
        )
    )
}
