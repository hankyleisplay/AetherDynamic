package com.aether.dynamic

import com.aether.dynamic.island.AnimationStyle
import com.aether.dynamic.island.IslandMotionEngine
import com.aether.dynamic.island.IslandMotionTransitionKind
import com.aether.dynamic.island.IslandPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandMotionEngineTest {

    @Test fun asymmetricSpringParamsScaleWithRefreshRate() {
        for (style in AnimationStyle.entries) {
            val expand = IslandMotionEngine.springParams(style, IslandMotionTransitionKind.EXPAND, stiffnessScale = 1f)
            val collapse = IslandMotionEngine.springParams(style, IslandMotionTransitionKind.COLLAPSE, stiffnessScale = 1f)
            assertTrue("Collapse damping should be tighter than expand for $style", collapse.dampingRatio > expand.dampingRatio)

            val highHz = IslandMotionEngine.springParams(style, IslandMotionTransitionKind.EXPAND, stiffnessScale = 1.2f)
            assertTrue("Higher refresh scale should increase stiffness", highHz.stiffness > expand.stiffness)
        }
    }

    @Test fun phaseTransitionTrackerHandlesRapidInterruptionsAndStaleTokens() {
        val tracker = IslandMotionEngine.PhaseTransitionTracker(IslandPhase.COMPACT)
        assertEquals(IslandPhase.COMPACT, tracker.observedPhase)

        val t1 = tracker.requestTarget(IslandPhase.EXPANDED, reduceMotion = false)
        assertEquals(IslandPhase.TRANSITIONING, tracker.observedPhase)
        assertTrue(tracker.isInFlight)

        // Rapid retarget mid-flight before t1 completes
        val t2 = tracker.requestTarget(IslandPhase.DUAL_ACTIVITY, reduceMotion = false)
        assertTrue(t2 > t1)
        assertEquals(IslandPhase.TRANSITIONING, tracker.observedPhase)

        // Stale completion token must be ignored
        assertFalse(tracker.complete(t1))
        assertTrue(tracker.isInFlight)
        assertEquals(IslandPhase.DUAL_ACTIVITY, tracker.targetPhase)

        // Current token settles cleanly
        assertTrue(tracker.complete(t2))
        assertFalse(tracker.isInFlight)
        assertEquals(IslandPhase.DUAL_ACTIVITY, tracker.observedPhase)
    }

    @Test fun phaseTransitionTrackerReduceMotionSettlesImmediately() {
        val tracker = IslandMotionEngine.PhaseTransitionTracker(IslandPhase.IDLE)
        tracker.requestTarget(IslandPhase.EXPANDED, reduceMotion = true)
        assertFalse(tracker.isInFlight)
        assertEquals(IslandPhase.EXPANDED, tracker.observedPhase)
    }
}
