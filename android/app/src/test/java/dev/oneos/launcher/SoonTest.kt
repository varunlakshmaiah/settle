package dev.oneos.launcher

import dev.oneos.launcher.domain.Soon
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

/** R-1: a time that is not today still has its hour, and says which day. */
class SoonTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(d: Int, h: Int, m: Int) = LocalDateTime.of(2026, 11, d, h, m)
    private fun of(time: LocalDateTime, now: LocalDateTime) = Soon.of(time.atZone(zone).toInstant().toEpochMilli(), now, zone)

    @Test fun `tomorrow is said once midnight is between`() {
        assertEquals(Soon.Tomorrow, of(at(12, 6, 30), at(11, 22, 30)))
        assertEquals(Soon.Tomorrow, of(at(12, 0, 30), at(11, 23, 0)))
        assertEquals(Soon.Today, of(at(12, 6, 30), at(12, 0, 5)))
        assertEquals(Soon.Other, of(at(10, 6, 30), at(11, 0, 5)))
        assertEquals(Soon.Other, of(at(14, 6, 30), at(11, 0, 5)))
    }
}
