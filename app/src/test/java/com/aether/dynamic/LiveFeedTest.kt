package com.aether.dynamic

import com.aether.dynamic.island.insertActivity
import com.aether.dynamic.island.progressOf
import org.junit.Assert.*
import org.junit.Test

class LiveFeedTest {
    @Test fun progressBounds() {
        assertNull(progressOf(2, 0))
        assertEquals(0, progressOf(-4, 10))
        assertEquals(100, progressOf(12, 10))
        assertEquals(50, progressOf(1000000000, 2000000000))
    }
    @Test fun updatesKeepOrderAndDoNotDuplicate() {
        val state = listOf("a" to 2, "b" to 3)
        val updated = insertActivity(state, "b" to 4) { it.first }
        assertEquals(listOf("a" to 2, "b" to 4), updated)
        assertEquals("c", insertActivity(updated, "c" to 1) { it.first }.first().first)
    }
}