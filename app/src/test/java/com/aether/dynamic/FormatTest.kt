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
