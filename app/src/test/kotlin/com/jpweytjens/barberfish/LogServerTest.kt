package com.jpweytjens.barberfish

import android.util.Log
import com.jpweytjens.barberfish.log.KAROO_OPTIONS
import com.jpweytjens.barberfish.log.LogServer
import com.jpweytjens.barberfish.log.START_RECORD_PREFIX
import com.jpweytjens.barberfish.log.Versions
import com.jpweytjens.barberfish.log.bugReportUrl
import com.jpweytjens.barberfish.log.downloadBaseName
import com.jpweytjens.barberfish.log.exportPage
import com.jpweytjens.barberfish.log.logfmtRecord
import com.jpweytjens.barberfish.log.newToken
import com.jpweytjens.barberfish.log.summarize
import java.io.File
import java.net.HttpURLConnection
import java.net.Socket
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The log served to a phone: a summary page, the log to view, the log to download, nothing else.
 */
class LogServerTest {
    private val base = "barberfish-log-K3-4.0-2026-12-08"
    private val log =
        logfmtRecord(
            Instant.parse("2026-12-08T11:59:00Z"),
            Log.INFO,
            "app",
            7,
            Versions("4.0", 14, "stable", "1.671.2582", "12", "4.220.0", "+01:00").startMessage(),
            null,
        ) +
            "\n" +
            logfmtRecord(
                Instant.parse("2026-12-08T12:00:00Z"),
                Log.WARN,
                "grademap",
                7,
                "<script>alert(1)</script> & more",
                null,
            ) +
            "\n"
    private lateinit var server: LogServer

    @Before
    fun start() {
        server =
            LogServer(
                "127.0.0.1",
                0,
                "abc123",
                { log.toByteArray() },
                { base },
                { "K3" },
                logo = byteArrayOf(1, 2, 3),
            )
        server.start()
    }

    @After fun stop() = server.stop()

    private fun get(path: String): HttpURLConnection =
        URL("http://127.0.0.1:${server.listeningPort}$path").openConnection() as HttpURLConnection

    private fun body(c: HttpURLConnection) = c.inputStream.readBytes().decodeToString()

    /** Sends [path] as written, without the client normalising `..` away. */
    private fun rawStatus(path: String): Int =
        Socket("127.0.0.1", server.listeningPort).use { s ->
            s.getOutputStream().write("GET $path HTTP/1.1\r\nHost: x\r\n\r\n".toByteArray())
            s.getInputStream().bufferedReader().readLine().split(" ")[1].toInt()
        }

    @Test
    fun page_links_view_and_download() {
        val c = get("/abc123")
        assertEquals(200, c.responseCode)
        assertTrue(c.contentType.startsWith("text/html"))
        val page = body(c)
        assertTrue(page.contains("href=\"/abc123/log\""))
        assertTrue(page.contains("href=\"/abc123/download\""))
    }

    @Test
    fun page_is_the_log_export_with_the_logo() {
        val page = body(get("/abc123"))
        assertTrue(page.contains("<title>Barberfish log export</title>"))
        assertTrue(page.contains("src=\"data:image/png;base64,AQID\""))
        assertTrue(
            page.contains(
                "<link rel=\"icon\" type=\"image/png\" href=\"data:image/png;base64,AQID\">"
            )
        )
    }

    @Test
    fun bug_report_prefills_karoo_and_version() {
        assertEquals(
            "https://github.com/jpweytjens/Barberfish/issues/new" +
                "?template=bug_report.yml&karoo=Karoo+3&version=4.1-beta2",
            bugReportUrl("K3", "4.1-beta2"),
        )
        assertEquals(
            "https://github.com/jpweytjens/Barberfish/issues/new" +
                "?template=bug_report.yml&version=4.0",
            bugReportUrl("unknown", "4.0"),
        )
    }

    @Test
    fun bug_report_fields_match_the_issue_template() {
        // The template is the authority; Gradle runs unit tests from the app module.
        val template = File("../.github/ISSUE_TEMPLATE/bug_report.yml").readText()
        assertTrue(template.contains("id: karoo"))
        assertTrue(template.contains("id: version"))
        KAROO_OPTIONS.values.forEach { assertTrue(it, template.contains("- $it\n")) }
    }

    @Test
    fun page_links_a_bug_report_and_says_to_attach_the_log() {
        val page = body(get("/abc123"))
        assertTrue(page.contains("href=\"https://github.com/jpweytjens/Barberfish/issues/new?"))
        assertTrue(page.contains("attach the log"))
        assertTrue(page.contains("issues are public"))
        assertTrue(page.contains("target=\"_blank\" rel=\"noopener\""))
    }

    @Test
    fun page_shows_an_update_within_the_log() {
        val old = Versions("4.0", 14, "stable", "1.670.2500", "12", "4.219.0", "+01:00")
        val new = old.copy(barberfish = "4.1", build = 15, karooSoftware = "1.671.2582")
        val log =
            listOf(old, new)
                .mapIndexed { i, v ->
                    logfmtRecord(
                        Instant.parse("2026-12-08T12:00:00Z").plusSeconds(60L * i),
                        Log.INFO,
                        "app",
                        i,
                        v.startMessage(),
                        null,
                    ) + "\n"
                }
                .joinToString("")
        val page = exportPage(summarize(log.toByteArray()), 0, "K3", "abc123", null)
        assertTrue(page.contains("<dd>4.0 (14) stable → 4.1 (15) stable</dd>"))
        assertTrue(page.contains("<dd>K3, software 1.670.2500 → 1.671.2582</dd>"))
        assertTrue(page.contains("<dt>Android</dt><dd>12</dd>"))
    }

    @Test
    fun page_reads_versions_then_log_then_report() {
        val page = body(get("/abc123"))
        assertTrue(page.contains("<dt>Karoo</dt><dd>K3, software 1.671.2582</dd>"))
        assertTrue(page.contains("<dt>Barberfish</dt><dd>4.0 (14) stable</dd>"))
        assertTrue(page.contains(">Download log</a>") && page.contains(">View log</a>"))
        val order =
            listOf(
                "<h2>Versions",
                "<h2>Log",
                ">Download log<",
                "<h2>Report a bug",
                "<h2>By component",
            )
        assertEquals(order, order.sortedBy { page.indexOf(it) })
        assertTrue(order.all { page.indexOf(it) >= 0 })
    }

    @Test
    fun page_summarises_the_log() {
        val page = body(get("/abc123"))
        assertTrue(page.contains("K3"))
        // 12:00Z in the start record's +01:00.
        assertTrue(page.contains("2026-12-08 13:00"))
        assertTrue(page.contains("grademap"))
    }

    @Test
    fun page_shows_times_in_the_start_records_offset() {
        val v = Versions("4.0", 14, "stable", "1.671.2582", "12", "4.220.0", "+01:00")
        val at = Instant.parse("2026-12-09T06:41:07Z")
        val log = logfmtRecord(at, Log.INFO, "app", 1, v.startMessage(), null) + "\n"
        val page = exportPage(summarize(log.toByteArray()), 0, "K3", "abc123", null)
        assertTrue(page.contains("<dt>From</dt><dd>2026-12-09 07:41</dd>"))
    }

    @Test
    fun page_shows_utc_without_an_offset() {
        val older = START_RECORD_PREFIX + "barberfish=4.0 build=14 channel=stable"
        val at = Instant.parse("2026-12-09T06:41:07Z")
        val log = logfmtRecord(at, Log.INFO, "app", 1, older, null) + "\n"
        val page = exportPage(summarize(log.toByteArray()), 0, "K3", "abc123", null)
        assertTrue(page.contains("<dt>From</dt><dd>2026-12-09 06:41 UTC</dd>"))
    }

    @Test
    fun page_escapes_log_text() {
        val page = body(get("/abc123"))
        assertFalse(page.contains("<script>"))
        assertTrue(page.contains("&lt;script&gt;alert(1)&lt;/script&gt; &amp; more"))
    }

    @Test
    fun log_is_shown_as_plain_text() {
        val c = get("/abc123/log")
        assertEquals(200, c.responseCode)
        assertTrue(c.contentType.startsWith("text/plain"))
        assertEquals(log, body(c))
        assertTrue(c.getHeaderField("Content-Disposition").startsWith("inline"))
    }

    @Test
    fun download_is_an_attachment_with_a_descriptive_name() {
        val c = get("/abc123/download")
        assertEquals(200, c.responseCode)
        assertEquals(log, body(c))
        assertEquals(
            "attachment; filename=\"$base.log\"",
            c.getHeaderField("Content-Disposition"),
        )
    }

    @Test
    fun wrong_paths_are_404() {
        for (path in
            listOf(
                "/",
                "/abc124",
                "/abc124/log",
                "/abc123/../abc123/log",
                "/abc123/other",
                "/abc123/zip",
            )) assertEquals(path, 404, rawStatus(path))
    }

    @Test
    fun download_name_is_descriptive() =
        assertEquals(base, downloadBaseName("K3", "4.0", LocalDate.of(2026, 12, 8)))

    @Test
    fun token_is_six_lowercase_alphanumerics() =
        repeat(100) { assertTrue(newToken().matches(Regex("[a-z0-9]{6}"))) }
}
