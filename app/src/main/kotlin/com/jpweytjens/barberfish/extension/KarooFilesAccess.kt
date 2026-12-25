package com.jpweytjens.barberfish.extension

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager

/** The storage permissions the manifest declares; the config screen requests exactly these. */
internal val STORAGE_PERMISSIONS: Array<String> =
    arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
    )

/** True when every one of [STORAGE_PERMISSIONS] is granted. */
internal fun Context.hasStorageAccess(): Boolean = STORAGE_PERMISSIONS.all {
    checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
}

/**
 * True when Barberfish may read the Karoo's files now: the rider has turned KAROO FILES on and both
 * storage permissions are granted. The one answer to that question: nothing starts reading the
 * Karoo's files except through it.
 */
internal fun Context.mayReadKarooFiles(enabled: Boolean): Boolean = enabled && hasStorageAccess()
