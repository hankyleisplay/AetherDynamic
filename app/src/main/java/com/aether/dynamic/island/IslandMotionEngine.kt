package com.aether.dynamic.island

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/** Distinct physical motion curve categories for Dynamic Island Motion Engine 3.0. */
enum class IslandMotionTransitionKind {
    EXPAND,
    COLLAPSE,
    ACTIVITY_MORPH,
    DUAL_SPLIT,
    DUAL_MERGE,
    PRESS,
}

/** Pure JVM-testable spring physics parameters. */
data class IslandSpringParams(
    val dampingRatio: Float,
    val stiffness: Float,
)

/** Optional live multiplier overrides (used by Material Debug Lab). */
@Immutable
data class MotionTuningOverrides(
    val dampingMultiplier: Float = 1f,
    val stiffnessMultiplier: Float = 1f,
) {
    fun clamped(): MotionTuningOverrides = MotionTuningOverrides(
        dampingMultiplier = dampingMultiplier.takeIf { it.isFinite() }?.coerceIn(0.65f, 1.35f) ?: 1f,
        stiffnessMultiplier = stiffnessMultiplier.takeIf { it.isFinite() }?.coerceIn(0.65f, 1.50f) ?: 1f,
    )
}

/** CompositionLocal supplying optional real-time spring tuning overrides. */
val LocalIslandMotionTuning = staticCompositionLocalOf { MotionTuningOverrides() }

/**
 * Unified, interruptible Dynamic Island Motion Engine 3.0.
 * Consolidates all island spring curves, refresh-rate scaling, Reduce Motion handling,
 * Material Lab tuning overrides, and live `PhaseTransitionTracker` management.
 */
object IslandMotionEngine {

    fun springParams(
        style: AnimationStyle,
        kind: IslandMotionTransitionKind,
        stiffnessScale: Float = 1f,
        tuning: MotionTuningOverrides = MotionTuningOverrides(),
    ): IslandSpringParams {
        val s = stiffnessScale.takeIf { it.isFinite() }?.coerceIn(0.88f, 1.28f) ?: 1f
        val safeTuning = tuning.clamped()
        val base = when (kind) {
            IslandMotionTransitionKind.EXPAND -> when (style) {
                AnimationStyle.FLUID_SPRING -> IslandSpringParams(dampingRatio = 0.76f, stiffness = 365f * s)
                AnimationStyle.ELASTIC_JELLY -> IslandSpringParams(dampingRatio = 0.67f, stiffness = 310f * s)
                AnimationStyle.SNAPPY -> IslandSpringParams(dampingRatio = 0.88f, stiffness = 540f * s)
            }
            IslandMotionTransitionKind.COLLAPSE -> when (style) {
                AnimationStyle.FLUID_SPRING -> IslandSpringParams(dampingRatio = 0.90f, stiffness = 410f * s)
                AnimationStyle.ELASTIC_JELLY -> IslandSpringParams(dampingRatio = 0.83f, stiffness = 330f * s)
                AnimationStyle.SNAPPY -> IslandSpringParams(dampingRatio = 0.95f, stiffness = 590f * s)
            }
            IslandMotionTransitionKind.ACTIVITY_MORPH -> when (style) {
                AnimationStyle.FLUID_SPRING -> IslandSpringParams(dampingRatio = 0.78f, stiffness = 390f * s)
                AnimationStyle.ELASTIC_JELLY -> IslandSpringParams(dampingRatio = 0.68f, stiffness = 320f * s)
                AnimationStyle.SNAPPY -> IslandSpringParams(dampingRatio = 0.92f, stiffness = 560f * s)
            }
            IslandMotionTransitionKind.DUAL_SPLIT -> when (style) {
                AnimationStyle.FLUID_SPRING -> IslandSpringParams(dampingRatio = 0.70f, stiffness = 340f * s)
                AnimationStyle.ELASTIC_JELLY -> IslandSpringParams(dampingRatio = 0.62f, stiffness = 290f * s)
                AnimationStyle.SNAPPY -> IslandSpringParams(dampingRatio = 0.88f, stiffness = 520f * s)
            }
            IslandMotionTransitionKind.DUAL_MERGE -> when (style) {
                AnimationStyle.FLUID_SPRING -> IslandSpringParams(dampingRatio = 0.88f, stiffness = 420f * s)
                AnimationStyle.ELASTIC_JELLY -> IslandSpringParams(dampingRatio = 0.80f, stiffness = 340f * s)
                AnimationStyle.SNAPPY -> IslandSpringParams(dampingRatio = 0.94f, stiffness = 580f * s)
            }
            IslandMotionTransitionKind.PRESS -> IslandSpringParams(dampingRatio = 0.72f, stiffness = 610f * s)
        }
        return if (safeTuning.dampingMultiplier == 1f && safeTuning.stiffnessMultiplier == 1f) {
            base
        } else {
            IslandSpringParams(
                dampingRatio = (base.dampingRatio * safeTuning.dampingMultiplier).coerceIn(0.45f, 1.0f),
                stiffness = (base.stiffness * safeTuning.stiffnessMultiplier).coerceIn(120f, 1200f),
            )
        }
    }

    /** Returns a Compose `SpringSpec` directly driven by [springParams]. */
    fun <T> springSpec(
        style: AnimationStyle,
        kind: IslandMotionTransitionKind,
        stiffnessScale: Float = 1f,
        tuning: MotionTuningOverrides = MotionTuningOverrides(),
    ): SpringSpec<T> {
        val p = springParams(
            style = style,
            kind = kind,
            stiffnessScale = stiffnessScale,
            tuning = tuning,
        )
        return spring(dampingRatio = p.dampingRatio, stiffness = p.stiffness)
    }

    /** Returns a Compose `FiniteAnimationSpec` honoring `reduceMotion` (`snap()`), tuning, and refresh rate. */
    fun <T> animationSpec(
        style: AnimationStyle,
        kind: IslandMotionTransitionKind,
        stiffnessScale: Float = 1f,
        reduceMotion: Boolean = false,
        tuning: MotionTuningOverrides = MotionTuningOverrides(),
    ): FiniteAnimationSpec<T> {
        if (reduceMotion) return snap()
        return springSpec(
            style = style,
            kind = kind,
            stiffnessScale = stiffnessScale,
            tuning = tuning,
        )
    }

    /** Estimates spring settle duration for phase tracking without blocking mid-flight retargets. */
    fun estimatedSettleMs(
        style: AnimationStyle,
        kind: IslandMotionTransitionKind,
        reduceMotion: Boolean = false,
    ): Long {
        if (reduceMotion) return 0L
        val base = when (style) {
            AnimationStyle.SNAPPY -> 240L
            AnimationStyle.FLUID_SPRING -> 340L
            AnimationStyle.ELASTIC_JELLY -> 420L
        }
        return when (kind) {
            IslandMotionTransitionKind.PRESS -> 180L
            IslandMotionTransitionKind.COLLAPSE, IslandMotionTransitionKind.DUAL_MERGE -> (base * 0.88f).toLong()
            else -> base
        }
    }

    /** Maps current island display flags to the target [IslandPhase]. */
    fun targetPhaseFor(
        expanded: Boolean,
        primary: IslandItem,
        hasSecondary: Boolean,
        hidden: Boolean = false,
    ): IslandPhase = when {
        hidden -> IslandPhase.HIDDEN
        expanded -> IslandPhase.EXPANDED
        hasSecondary -> IslandPhase.DUAL_ACTIVITY
        primary is IslandItem.IdleItem -> IslandPhase.IDLE
        else -> IslandPhase.COMPACT
    }

    /**
     * Tracks interruptible phase transitions so rapid target flips report [IslandPhase.TRANSITIONING]
     * while mid-flight without resetting prior motion or losing the latest target.
     */
    class PhaseTransitionTracker(initialPhase: IslandPhase = IslandPhase.IDLE) {
        var settledPhase: IslandPhase = initialPhase
            private set
        var targetPhase: IslandPhase = initialPhase
            private set
        var isInFlight: Boolean = false
            private set
        var generation: Long = 0L
            private set
        var transitionCount: Int = 0
            private set

        /** Returns the active display phase ([IslandPhase.TRANSITIONING] while mid-flight). */
        val observedPhase: IslandPhase
            get() = if (isInFlight) IslandPhase.TRANSITIONING else settledPhase

        /**
         * Requests a transition toward [nextTarget]. If called mid-flight with a new target,
         * retargets immediately by bumping [generation] while remaining in flight.
         */
        fun requestTarget(nextTarget: IslandPhase, reduceMotion: Boolean = false): Long {
            if (reduceMotion) {
                if (settledPhase != nextTarget || isInFlight) {
                    transitionCount += 1
                }
                settledPhase = nextTarget
                targetPhase = nextTarget
                isInFlight = false
                generation += 1L
                return generation
            }
            if (nextTarget == targetPhase && !isInFlight) {
                return generation
            }
            if (nextTarget == targetPhase && isInFlight) {
                return generation
            }
            targetPhase = nextTarget
            isInFlight = true
            generation += 1L
            transitionCount += 1
            return generation
        }

        /** Marks a transition complete only if [token] matches the latest in-flight generation. */
        fun complete(token: Long): Boolean {
            if (token != generation) return false
            settledPhase = targetPhase
            isInFlight = false
            return true
        }
    }
}
