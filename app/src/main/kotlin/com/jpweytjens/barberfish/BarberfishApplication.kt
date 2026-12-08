package com.jpweytjens.barberfish

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.util.Log
import com.jpweytjens.barberfish.extension.streamConfigSnapshot
import com.jpweytjens.barberfish.extension.streamDeveloperConfig
import com.jpweytjens.barberfish.log.DeveloperLog
import com.jpweytjens.barberfish.log.FileTree
import com.jpweytjens.barberfish.log.LogFile
import com.jpweytjens.barberfish.log.startRecordMessage
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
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
    override fun onCreate() {
        super.onCreate()
        Timber.plant(BarberfishTree(if (BuildConfig.DEBUG) Log.VERBOSE else Log.WARN))
        startDeveloperLog()
    }

    /**
     * Plants the debug log's tree and follows the Developer switch for the life of the process. The
     * scope is the process's own: the log must outlive every view and service.
     */
    private fun startDeveloperLog() {
        val tree = FileTree(LogFile(File(filesDir, "log")), BuildConfig.DEBUG, Process.myPid())
        Timber.plant(tree)
        val log = DeveloperLog(tree, startMessage())
        log.installCrashHandler()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            combine(streamDeveloperConfig(), streamConfigSnapshot()) { developer, snapshot ->
                    developer.logEnabled to snapshot
                }
                .collect { (enabled, snapshot) -> log.onConfig(enabled, snapshot) }
        }
    }

    private fun startMessage(): String {
        val rideapp =
            try {
                packageManager.getPackageInfo(RIDEAPP_PACKAGE, 0).versionName
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        return startRecordMessage(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            beta = BuildConfig.VERSION_NAME.contains("-beta"),
            androidVersion = Build.VERSION.RELEASE,
            rideappVersion = rideapp,
        )
    }

    private companion object {
        const val RIDEAPP_PACKAGE = "io.hammerhead.rideapp"
    }
}
