package com.aether.dynamic.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.aether.dynamic.island.RenderTier

/** Unified spacing tokens for the Aether Design System. */
object AetherSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 28.dp
    val cardPadding = 18.dp
    val cardGap = 14.dp
    val sectionGap = 18.dp
}

/** Unified corner shape tokens for the Aether Design System. */
object AetherShapes {
    val chip = RoundedCornerShape(14.dp)
    val button = RoundedCornerShape(16.dp)
    val card = RoundedCornerShape(24.dp)
    val hero = RoundedCornerShape(28.dp)
    val navBar = RoundedCornerShape(30.dp)
    val navRail = RoundedCornerShape(26.dp)
    val dialog = RoundedCornerShape(28.dp)
    val capsule = CircleShape
}

/** Unified optical elevation tokens for the Aether Design System. */
object AetherElevation {
    val subtle = 6.dp
    val card = 12.dp
    val floating = 18.dp
    val modal = 24.dp
}

/** Optical rendering pipeline tier selected by Android API level, render mode, and reduce-motion. */
enum class LiquidGlassTier {
    /** API 33+ with AGSL RuntimeShader refraction & API 31+ RenderEffect backdrop blur. */
    SHADER_BLUR,
    /** API 31+ RenderEffect blur with hairline specular rim (no dynamic shader overhead). */
    RENDER_EFFECT_BLUR,
    /** Static translucent frosted fallback for API 29–30, Balanced/Eco, or Reduce Motion. */
    FROSTED_STATIC,
}

/** Pure JVM-testable optical rendering helpers for the Aether Design System. */
@Immutable
object AetherGlassTokens {
    fun resolveGlassTier(
        sdkInt: Int,
        renderTier: RenderTier,
        isReduceMotion: Boolean,
    ): LiquidGlassTier = when {
        sdkInt >= 33 && renderTier == RenderTier.HIGH && !isReduceMotion -> LiquidGlassTier.SHADER_BLUR
        sdkInt >= 31 && renderTier == RenderTier.HIGH -> LiquidGlassTier.RENDER_EFFECT_BLUR
        else -> LiquidGlassTier.FROSTED_STATIC
    }

    /** Selects high-contrast foreground ink from surface relative luminance. */
    fun resolveContrastColor(
        surfaceColor: Color,
        darkText: Color,
        lightText: Color,
    ): Color = if (surfaceColor.luminance() > 0.48f) darkText else lightText
}

/** Motion physics tokens honoring display refresh rate and system Reduce Motion setting. */
@Immutable
data class AetherMotionTokens(
    val reduceMotion: Boolean,
    val stiffnessScale: Float = 1f,
) {
    private val s: Float get() = stiffnessScale.coerceIn(0.9f, 1.25f)

    fun <T> pressSpring(): AnimationSpec<T> = if (reduceMotion) {
        snap()
    } else {
        spring(dampingRatio = 0.68f, stiffness = 620f * s)
    }

    fun <T> layoutSpring(): AnimationSpec<T> = if (reduceMotion) {
        snap()
    } else {
        spring(dampingRatio = 0.82f, stiffness = 420f * s)
    }

    fun <T> toggleSpring(): AnimationSpec<T> = if (reduceMotion) {
        snap()
    } else {
        spring(dampingRatio = 0.72f, stiffness = 500f * s)
    }

    fun <T> fadeSpec(): AnimationSpec<T> = if (reduceMotion) {
        snap()
    } else {
        tween(durationMillis = 180)
    }
}

val LocalAetherMotion = staticCompositionLocalOf { AetherMotionTokens(reduceMotion = false) }
val LocalLiquidGlassTier = staticCompositionLocalOf { LiquidGlassTier.FROSTED_STATIC }

/** Scroll-driven optical light angle shift (zero idle GPU burn). */
val LocalGlassLightShift = compositionLocalOf { 0f }
