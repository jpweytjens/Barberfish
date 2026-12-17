package com.jpweytjens.barberfish

import android.util.Log
import com.jpweytjens.barberfish.log.LogComponent
import com.jpweytjens.barberfish.log.OTHER_COMPONENT
import com.jpweytjens.barberfish.log.logfmtRecord
import com.jpweytjens.barberfish.log.removeCoordinates
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** One log record per line, in logfmt, and the coordinate guard in front of it. */
class LogfmtTest {
    private val t = Instant.parse("2026-12-08T12:04:10.120Z")

    @Test
    fun envelope_order_and_bare_values() =
        assertEquals(
            "time=2026-12-08T12:04:10.120Z level=debug component=moving pid=4411 message=hello",
            logfmtRecord(t, Log.DEBUG, "moving", 4411, "hello", null),
        )

    @Test
    fun time_is_utc_with_a_zone_designator() =
        assertTrue(
            logfmtRecord(Instant.parse("2026-12-09T06:41:07.123Z"), Log.INFO, "app", 1, "m", null)
                .startsWith("time=2026-12-09T06:41:07.123Z ")
        )

    @Test
    fun spaces_quotes_backslashes_and_equals_are_quoted_and_escaped() =
        assertEquals(
            """time=2026-12-08T12:04:10.120Z level=warn component=app pid=1 message="a \"b\" c\\d e=f"""",
            logfmtRecord(t, Log.WARN, "app", 1, """a "b" c\d e=f""", null),
        )

    @Test
    fun newlines_and_tabs_stay_on_one_line() {
        val line = logfmtRecord(t, Log.INFO, "app", 1, "a\nb\tc", null)
        assertFalse(line.contains('\n'))
        assertTrue(line.endsWith("""message="a\nb\tc""""))
    }

    @Test
    fun empty_message_is_quoted() =
        assertTrue(logfmtRecord(t, Log.INFO, "app", 1, "", null).endsWith("""message="""""))

    @Test
    fun exception_is_one_escaped_value_after_message() {
        val line =
            logfmtRecord(
                t,
                Log.ERROR,
                "app",
                1,
                "boom",
                IllegalStateException("x").stackTraceToString(),
            )
        assertFalse(line.contains('\n'))
        assertTrue(
            line.contains("""message=boom exception="java.lang.IllegalStateException: x\n""")
        )
    }

    @Test
    fun levels_are_spelled_out() =
        assertEquals(
            listOf("verbose", "debug", "info", "warn", "error", "assert"),
            listOf(Log.VERBOSE, Log.DEBUG, Log.INFO, Log.WARN, Log.ERROR, Log.ASSERT).map {
                logfmtRecord(t, it, "app", 1, "m", null)
                    .substringAfter("level=")
                    .substringBefore(' ')
            },
        )

    @Test
    fun non_ascii_passes_through() =
        assertTrue(
            logfmtRecord(t, Log.INFO, "app", 1, "Molenberg 12%", null).contains("Molenberg 12%")
        )

    @Test
    fun coordinate_pairs_are_removed() {
        assertEquals("at [coordinates removed] now", removeCoordinates("at 50.84567,3.61234 now"))
        assertEquals("at [coordinates removed]", removeCoordinates("at 50.84567 3.61234"))
        assertEquals("at [coordinates removed]", removeCoordinates("at -50.84567, -3.61234"))
        assertEquals(
            "p=[coordinates removed]",
            removeCoordinates("p=LatLng(lat=50.84567, lng=3.61234)"),
        )
    }

    @Test
    fun ride_numbers_are_kept() {
        for (s in
            listOf(
                "speed=8.33 distance=1234.5",
                "grade 4.2, 5.1",
                "elapsed 3600.0 2843.0",
                "zoom=15.5 1.54",
                "progress 1234.56789 9876.54321",
            )) assertEquals(s, removeCoordinates(s))
    }

    @Test
    fun component_keys_are_unique() {
        assertEquals(
            LogComponent.entries.size,
            LogComponent.entries.map { it.key }.toSet().size,
        )
        assertTrue(LogComponent.entries.none { it.key == OTHER_COMPONENT })
    }
}
