package com.jpweytjens.barberfish

import com.jpweytjens.barberfish.datatype.ETAField
import com.jpweytjens.barberfish.datatype.ETAFieldConfig
import com.jpweytjens.barberfish.datatype.ETAKind
import com.jpweytjens.barberfish.datatype.shared.Rider
import com.jpweytjens.barberfish.extension.ETAConfig
import com.jpweytjens.barberfish.extension.TimeFormat
import com.jpweytjens.barberfish.extension.ZoneConfig
import fi.nikosavola.karooext.testing.FakeKarooSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class ETAPreviewTest {
    @Test
    fun arrival_preview_counts_from_the_preview_clock_not_the_device() {
        // 8:00 plus 27'45", 1h23'45" and 10h23'45".
        assertEquals(
            listOf("8:27", "9:23", "18:23"),
            ETAField(ETAKind.TIME_OF_ARRIVAL)
                .samples(
                    ETAFieldConfig(ETAConfig(), TimeFormat.entries.first()),
                    Rider(FakeKarooSystem.metricProfile(), ZoneConfig()),
                )
                .map {
                    it.primary
                },
        )
    }
}
