package com.aether.dynamic.island

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring

/** Distinct physical motion curve categories for Dynamic Island Motion Engine 2.0. */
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

/**
 * Unified, interruptible Dynamic Island Motion Engine 2.0.
 * Provides refresh-rate-scaled asymmetric spring parameters and phase transition tracking
 * so rapid taps, notification bursts, and rotations retarget smoothly mid-flight.
 */
object IslandMotionEngine {

    fun springParams(
        style: AnimationStyle,
        kind: IslandMotionTransitionKind,
        stiffnessScale: Float = 1f,
    ): IslandSpringParams {
        val s = stiffnessScale.takeIf { it.isFinite() }?.coerceIn(0.88f, 1.28f) ?: 1f
        return when (kind) {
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
    }

    /** Returns a Compose `FiniteAnimationSpec` honoring `reduceMotion` (`snap()`) and refresh rate. */
    fun <T> animationSpec(
        style: AnimationStyle,
        kind: IslandMotionTransitionKind,
        stiffnessScale: Float = 1f,
        reduceMotion: Boolean = false,
    ): FiniteAnimationSpec<T> {
        if (reduceMotion) return snap()
        val p = springParams(style = style, kind = kind, stiffnessScale = stiffnessScale)
        return spring(dampingRatio = p.dampingRatio, stiffness = p.stiffness)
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

        /** Returns the active display phase ([IslandPhase.TRANSITIONING] while mid-flight). */
        val observedPhase: IslandPhase
            get() = if (isInFlight) IslandPhase.TRANSITIONING else settledPhase

        /**
         * Requests a transition toward [nextTarget]. If called mid-flight with a new target,
         * retargets immediately by bumping [generation] while remaining in flight.
         */
        fun requestTarget(nextTarget: IslandPhase, reduceMotion: Boolean = false): Long {
            if (reduceMotion) {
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
