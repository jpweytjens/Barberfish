package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.log.LogServer
import com.jpweytjens.barberfish.log.downloadBaseName
import com.jpweytjens.barberfish.log.newToken
import java.net.HttpURLConnection
import java.net.Socket
import java.net.URL
import java.time.LocalDate
import java.util.zip.ZipInputStream
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The log served to a phone: a page, the log as text, the log as a zip, nothing else. */
class LogServerTest {
    private val base = "barberfish-log-K3-4.0-2026-12-08"
    private lateinit var server: LogServer

    @Before
    fun start() {
        server = LogServer("127.0.0.1", 0, "abc123", { "a\nb\n".toByteArray() }, { base })
        server.start()
    }

    @After fun stop() = server.stop()

    private fun get(path: String): HttpURLConnection =
        URL("http://127.0.0.1:${server.listeningPort}$path").openConnection() as HttpURLConnection

    /** Sends [path] as written, without the client normalising `..` away. */
    private fun rawStatus(path: String): Int =
        Socket("127.0.0.1", server.listeningPort).use { s ->
            s.getOutputStream().write("GET $path HTTP/1.1\r\nHost: x\r\n\r\n".toByteArray())
            s.getInputStream().bufferedReader().readLine().split(" ")[1].toInt()
        }

    @Test
    fun page_links_log_and_zip() {
        val c = get("/abc123")
        assertEquals(200, c.responseCode)
        val body = c.inputStream.readBytes().decodeToString()
        assertTrue(body.contains("href=\"/abc123/log\""))
        assertTrue(body.contains("href=\"/abc123/zip\""))
    }

    @Test
    fun log_is_plain_text_with_name() {
        val c = get("/abc123/log")
        assertEquals(200, c.responseCode)
        assertTrue(c.contentType.startsWith("text/plain"))
        assertEquals("a\nb\n", c.inputStream.readBytes().decodeToString())
        assertTrue(c.getHeaderField("Content-Disposition").contains("$base.log"))
    }

    @Test
    fun zip_holds_one_named_entry() {
        val c = get("/abc123/zip")
        assertEquals(200, c.responseCode)
        assertTrue(c.getHeaderField("Content-Disposition").contains("$base.zip"))
        ZipInputStream(c.inputStream).use { zip ->
            val entry = zip.nextEntry
            assertEquals("$base.log", entry?.name)
            assertEquals("a\nb\n", zip.readBytes().decodeToString())
            assertEquals(null, zip.nextEntry)
        }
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
            )) assertEquals(path, 404, rawStatus(path))
    }

    @Test
    fun download_name_is_descriptive() =
        assertEquals(base, downloadBaseName("K3", "4.0", LocalDate.of(2026, 12, 8)))

    @Test
    fun token_is_six_lowercase_alphanumerics() =
        repeat(100) { assertTrue(newToken().matches(Regex("[a-z0-9]{6}"))) }
}
