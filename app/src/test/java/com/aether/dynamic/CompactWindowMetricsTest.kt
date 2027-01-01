package com.aether.dynamic

import com.aether.dynamic.island.AnimationStyle
import com.aether.dynamic.island.CompactWidthTier
import com.aether.dynamic.island.CompactWindowMetrics
import com.aether.dynamic.island.islandMorphSpringSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactWindowMetricsTest {

    @Test
    fun s25FeCenterIdleLeavesBothEdgesWideOpen() {
        val screenWidthDp = 384
        val spec = CompactWindowMetrics.compute(
            screenWidthDp = screenWidthDp,
            tier = CompactWidthTier.IDLE_MINIMAL,
            alignment = 1,
            horizontalOffsetDp = 0,
            hasSecondary = false,
            scale = 1.0f,
            pillHeightDp = 34,
            hasCenterCutout = true,
            cutoutWidthDp = 24,
        )
        val freeLeft = (screenWidthDp - spec.windowWidthDp) / 2f + spec.windowOffsetXDp
        val freeRight = (screenWidthDp - spec.windowWidthDp) / 2f - spec.windowOffsetXDp
        assertTrue("Expected >= 100dp free on left, got $freeLeft", freeLeft >= 100f)
        assertTrue("Expected >= 100dp free on right, got $freeRight", freeRight >= 100f)
    }

    @Test
    fun s25FeCenterStandardActiveLeavesBothEdgesClear() {
        val screenWidthDp = 384
        val spec = CompactWindowMetrics.compute(
            screenWidthDp = screenWidthDp,
            tier = CompactWidthTier.STANDARD,
            alignment = 1,
            horizontalOffsetDp = 0,
            hasSecondary = false,
            scale = 1.0f,
            pillHeightDp = 34,
            hasCenterCutout = true,
            cutoutWidthDp = 24,
        )
        val freeLeft = (screenWidthDp - spec.windowWidthDp) / 2f + spec.windowOffsetXDp
        val freeRight = (screenWidthDp - spec.windowWidthDp) / 2f - spec.windowOffsetXDp
        assertTrue("Expected >= 72dp free on left, got $freeLeft", freeLeft >= 72f)
        assertTrue("Expected >= 72dp free on right, got $freeRight", freeRight >= 72f)
    }

    @Test
    fun s25FeSplitModeLeavesControlCenterAndNowBarFreeAndKeepsPrimaryCentered() {
        val screenWidthDp = 384
        val spec = CompactWindowMetrics.compute(
            screenWidthDp = screenWidthDp,
            tier = CompactWidthTier.STANDARD,
            alignment = 1,
            horizontalOffsetDp = 0,
            hasSecondary = true,
            scale = 1.0f,
            pillHeightDp = 34,
            hasCenterCutout = true,
            cutoutWidthDp = 24,
        )
        val windowLeft = screenWidthDp / 2f + spec.windowOffsetXDp - spec.windowWidthDp / 2f
        val windowRight = screenWidthDp / 2f + spec.windowOffsetXDp + spec.windowWidthDp / 2f
        val freeLeft = windowLeft
        val freeRight = screenWidthDp - windowRight
        assertTrue("Expected >= 100dp free on left, got $freeLeft", freeLeft >= 100f)
        assertTrue("Expected >= 68dp free on right, got $freeRight", freeRight >= 68f)

        val primaryCenterOnScreen = windowLeft + (spec.windowWidthDp - spec.secondaryReserveDp) / 2f
        assertTrue(
            "Primary center drifted: $primaryCenterOnScreen vs ${screenWidthDp / 2f}",
            kotlin.math.abs(primaryCenterOnScreen - screenWidthDp / 2f) <= 1.0f,
        )

        val shifted = CompactWindowMetrics.compute(
            screenWidthDp = screenWidthDp,
            tier = CompactWidthTier.STANDARD,
            alignment = 1,
            horizontalOffsetDp = 2,
            hasSecondary = true,
            scale = 1.0f,
            pillHeightDp = 34,
            hasCenterCutout = true,
            cutoutWidthDp = 24,
        )
        val shiftedWindowLeft = screenWidthDp / 2f + shifted.windowOffsetXDp - shifted.windowWidthDp / 2f
        val shiftedCenter = shiftedWindowLeft + (shifted.windowWidthDp - shifted.secondaryReserveDp) / 2f
        assertTrue(
            "Shifted primary center drifted: $shiftedCenter vs ${screenWidthDp / 2f + 2f}",
            kotlin.math.abs(shiftedCenter - (screenWidthDp / 2f + 2f)) <= 1.0f,
        )
    }

    @Test
    fun leftAndRightAlignedWindowsKeepOppositeEdgeClear() {
        val screenWidthDp = 384
        val leftSpec = CompactWindowMetrics.compute(
            screenWidthDp = screenWidthDp,
            tier = CompactWidthTier.STANDARD,
            alignment = 0,
            horizontalOffsetDp = 4,
            hasSecondary = false,
            scale = 1.0f,
            pillHeightDp = 34,
            hasCenterCutout = false,
            cutoutWidthDp = 0,
        )
        val leftEnd = leftSpec.windowOffsetXDp + leftSpec.windowWidthDp
        assertTrue("Left-aligned window encroaches right edge: $leftEnd", screenWidthDp - leftEnd >= 120)

        val rightSpec = CompactWindowMetrics.compute(
            screenWidthDp = screenWidthDp,
            tier = CompactWidthTier.STANDARD,
            alignment = 2,
            horizontalOffsetDp = -4,
            hasSecondary = true,
            scale = 1.0f,
            pillHeightDp = 34,
            hasCenterCutout = false,
            cutoutWidthDp = 0,
        )
        val rightStart = screenWidthDp - rightSpec.windowOffsetXDp - rightSpec.windowWidthDp
        assertTrue("Right-aligned window encroaches left edge: $rightStart", rightStart >= 110)
        assertEquals(6, rightSpec.sidePadDp)
    }

    @Test
    fun collapseMorphSpringPreventsUndershootClipping() {
        AnimationStyle.entries.forEach { style ->
            val collapse = islandMorphSpringSpec<Float>(style, expanding = false)
            assertTrue(
                "Collapse dampingRatio for $style must be >= 0.80f to avoid clipping undershoot, got ${collapse.dampingRatio}",
                collapse.dampingRatio >= 0.80f,
            )
        }
    }
}
