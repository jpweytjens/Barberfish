package com.jpweytjens.barberfish.log

import com.jpweytjens.barberfish.BuildConfig
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale

private const val BYTES_PER_KB = 1024.0
private const val MINUTE_PRECISION = 16 // "2026-12-08T12:04"

private fun html(text: String): String =
    text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

private val minuteFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/**
 * A record's [time] to the minute, in local time at [offset]. A UTC time without a known offset
 * says UTC; a time from an older log, written in local time without a `Z`, is shown as it is.
 */
private fun minute(time: String?, offset: ZoneOffset?): String {
    if (time == null) return "–"
    val instant = runCatching { Instant.parse(time) }.getOrNull()
    return when {
        instant == null -> time.take(MINUTE_PRECISION).replace('T', ' ')
        offset == null -> minuteFormat.format(instant.atOffset(ZoneOffset.UTC)) + " UTC"
        else -> minuteFormat.format(instant.atOffset(offset))
    }
}

/** The offset in the newest start record, null when it has none. */
private fun offsetOf(vs: List<Versions>): ZoneOffset? =
    vs.lastOrNull()?.let { runCatching { ZoneOffset.of(it.utcOffset) }.getOrNull() }

private fun size(bytes: Long): String =
    if (bytes < BYTES_PER_KB * BYTES_PER_KB) {
        String.format(Locale.ROOT, "%.0f KB", bytes / BYTES_PER_KB)
    } else {
        String.format(Locale.ROOT, "%.1f MB", bytes / (BYTES_PER_KB * BYTES_PER_KB))
    }

private const val PAGE_STYLE =
    """
    body { margin: 0; font-family: -apple-system, Roboto, "Helvetica Neue", sans-serif;
           background: #f4f4f4; color: #111; }
    header { background: #FBE401; padding: 16px 20px; display: flex; gap: 14px;
             align-items: center; }
    header img { width: 56px; height: 56px; }
    header h1 { margin: 0; font-size: 1.4em; }
    header p { margin: 4px 0 0; }
    main { padding: 12px 16px 32px; }
    section { background: #fff; border: 1px solid #ddd; border-radius: 8px;
              padding: 12px 14px; margin-bottom: 12px; }
    h2 { font-size: 0.8em; letter-spacing: 0.05em; text-transform: uppercase; color: #555;
         margin: 0 0 8px; }
    .actions { display: flex; gap: 10px; margin-top: 12px; }
    .actions a { flex: 1; text-align: center; padding: 12px; border-radius: 8px;
                 font-weight: 600; text-decoration: none; color: #111; }
    .primary { background: #FBE401; }
    .secondary { background: #F4F4F4; }
    .report { display: block; text-align: center; padding: 12px; border-radius: 8px;
              font-weight: 600; text-decoration: none; color: #111; background: #F4F4F4;
              margin-top: 8px; }
    .note { margin: 0; color: #555; }
    dl { display: grid; grid-template-columns: auto 1fr; gap: 4px 12px; margin: 0; }
    dt { color: #555; }
    dd { margin: 0; }
    .problem { border-top: 1px solid #eee; padding: 8px 0; }
    .problem:first-of-type { border-top: none; }
    .meta { font-size: 0.85em; color: #555; }
    .error { color: #c62828; font-weight: 600; }
    .warn { color: #b26a00; font-weight: 600; }
    pre { white-space: pre-wrap; font-size: 0.75em; }
    """

/**
 * The export page, in the order it is used: which versions wrote the log, what is in it and the two
 * ways to take it, how to report a bug with it, then the detail. Log text is escaped.
 */
@Suppress("LongParameterList")
internal fun exportPage(
    s: LogSummary,
    bytes: Long,
    model: String,
    token: String,
    logo: ByteArray?,
): String = buildString {
    append("<!DOCTYPE html><html><head><meta charset=\"utf-8\">")
    append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
    val logoData = logo?.let { "data:image/png;base64," + Base64.getEncoder().encodeToString(it) }
    append("<title>Barberfish log export</title><style>$PAGE_STYLE</style>")
    logoData?.let { append("<link rel=\"icon\" type=\"image/png\" href=\"$it\">") }
    append("</head><body><header>")
    logoData?.let { append("<img alt=\"\" src=\"$it\">") }
    append("<h1>Barberfish log export</h1></header><main>")
    versionsSection(s.versions, model)
    val offset = offsetOf(s.versions)
    logSection(s, bytes, token, offset)
    reportSection(model)
    problemsSection(s.latestProblems, offset)
    append("<section><h2>By component</h2><dl>")
    s.byComponent.forEach { (component, count) ->
        append("<dt>${html(component)}</dt><dd>$count</dd>")
    }
    append("</dl></section></main></body></html>")
}

/** Each version as it changed within the log, oldest first: "4.0 (14) stable → 4.1 (15) stable". */
private fun StringBuilder.versionsSection(vs: List<Versions>, model: String) {
    fun row(label: String, each: (Versions) -> String) =
        append("<dt>$label</dt><dd>${html(vs.map(each).changes().joinToString(" → "))}</dd>")
    append("<section><h2>Versions</h2><dl>")
    if (vs.isEmpty()) {
        append("<dt>Karoo</dt><dd>${html(model)}</dd>")
        append("<dt>Barberfish</dt><dd>No start recorded</dd>")
    } else {
        row("Barberfish") { "${it.barberfish} (${it.build}) ${it.channel}" }
        append("<dt>Karoo</dt><dd>${html(model)}, software ")
        append("${html(vs.map { it.karooSoftware }.changes().joinToString(" → "))}</dd>")
        row("Android") { it.android }
    }
    append("</dl></section>")
}

private fun StringBuilder.logSection(
    s: LogSummary,
    bytes: Long,
    token: String,
    offset: ZoneOffset?,
) {
    append("<section><h2>Log</h2><dl>")
    append("<dt>From</dt><dd>${html(minute(s.firstTime, offset))}</dd>")
    append("<dt>To</dt><dd>${html(minute(s.lastTime, offset))}</dd>")
    append("<dt>Size</dt><dd>${size(bytes)}, ${s.lines} lines</dd>")
    append("<dt>Starts</dt><dd>${s.starts}</dd>")
    append("<dt>Problems</dt><dd>${s.warnings} warnings, ${s.errors} errors</dd>")
    append("</dl><div class=\"actions\">")
    append("<a class=\"primary\" href=\"/$token/download\">Download log</a>")
    append("<a class=\"secondary\" href=\"/$token/log\">View log</a></div></section>")
}

private fun StringBuilder.reportSection(model: String) {
    append("<section><h2>Report a bug</h2>")
    append("<p class=\"note\">Opens a bug report on GitHub with your Barberfish version ")
    append("filled in. Download the log first, then attach the log to the report. GitHub ")
    append("issues are public, so anyone can read an attached log.</p>")
    append("<a class=\"report\" target=\"_blank\" rel=\"noopener\" ")
    append("href=\"${html(bugReportUrl(model, BuildConfig.VERSION_NAME))}\">")
    append("Report a bug</a></section>")
}

private fun StringBuilder.problemsSection(problems: List<LogProblem>, offset: ZoneOffset?) {
    if (problems.isEmpty()) return
    append("<section><h2>Latest problems</h2>")
    problems.forEach { p ->
        append("<div class=\"problem\"><div class=\"meta\">${html(minute(p.time, offset))} ")
        append("<span class=\"${html(p.level)}\">${html(p.level)}</span> ")
        append("${html(p.component)}</div><div>${html(p.message)}</div>")
        p.exception?.let {
            append("<details><summary>Stack trace</summary><pre>${html(it)}</pre>")
            append("</details>")
        }
        append("</div>")
    }
    append("</section>")
}
