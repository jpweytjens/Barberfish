package com.jpweytjens.barberfish

import android.util.Log
import com.jpweytjens.barberfish.log.Versions
import com.jpweytjens.barberfish.log.exportPage
import com.jpweytjens.barberfish.log.logfmtRecord
import com.jpweytjens.barberfish.log.summarize
import java.io.File
import java.time.Instant
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Writes the log export page, as a phone sees it after scanning the code, from a made-up log, for
 * the debug log docs. Runs only when EXPORT_PAGE_OUT names the file to write;
 * scripts/render_export_page.sh sets it and screenshots the result.
 */
class ExportPageRenderTest {
    private fun record(at: String, level: Int, component: String, message: String) =
        logfmtRecord(Instant.parse(at), level, component, 1, message, null) + "\n"

    @Test
    fun writes_the_export_page() {
        val out = System.getenv("EXPORT_PAGE_OUT")
        assumeTrue("EXPORT_PAGE_OUT names the file to write", out != null)
        val versions = Versions("4.0", 14, "stable", "1.671.2582", "12", "4.220.0", "+01:00")
        val log =
            record("2026-12-08T08:02:00Z", Log.INFO, "app", versions.startMessage()) +
                record("2026-12-08T08:02:05Z", Log.INFO, "hud", "3 columns, profile On") +
                record("2026-12-08T08:40:12Z", Log.INFO, "grademap", "route loaded, 84 km") +
                record("2026-12-08T09:15:31Z", Log.WARN, "grademap", "road match failed, 1 leg") +
                record("2026-12-08T10:48:09Z", Log.INFO, "eta", "destination reached")
        val logo = File("src/stable/res/drawable-xxhdpi/ic_logo_bar.png").takeIf { it.exists() }
        val bytes = log.toByteArray()
        val page =
            exportPage(summarize(bytes), bytes.size.toLong(), "K3", "abc123", logo?.readBytes())
        File(out ?: return).writeText(page)
    }
}
