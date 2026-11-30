package bot.honoka.app.util

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrenchTimeTest {
    @Test
    fun todayYesterdayAndOlder() {
        val zone = ZoneId.of("Europe/Paris")
        val now = ZonedDateTime.of(2026, 11, 30, 18, 0, 0, 0, zone).toInstant().toEpochMilli()
        val morning = ZonedDateTime.of(2026, 11, 30, 9, 5, 0, 0, zone).toInstant().toEpochMilli()
        val yesterday = ZonedDateTime.of(2026, 11, 29, 21, 0, 0, 0, zone).toInstant().toEpochMilli()
        val older = ZonedDateTime.of(2026, 3, 1, 8, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("Aujourd’hui · 09:05", FrenchTime.format(morning, now, zone))
        assertEquals("Hier · 21:00", FrenchTime.format(yesterday, now, zone))
        val formatted = FrenchTime.format(older, now, zone)
        assertTrue(formatted.contains("2026"))
        assertTrue(!formatted.contains("Aujourd"))
    }
}
