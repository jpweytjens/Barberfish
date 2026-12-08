package com.jpweytjens.barberfish.log

import com.jpweytjens.barberfish.BuildConfig
import fi.iki.elonen.NanoHTTPD
import java.io.IOException
import java.net.URLEncoder
import java.security.SecureRandom
import java.time.LocalDate
import java.util.Base64
import java.util.Locale

private const val FIRST_PORT = 8080
private const val LAST_PORT = 8089
private const val TOKEN_LENGTH = 6
private const val TOKEN_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"
private const val BYTES_PER_KB = 1024.0
private const val MINUTE_PRECISION = 16 // "2026-12-08T12:04"
private const val ISSUES_NEW = "https://github.com/jpweytjens/Barberfish/issues/new"

/** The download's name without extension: device, version and date, for the issue it lands in. */
fun downloadBaseName(model: String, version: String, date: LocalDate): String =
    "barberfish-log-$model-$version-$date"

/** The secret path segment that keeps the log from anyone who merely shares the network. */
fun newToken(random: SecureRandom = SecureRandom()): String =
    (1..TOKEN_LENGTH).map { TOKEN_ALPHABET[random.nextInt(TOKEN_ALPHABET.length)] }.joinToString("")

/**
 * Serves the debug log to a phone on the same network, under `/<token>`: a page summarising the
 * log, the log to read at `/<token>/log`, and to save at `/<token>/download`. Every other request
 * is 404. [log], [baseName] and [model] are read per request, so each answer is the log as it is
 * then. [logo], a PNG, heads the page when given.
 */
@Suppress("LongParameterList")
class LogServer(
    host: String,
    port: Int,
    val token: String,
    private val log: () -> ByteArray,
    private val baseName: () -> String,
    private val model: () -> String,
    private val logo: ByteArray? = null,
) : NanoHTTPD(host, port) {
    override fun serve(session: IHTTPSession): Response =
        when {
            session.method != Method.GET -> notFound()
            session.uri == "/$token" -> page()
            session.uri == "/$token/log" -> file("inline")
            session.uri == "/$token/download" -> file("attachment")
            else -> notFound()
        }

    private fun page(): Response {
        val bytes = log()
        return newFixedLengthResponse(
            Response.Status.OK,
            "text/html; charset=utf-8",
            summaryPage(summarize(bytes), bytes.size.toLong(), model(), token, logo),
        )
    }

    private fun file(disposition: String): Response {
        val bytes = log()
        return newFixedLengthResponse(
                Response.Status.OK,
                "text/plain; charset=utf-8",
                bytes.inputStream(),
                bytes.size.toLong(),
            )
            .apply {
                addHeader("Content-Disposition", "$disposition; filename=\"${baseName()}.log\"")
            }
    }

    private fun notFound(): Response =
        newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
}

/** Starts a [LogServer] on the first free port from 8080 to 8089, or returns null if none is. */
@Suppress("LongParameterList")
fun startLogServer(
    host: String,
    token: String,
    log: () -> ByteArray,
    baseName: () -> String,
    model: () -> String,
    logo: ByteArray? = null,
): LogServer? =
    (FIRST_PORT..LAST_PORT).firstNotNullOfOrNull { port ->
        val server = LogServer(host, port, token, log, baseName, model, logo)
        try {
            server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
            server
        } catch (_: IOException) {
            null
        }
    }

private fun html(text: String): String =
    text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

private fun minute(time: String?): String = time?.take(MINUTE_PRECISION)?.replace('T', ' ') ?: "–"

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
    .actions { display: flex; gap: 10px; }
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

/** The export page: what is in the log, and the two ways to take it. Log text is escaped. */
@Suppress("LongParameterList")
private fun summaryPage(
    s: LogSummary,
    bytes: Long,
    model: String,
    token: String,
    logo: ByteArray?,
): String = buildString {
    append("<!DOCTYPE html><html><head><meta charset=\"utf-8\">")
    append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
    append("<title>Barberfish log export</title><style>$PAGE_STYLE</style></head><body>")
    append("<header>")
    logo?.let {
        append("<img alt=\"\" src=\"data:image/png;base64,")
        append(Base64.getEncoder().encodeToString(it))
        append("\">")
    }
    append("<div><h1>Barberfish log export</h1>")
    append("<p>${html(s.start ?: "No start recorded")} · Karoo ${html(model)}</p></div>")
    append("</header>")
    append("<main><section class=\"actions\">")
    append("<a class=\"primary\" href=\"/$token/download\">Download</a>")
    append("<a class=\"secondary\" href=\"/$token/log\">View</a></section>")
    append("<section><h2>Report a bug</h2>")
    append("<p class=\"note\">Opens a bug report on GitHub with your Karoo and version ")
    append("filled in. Download first, then attach the log to the report.</p>")
    append("<a class=\"report\" target=\"_blank\" rel=\"noopener\" ")
    append("href=\"${html(bugReportUrl(model, BuildConfig.VERSION_NAME))}\">")
    append("Report a bug</a></section>")
    append("<section><h2>Log</h2><dl>")
    append("<dt>From</dt><dd>${minute(s.firstTime)}</dd>")
    append("<dt>To</dt><dd>${minute(s.lastTime)}</dd>")
    append("<dt>Size</dt><dd>${size(bytes)}, ${s.lines} lines</dd>")
    append("<dt>Starts</dt><dd>${s.starts}</dd>")
    append("<dt>Problems</dt><dd>${s.warnings} warnings, ${s.errors} errors</dd>")
    append("</dl></section>")
    append("<section><h2>By component</h2><dl>")
    s.byComponent.forEach { (component, count) ->
        append("<dt>${html(component)}</dt><dd>$count</dd>")
    }
    append("</dl></section>")
    if (s.latestProblems.isNotEmpty()) {
        append("<section><h2>Latest problems</h2>")
        s.latestProblems.forEach { p ->
            append("<div class=\"problem\"><div class=\"meta\">${minute(p.time)} ")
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
    append("</main></body></html>")
}

/** The Karoo dropdown's options in `.github/ISSUE_TEMPLATE/bug_report.yml`, by model. */
internal val KAROO_OPTIONS = mapOf("K2" to "Karoo 2", "K3" to "Karoo 3")

/**
 * A new GitHub issue from the bug report template, with the Karoo model and Barberfish version
 * filled in. A model the template has no option for is left for the reporter to pick.
 */
fun bugReportUrl(model: String, version: String): String {
    val fields =
        listOfNotNull(
            "template" to "bug_report.yml",
            KAROO_OPTIONS[model]?.let { "karoo" to it },
            "version" to version,
        )
    return "$ISSUES_NEW?" +
        fields.joinToString("&") { (key, value) -> "$key=${URLEncoder.encode(value, "UTF-8")}" }
}
