package com.jpweytjens.barberfish.log

import fi.iki.elonen.NanoHTTPD
import java.io.IOException
import java.net.URLEncoder
import java.security.SecureRandom
import java.time.LocalDate

private const val FIRST_PORT = 8080
private const val LAST_PORT = 8089
private const val TOKEN_LENGTH = 6
private const val TOKEN_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"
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
            exportPage(summarize(bytes), bytes.size.toLong(), model(), token, logo),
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
