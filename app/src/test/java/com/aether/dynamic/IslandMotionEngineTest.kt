package com.aether.dynamic

import com.aether.dynamic.island.AnimationStyle
import com.aether.dynamic.island.IslandItem
import com.aether.dynamic.island.IslandMotionEngine
import com.aether.dynamic.island.IslandMotionTransitionKind
import com.aether.dynamic.island.IslandPhase
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.island.MotionTuningOverrides
import com.aether.dynamic.island.islandMorphSpringSpec
import com.aether.dynamic.island.islandSpringSpec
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

    @Test fun tuningOverridesScaleAndClampSafely() {
        val base = IslandMotionEngine.springParams(AnimationStyle.FLUID_SPRING, IslandMotionTransitionKind.EXPAND)
        val softer = IslandMotionEngine.springParams(
            AnimationStyle.FLUID_SPRING,
            IslandMotionTransitionKind.EXPAND,
            tuning = MotionTuningOverrides(dampingMultiplier = 0.8f, stiffnessMultiplier = 1.2f),
        )
        assertTrue(softer.dampingRatio < base.dampingRatio)
        assertTrue(softer.stiffness > base.stiffness)

        val clamped = MotionTuningOverrides(dampingMultiplier = 99f, stiffnessMultiplier = Float.NaN).clamped()
        assertEquals(1.35f, clamped.dampingMultiplier, 0.001f)
        assertEquals(1.0f, clamped.stiffnessMultiplier, 0.001f)

        val extremes = IslandMotionEngine.springParams(
            AnimationStyle.SNAPPY,
            IslandMotionTransitionKind.COLLAPSE,
            tuning = MotionTuningOverrides(dampingMultiplier = 5f, stiffnessMultiplier = 5f),
        )
        assertTrue(extremes.dampingRatio in 0.45f..1.0f)
        assertTrue(extremes.stiffness in 120f..1200f)
    }

    @Test fun legacySpringHelpersDelegateToMotionEngine() {
        for (style in AnimationStyle.entries) {
            val morphCollapse = islandMorphSpringSpec<Float>(style, expanding = false)
            val engineCollapse = IslandMotionEngine.springParams(style, IslandMotionTransitionKind.COLLAPSE)
            assertEquals(engineCollapse.dampingRatio, morphCollapse.dampingRatio, 0.0001f)
            assertEquals(engineCollapse.stiffness, morphCollapse.stiffness, 0.01f)

            val morphExpand = islandMorphSpringSpec<Float>(style, expanding = true)
            val engineExpand = IslandMotionEngine.springParams(style, IslandMotionTransitionKind.EXPAND)
            assertEquals(engineExpand.dampingRatio, morphExpand.dampingRatio, 0.0001f)
            assertEquals(engineExpand.stiffness, morphExpand.stiffness, 0.01f)

            val general = islandSpringSpec<Float>(style)
            val engineMorph = IslandMotionEngine.springParams(style, IslandMotionTransitionKind.ACTIVITY_MORPH)
            assertEquals(engineMorph.dampingRatio, general.dampingRatio, 0.0001f)
            assertEquals(engineMorph.stiffness, general.stiffness, 0.01f)
        }
    }

    @Test fun phaseTransitionTrackerHandlesRapidInterruptionsAndStaleTokens() {
        val tracker = IslandMotionEngine.PhaseTransitionTracker(IslandPhase.COMPACT)
        assertEquals(IslandPhase.COMPACT, tracker.observedPhase)
        assertEquals(0, tracker.transitionCount)

        val t1 = tracker.requestTarget(IslandPhase.EXPANDED, reduceMotion = false)
        assertEquals(IslandPhase.TRANSITIONING, tracker.observedPhase)
        assertTrue(tracker.isInFlight)
        assertEquals(1, tracker.transitionCount)

        // Rapid reversal sequence mid-flight
        val t2 = tracker.requestTarget(IslandPhase.COMPACT, reduceMotion = false)
        val t3 = tracker.requestTarget(IslandPhase.DUAL_ACTIVITY, reduceMotion = false)
        val t4 = tracker.requestTarget(IslandPhase.EXPANDED, reduceMotion = false)
        assertTrue(t4 > t3 && t3 > t2 && t2 > t1)
        assertEquals(IslandPhase.TRANSITIONING, tracker.observedPhase)
        assertEquals(4, tracker.transitionCount)

        // Stale completion tokens must all be ignored
        assertFalse(tracker.complete(t1))
        assertFalse(tracker.complete(t2))
        assertFalse(tracker.complete(t3))
        assertTrue(tracker.isInFlight)
        assertEquals(IslandPhase.EXPANDED, tracker.targetPhase)

        // Current token settles cleanly
        assertTrue(tracker.complete(t4))
        assertFalse(tracker.isInFlight)
        assertEquals(IslandPhase.EXPANDED, tracker.observedPhase)
    }

    @Test fun phaseTransitionTrackerReduceMotionSettlesImmediately() {
        val tracker = IslandMotionEngine.PhaseTransitionTracker(IslandPhase.IDLE)
        tracker.requestTarget(IslandPhase.EXPANDED, reduceMotion = true)
        assertFalse(tracker.isInFlight)
        assertEquals(IslandPhase.EXPANDED, tracker.observedPhase)
        assertEquals(0L, IslandMotionEngine.estimatedSettleMs(AnimationStyle.FLUID_SPRING, IslandMotionTransitionKind.EXPAND, reduceMotion = true))
        assertTrue(IslandMotionEngine.estimatedSettleMs(AnimationStyle.FLUID_SPRING, IslandMotionTransitionKind.EXPAND, reduceMotion = false) > 0L)
    }

    @Test fun targetPhaseForMapsAllStates() {
        val idle = IslandItem.IdleItem
        val media = IslandItem.MusicItem(MediaState(packageName = "com.music", title = "Song"))
        assertEquals(IslandPhase.HIDDEN, IslandMotionEngine.targetPhaseFor(expanded = true, primary = media, hasSecondary = true, hidden = true))
        assertEquals(IslandPhase.EXPANDED, IslandMotionEngine.targetPhaseFor(expanded = true, primary = media, hasSecondary = true))
        assertEquals(IslandPhase.DUAL_ACTIVITY, IslandMotionEngine.targetPhaseFor(expanded = false, primary = media, hasSecondary = true))
        assertEquals(IslandPhase.IDLE, IslandMotionEngine.targetPhaseFor(expanded = false, primary = idle, hasSecondary = false))
        assertEquals(IslandPhase.COMPACT, IslandMotionEngine.targetPhaseFor(expanded = false, primary = media, hasSecondary = false))
    }
}
