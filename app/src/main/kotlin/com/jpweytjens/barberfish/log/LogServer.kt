package com.jpweytjens.barberfish.log

import fi.iki.elonen.NanoHTTPD
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.security.SecureRandom
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private const val FIRST_PORT = 8080
private const val LAST_PORT = 8089
private const val TOKEN_LENGTH = 6
private const val TOKEN_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789"

/** The download's name without extension: device, version and date, for the issue it lands in. */
fun downloadBaseName(model: String, version: String, date: LocalDate): String =
    "barberfish-log-$model-$version-$date"

/** The secret path segment that keeps the log from anyone who merely shares the network. */
fun newToken(random: SecureRandom = SecureRandom()): String =
    (1..TOKEN_LENGTH).map { TOKEN_ALPHABET[random.nextInt(TOKEN_ALPHABET.length)] }.joinToString("")

/**
 * Serves the debug log to a phone on the same network, under `/<token>`: a page linking the two
 * downloads, the log as text at `/<token>/log`, and as a zip at `/<token>/zip`. Every other request
 * is 404. [log] and [baseName] are read per request, so a download is the log as it is then.
 */
class LogServer(
    host: String,
    port: Int,
    val token: String,
    private val log: () -> ByteArray,
    private val baseName: () -> String,
) : NanoHTTPD(host, port) {
    override fun serve(session: IHTTPSession): Response =
        when {
            session.method != Method.GET -> notFound()
            session.uri == "/$token" -> page()
            session.uri == "/$token/log" -> text()
            session.uri == "/$token/zip" -> zip()
            else -> notFound()
        }

    private fun page(): Response =
        newFixedLengthResponse(
            Response.Status.OK,
            "text/html; charset=utf-8",
            """
            <!DOCTYPE html>
            <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Barberfish debug log</title></head>
            <body style="font-family: sans-serif; font-size: 1.2em; line-height: 2">
            <h1>Barberfish debug log</h1>
            <p><a href="/$token/log">View the log</a></p>
            <p><a href="/$token/zip">Download as zip</a></p>
            </body></html>
            """
                .trimIndent(),
        )

    private fun text(): Response {
        val bytes = log()
        return newFixedLengthResponse(
                Response.Status.OK,
                "text/plain; charset=utf-8",
                bytes.inputStream(),
                bytes.size.toLong(),
            )
            .apply { addHeader("Content-Disposition", "inline; filename=\"${baseName()}.log\"") }
    }

    private fun zip(): Response {
        val name = baseName()
        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            zip.putNextEntry(ZipEntry("$name.log"))
            zip.write(log())
            zip.closeEntry()
        }
        val bytes = buffer.toByteArray()
        return newFixedLengthResponse(
                Response.Status.OK,
                "application/zip",
                bytes.inputStream(),
                bytes.size.toLong(),
            )
            .apply { addHeader("Content-Disposition", "attachment; filename=\"$name.zip\"") }
    }

    private fun notFound(): Response =
        newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
}

/** Starts a [LogServer] on the first free port from 8080 to 8089, or returns null if none is. */
fun startLogServer(
    host: String,
    token: String,
    log: () -> ByteArray,
    baseName: () -> String,
): LogServer? =
    (FIRST_PORT..LAST_PORT).firstNotNullOfOrNull { port ->
        val server = LogServer(host, port, token, log, baseName)
        try {
            server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, true)
            server
        } catch (_: IOException) {
            null
        }
    }
