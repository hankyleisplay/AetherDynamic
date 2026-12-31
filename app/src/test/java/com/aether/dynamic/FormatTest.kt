package com.aether.dynamic

import com.aether.dynamic.util.Format
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {

    @Test
    fun durationFormatsMinutesAndSeconds() {
        assertEquals("0:00", Format.duration(0))
        assertEquals("1:05", Format.duration(65_000))
        assertEquals("10:00", Format.duration(600_000))
        assertEquals("0:00", Format.duration(-5_000))
    }

    @Test
    fun durationWithHoursFormatsLongDurations() {
        assertEquals("1:05", Format.durationWithHours(65_000))
        assertEquals("1:01:05", Format.durationWithHours(3_665_000))
        assertEquals("0:00", Format.durationWithHours(-100))
    }

    @Test
    fun durationWithMillisFormatsMilliseconds() {
        assertEquals("00:00.000", Format.durationWithMillis(0))
        assertEquals("00:18.456", Format.durationWithMillis(18_456))
        assertEquals("01:05.070", Format.durationWithMillis(65_070))
        assertEquals("1:01:05.009", Format.durationWithMillis(3_665_009))
        assertEquals("00:00.000", Format.durationWithMillis(-250))
    }

    @Test
    fun remainingNegativeFormatsElapsedTrack() {
        assertEquals("-3:02", Format.remainingNegative(65_000, 247_000))
        assertEquals("-0:00", Format.remainingNegative(300_000, 247_000))
    }

    @Test
    fun relativeTimeFormatsChineseLabels() {
        val now = 1_000_000L
        assertEquals("剛剛", Format.relativeTime(now - 20_000L, now))
        assertEquals("3 分鐘前", Format.relativeTime(now - 180_000L, now))
        assertEquals("2 小時前", Format.relativeTime(now - 7_200_000L, now))
        assertEquals("1 天前", Format.relativeTime(now - 90_000_000L, now))
    }

    @Test
    fun relativeTimeFormatsEnglishLabels() {
        val now = 1_000_000L
        assertEquals("Just now", Format.relativeTime(now - 20_000L, now, isEnglish = true))
        assertEquals("3m ago", Format.relativeTime(now - 180_000L, now, isEnglish = true))
        assertEquals("2h ago", Format.relativeTime(now - 7_200_000L, now, isEnglish = true))
        assertEquals("1d ago", Format.relativeTime(now - 90_000_000L, now, isEnglish = true))
    }

    @Test
    fun remainingNeverNegative() {
        assertEquals(5_000L, Format.remaining(10_000, 5_000))
        assertEquals(0L, Format.remaining(5_000, 10_000))
    }

    @Test
    fun compareVersionHandlesTagPrefix() {
        assertTrue(Format.compareVersion("v0.2.0", "0.1.0") > 0)
        assertTrue(Format.compareVersion("v0.1.0", "0.1.0") == 0)
        assertTrue(Format.compareVersion("v0.1.0", "0.2.0") < 0)
        assertTrue(Format.compareVersion("v1.0", "0.9.9") > 0)
    }

    @Test
    fun sha256FromSumsFindsEntry() {
        val hash = "a".repeat(64)
        val sums = "$hash  AetherDynamic-v0.1.0-release.apk\n" +
            "${"b".repeat(64)}  other.apk\n"
        assertEquals(
            hash,
            Format.sha256FromSums(sums, "AetherDynamic-v0.1.0-release.apk"),
        )
        assertNull(Format.sha256FromSums(sums, "missing.apk"))
    }
}
