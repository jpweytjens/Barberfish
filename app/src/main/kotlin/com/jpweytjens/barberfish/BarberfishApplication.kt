package com.jpweytjens.barberfish

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.util.Log
import com.jpweytjens.barberfish.extension.streamConfigSnapshot
import com.jpweytjens.barberfish.log.DeveloperLog
import com.jpweytjens.barberfish.log.FileTree
import com.jpweytjens.barberfish.log.LogFile
import com.jpweytjens.barberfish.log.UNKNOWN_VERSION
import com.jpweytjens.barberfish.log.Versions
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Tags every line "Barberfish" so `adb logcat -s Barberfish` catches all of it. Release builds keep
 * warnings and errors only. A line tagged with a log component shows it in front: `[grademap] …`.
 */
private class BarberfishTree(private val minPriority: Int) : Timber.DebugTree() {
    override fun createStackElementTag(element: StackTraceElement): String = "Barberfish"

    override fun isLoggable(tag: String?, priority: Int): Boolean = priority >= minPriority

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        val shown = if (tag == null || tag == "Barberfish") message else "[$tag] $message"
        super.log(priority, "Barberfish", shown, t)
    }
}

class BarberfishApplication : Application() {
    /** The debug log's tree: the Report a bug section reads the log through it. */
    lateinit var debugLog: FileTree
        private set

    override fun onCreate() {
        super.onCreate()
        Timber.plant(BarberfishTree(if (BuildConfig.DEBUG) Log.VERBOSE else Log.WARN))
        startDeveloperLog()
    }

    /**
     * Plants the debug log's tree and follows the debug log switch for the life of the process. The
     * scope is the process's own: the log must outlive every view and service.
     */
    private fun startDeveloperLog() {
        val tree = FileTree(LogFile(File(filesDir, "log")), BuildConfig.DEBUG, Process.myPid())
        debugLog = tree
        Timber.plant(tree)
        // Now, not after the versions: a crash early in start-up is the one most worth having.
        DeveloperLog.installCrashHandler(tree)
        // Off the main thread: reading the Karoo software version runs getprop.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val log = DeveloperLog(tree, versions().startMessage())
            // The snapshot carries the switch too: one stream, so one record per change.
            streamConfigSnapshot().collect { log.onConfig(it.developer.logEnabled, it) }
        }
    }

    private fun versions(): Versions {
        val rideapp =
            try {
                packageManager.getPackageInfo(RIDEAPP_PACKAGE, 0).versionName
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        return Versions(
            barberfish = BuildConfig.VERSION_NAME,
            build = BuildConfig.VERSION_CODE,
            channel = if (BuildConfig.VERSION_NAME.contains("-beta")) "beta" else "stable",
            karooSoftware = systemProperty(KAROO_SOFTWARE_PROPERTY) ?: UNKNOWN_VERSION,
            android = Build.VERSION.RELEASE,
            rideapp = rideapp ?: UNKNOWN_VERSION,
            utcOffset = ZoneId.systemDefault().rules.getOffset(Instant.now()).id,
        )
    }

    /** A system property through `getprop`, the one way an app may read it; null when unset. */
    private fun systemProperty(name: String): String? = runCatching {
        val getprop = ProcessBuilder("getprop", name).start()
        try {
            getprop.inputStream.bufferedReader().use { it.readText().trim() }
        } finally {
            // Its errors are of no use: closed unread, then the process is waited for.
            getprop.errorStream.close()
            getprop.waitFor()
        }
    }
        .getOrNull()
        ?.ifEmpty { null }

    private companion object {
        const val RIDEAPP_PACKAGE = "io.hammerhead.rideapp"
        // The Karoo software build version, as Hammerhead's change logs number it.
        const val KAROO_SOFTWARE_PROPERTY = "ro.kos.build.version"
    }
}
