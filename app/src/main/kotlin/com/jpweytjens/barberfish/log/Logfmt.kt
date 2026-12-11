package com.jpweytjens.barberfish.log

import android.util.Log
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// UTC, so log lines line up with the ride's FIT records.
private val timeFormat =
    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

private fun levelName(priority: Int): String =
    when (priority) {
        Log.VERBOSE -> "verbose"
        Log.DEBUG -> "debug"
        Log.INFO -> "info"
        Log.WARN -> "warn"
        Log.ERROR -> "error"
        else -> "assert"
    }

private val escapes =
    mapOf('"' to "\\\"", '\\' to "\\\\", '\n' to "\\n", '\t' to "\\t", '\r' to "\\r")

private fun needsQuotes(c: Char): Boolean = c == ' ' || c == '=' || c in escapes || c.isISOControl()

/** A value as logfmt writes it: bare when it can be, otherwise quoted and escaped. */
private fun logfmtValue(value: String): String {
    if (value.isNotEmpty() && value.none(::needsQuotes)) return value
    val escaped = buildString {
        for (c in value) append(escapes[c] ?: if (c.isISOControl()) " " else c.toString())
    }
    return "\"$escaped\""
}

/**
 * [fields] as `key=value` pairs, values written as [logfmtRecord] writes them; [parseLogfmt] reads
 * them back.
 */
fun logfmtFields(fields: List<Pair<String, String>>): String =
    fields.joinToString(" ") { (key, value) -> "$key=${logfmtValue(value)}" }

private val unescapes = escapes.entries.associate { (char, escaped) -> escaped[1] to char }

/**
 * The fields of one logfmt line, the reverse of [logfmtRecord]: quoted values are unescaped, and a
 * word without `=` is skipped.
 */
fun parseLogfmt(line: String): Map<String, String> =
    logfmtField.findAll(line).associate { m ->
        val raw = m.groupValues[2]
        val value =
            if (raw.startsWith('"')) {
                escapedChar.replace(raw.substring(1, raw.length - 1)) { e ->
                    (unescapes[e.value[1]] ?: e.value[1]).toString()
                }
            } else {
                raw
            }
        m.groupValues[1] to value
    }

// Possessive runs: a stack trace is kilobytes long, and one repetition per character would
// overflow the regex engine's stack.
private val logfmtField = Regex("""(?<=^|\s)([^\s="]+)=("(?:[^"\\]++|\\.)*+"|[^\s"]*)""")
private val escapedChar = Regex("""\\.""")

/**
 * One log record as a single logfmt line, without its line break: `time` (UTC), `level`,
 * `component`, `pid`, `message`, and `exception` (a stack trace) when there is one.
 */
@Suppress("LongParameterList")
fun logfmtRecord(
    time: Instant,
    priority: Int,
    component: String,
    pid: Int,
    message: String,
    exception: String?,
): String = buildString {
    append("time=").append(timeFormat.format(time))
    append(" level=").append(levelName(priority))
    append(" component=").append(logfmtValue(component))
    append(" pid=").append(pid)
    append(" message=").append(logfmtValue(message))
    if (exception != null) append(" exception=").append(logfmtValue(exception))
}

/** The key that marks a [repeated] record. */
const val REPEAT_KEY = "repeat"

/** [record] marked as a copy of an earlier record, written again at the top of a new file. */
fun repeated(record: String): String = "$record $REPEAT_KEY=true"

private const val REMOVED = "[coordinates removed]"
private val latLngForm = Regex("""LatLng\(lat=(-?\d+\.\d+), lng=(-?\d+\.\d+)\)""")
private val decimalPair =
    Regex("""(?<![\d.])(-?\d{1,3}\.\d{4,})(?:,\s*|\s+)(-?\d{1,3}\.\d{4,})(?![\d.])""")

private fun plausible(lat: String, lng: String): Boolean {
    val a = lat.toDoubleOrNull()
    val b = lng.toDoubleOrNull()
    return a != null && b != null && a in -90.0..90.0 && b in -180.0..180.0
}

/**
 * Replaces anything that reads as a latitude and longitude with `[coordinates removed]`: two
 * decimals with four or more fraction digits, in range, separated by a comma or a space, or the
 * `LatLng(lat=…, lng=…)` form. A guard behind the rule that log lines carry no location.
 */
fun removeCoordinates(text: String): String {
    val withoutLatLng =
        latLngForm.replace(text) { m ->
            if (plausible(m.groupValues[1], m.groupValues[2])) REMOVED else m.value
        }
    return decimalPair.replace(withoutLatLng) { m ->
        if (plausible(m.groupValues[1], m.groupValues[2])) REMOVED else m.value
    }
}
