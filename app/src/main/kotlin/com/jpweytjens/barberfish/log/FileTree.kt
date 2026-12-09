package com.jpweytjens.barberfish.log

import android.util.Log
import java.time.Instant
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

/**
 * Whether a line belongs in the debug log. A release build (stable or beta, what users run) keeps
 * only lines whose tag names a [LogComponent], from debug up: being tagged means the component's
 * lines were checked for private data. A debug build keeps every line.
 */
fun reachesFile(tag: String?, priority: Int, debugBuild: Boolean): Boolean =
    if (debugBuild) priority >= Log.VERBOSE
    else LogComponent.fromKey(tag) != null && priority >= Log.DEBUG

private const val READ_TIMEOUT_S = 5L

/**
 * The Timber tree behind the debug log. While [enabled], each line that [reachesFile] is written as
 * one logfmt record, with coordinates removed, on a single background thread so a log call never
 * waits on the disk.
 */
class FileTree(
    private val file: LogFile,
    private val debugBuild: Boolean,
    private val pid: Int,
    private val clock: () -> Instant = Instant::now,
) : Timber.Tree() {
    private val switch = MutableStateFlow(false)

    var enabled: Boolean
        get() = switch.value
        set(value) {
            switch.value = value
        }

    /** Whether the log is on, now and on every change: what writes to it waits for this. */
    val on: StateFlow<Boolean> = switch.asStateFlow()

    private val writer = Executors.newSingleThreadExecutor { r ->
        Thread(r, "barberfish-log").apply { isDaemon = true }
    }

    override fun isLoggable(tag: String?, priority: Int): Boolean =
        enabled && reachesFile(tag, priority, debugBuild)

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        val component = LogComponent.fromKey(tag)?.key ?: OTHER_COMPONENT
        enqueue(priority, component, withoutStackTrace(message, t), t)
    }

    /** Writes a record for [component] directly, for the log's own start and config records. */
    fun write(component: LogComponent, priority: Int, message: String, t: Throwable? = null) {
        if (enabled) enqueue(priority, component.key, message, t)
    }

    /**
     * Writes a record that every file of the log should open with, the start record and the
     * settings: it is written now, and again at the top of each fresh file after a rollover. A
     * later header record for the same [component] replaces the earlier one.
     */
    fun writeHeader(component: LogComponent, priority: Int, message: String) {
        if (enabled)
            enqueue(priority, component.key, message, null) { header[component] = repeated(it) }
    }

    /**
     * Switches the log on with a header record for [component] as its first record. The record is
     * queued before the switch flips, so nothing that waits for [on] can write ahead of it.
     */
    fun switchOn(component: LogComponent, priority: Int, message: String) {
        enqueue(priority, component.key, message, null, whileOff = true) {
            header[component] = repeated(it)
        }
        enabled = true
    }

    /**
     * The log as it stands once the records already queued are written. The read takes its turn on
     * the writer thread, so a rollover or [clear] never lands halfway through it. Should the writer
     * still be busy after [READ_TIMEOUT_S], the files are read as they are.
     */
    fun read(): ByteArray = runCatching {
        writer.submit(Callable { file.joined() }).get(READ_TIMEOUT_S, TimeUnit.SECONDS)
    }
        .getOrElse { file.joined() }

    /** The log's size in bytes, read on the writer thread like [read]. */
    fun size(): Long = runCatching {
        writer.submit(Callable { file.size() }).get(READ_TIMEOUT_S, TimeUnit.SECONDS)
    }
        .getOrElse { file.size() }

    /** Waits up to [timeoutMs] for the records already queued to reach the file. */
    fun flush(timeoutMs: Long = 1000) {
        runCatching { writer.submit {}.get(timeoutMs, TimeUnit.MILLISECONDS) }
    }

    fun clear() {
        writer.execute {
            header.clear()
            file.delete()
        }
    }

    // Read and written on the writer thread only.
    private val header = LinkedHashMap<LogComponent, String>()

    // Coordinates are removed before formatting, so the guard sees real newlines and tabs, and its
    // replacement is quoted like any other text.
    @Suppress("LongParameterList")
    private fun enqueue(
        priority: Int,
        component: String,
        message: String,
        t: Throwable?,
        whileOff: Boolean = false,
        written: (String) -> Unit = {},
    ) {
        val time = clock()
        writer.execute {
            // A line that passed the switch just before it went off would land after the delete.
            if (!enabled && !whileOff) return@execute
            val trace = t?.stackTraceToString()?.let(::removeCoordinates)
            val record =
                logfmtRecord(time, priority, component, pid, removeCoordinates(message), trace)
            runCatching { file.append(record, header.values.toList()) }
            written(record)
        }
    }

    // Timber has already added the stack trace to the message; the record keeps it in its own key.
    private fun withoutStackTrace(message: String, t: Throwable?): String {
        val trace = t?.stackTraceToString() ?: return message
        return if (message == trace) "" else message.removeSuffix("\n$trace")
    }
}
