package com.aether.dynamic.ui

import androidx.compose.animation.core.FiniteAnimationSpec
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
import com.aether.dynamic.island.RenderQualityMode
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

/** Optical surface elevation tiers establishing distinct glass opacity and Fresnel rim depth. */
enum class GlassSurfaceTier {
    /** Recessed tiles, chips, and inner list wells inside cards. */
    SUBTLE,
    /** Standard content cards across Control Center tabs. */
    STANDARD,
    /** Prominent hero cards such as the master service header. */
    ELEVATED,
    /** Floating navigation chrome and detached optical overlays. */
    FLOATING,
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

    /** Produces a complete diagnostic explanation for the active Liquid Glass 3.0 pipeline. */
    fun diagnosePipeline(
        sdkInt: Int,
        mode: RenderQualityMode,
        isLowRamDevice: Boolean,
        isPowerSaveMode: Boolean,
        isReduceMotion: Boolean,
        isSoftwareRenderer: Boolean,
        shaderInitFailed: Boolean = false,
    ): GlassPipelineDiagnostics {
        val resolvedTier = when {
            isLowRamDevice || isPowerSaveMode || isSoftwareRenderer -> RenderTier.ECO
            mode == RenderQualityMode.ECO -> RenderTier.ECO
            mode == RenderQualityMode.BALANCED -> RenderTier.BALANCED
            mode == RenderQualityMode.HIGH -> RenderTier.HIGH
            else -> RenderTier.HIGH
        }
        val baseGlassTier = resolveGlassTier(sdkInt, resolvedTier, isReduceMotion)
        val effectiveGlassTier = if (shaderInitFailed && baseGlassTier == LiquidGlassTier.SHADER_BLUR) {
            if (sdkInt >= 31) LiquidGlassTier.RENDER_EFFECT_BLUR else LiquidGlassTier.FROSTED_STATIC
        } else {
            baseGlassTier
        }
        val reason = when {
            shaderInitFailed && baseGlassTier == LiquidGlassTier.SHADER_BLUR -> GlassFallbackReason.SHADER_INIT_FAILED
            effectiveGlassTier == LiquidGlassTier.SHADER_BLUR -> GlassFallbackReason.NONE
            isSoftwareRenderer -> GlassFallbackReason.SOFTWARE_RENDERER
            isLowRamDevice -> GlassFallbackReason.LOW_RAM_DEVICE
            isPowerSaveMode -> GlassFallbackReason.POWER_SAVE_MODE
            mode == RenderQualityMode.ECO || mode == RenderQualityMode.BALANCED -> GlassFallbackReason.USER_QUALITY_MODE
            isReduceMotion && sdkInt >= 33 -> GlassFallbackReason.REDUCE_MOTION
            sdkInt in 31..32 -> GlassFallbackReason.API_31_32_NO_AGSL
            sdkInt < 31 -> GlassFallbackReason.API_BELOW_31
            else -> GlassFallbackReason.NONE
        }
        return GlassPipelineDiagnostics(
            tier = effectiveGlassTier,
            reason = reason,
            usesRealBackdropSampling = effectiveGlassTier != LiquidGlassTier.FROSTED_STATIC,
            usesAgslRefraction = effectiveGlassTier == LiquidGlassTier.SHADER_BLUR,
        )
    }

    /** Returns normalized shader glaze intensity multiplier per glass surface tier. */
    fun tierFillAlpha(tier: GlassSurfaceTier, isDark: Boolean): Float = when (tier) {
        GlassSurfaceTier.SUBTLE -> if (isDark) 0.52f else 0.58f
        GlassSurfaceTier.STANDARD -> if (isDark) 0.80f else 0.84f
        GlassSurfaceTier.ELEVATED -> if (isDark) 0.96f else 0.96f
        GlassSurfaceTier.FLOATING -> if (isDark) 1.08f else 1.05f
    }

    /** Returns Fresnel rim border alpha multiplier per glass surface tier. */
    fun tierBorderAlpha(tier: GlassSurfaceTier, isDark: Boolean): Float = when (tier) {
        GlassSurfaceTier.SUBTLE -> if (isDark) 0.50f else 0.55f
        GlassSurfaceTier.STANDARD -> if (isDark) 0.82f else 0.86f
        GlassSurfaceTier.ELEVATED -> if (isDark) 1.00f else 1.00f
        GlassSurfaceTier.FLOATING -> if (isDark) 1.18f else 1.12f
    }

    /** Returns shadow elevation in dp per glass surface tier. */
    fun tierElevationDp(tier: GlassSurfaceTier): Float = when (tier) {
        GlassSurfaceTier.SUBTLE -> 0f
        GlassSurfaceTier.STANDARD -> 10f
        GlassSurfaceTier.ELEVATED -> 16f
        GlassSurfaceTier.FLOATING -> 20f
    }

    /** Selects high-contrast foreground ink from surface relative luminance. */
    fun resolveContrastColor(
        surfaceColor: Color,
        darkText: Color,
        lightText: Color,
    ): Color = if (surfaceColor.luminance() > 0.48f) darkText else lightText

    /**
     * Lifts overly dark notification/app accent colors (e.g. deep purples or navies) toward
     * white in sRGB until their relative WCAG luminance reaches [minLuminance] so text and
     * icons remain crisply legible on dark obsidian/glass surfaces.
     */
    fun ensureDarkSurfaceTextArgb(argb: Int, minLuminance: Float = 0.36f): Int {
        val alpha = (argb ushr 24) and 0xFF
        val safeAlpha = if (alpha == 0) 0xFF else alpha
        val r0 = ((argb ushr 16) and 0xFF) / 255f
        val g0 = ((argb ushr 8) and 0xFF) / 255f
        val b0 = (argb and 0xFF) / 255f
        if (relativeLuminance(r0, g0, b0) >= minLuminance) {
            return (safeAlpha shl 24) or (argb and 0x00FFFFFF)
        }
        var lo = 0f
        var hi = 1f
        repeat(16) {
            val mid = (lo + hi) * 0.5f
            val r = r0 + (1f - r0) * mid
            val g = g0 + (1f - g0) * mid
            val b = b0 + (1f - b0) * mid
            if (relativeLuminance(r, g, b) < minLuminance) {
                lo = mid
            } else {
                hi = mid
            }
        }
        val t = hi
        val rOut = ((r0 + (1f - r0) * t) * 255f).toInt().coerceIn(0, 255)
        val gOut = ((g0 + (1f - g0) * t) * 255f).toInt().coerceIn(0, 255)
        val bOut = ((b0 + (1f - b0) * t) * 255f).toInt().coerceIn(0, 255)
        return (safeAlpha shl 24) or (rOut shl 16) or (gOut shl 8) or bOut
    }

    /** Compose Color overload delegating to [ensureDarkSurfaceTextArgb]. */
    fun ensureDarkSurfaceTextColor(color: Color, minLuminance: Float = 0.36f): Color {
        val a = (color.alpha * 255f).toInt().coerceIn(0, 255)
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        val argb = (a shl 24) or (r shl 16) or (g shl 8) or b
        return Color(ensureDarkSurfaceTextArgb(argb, minLuminance))
    }

    private fun relativeLuminance(r: Float, g: Float, b: Float): Float {
        fun lin(c: Float): Float = if (c <= 0.04045f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        return 0.2126f * lin(r) + 0.7152f * lin(g) + 0.0722f * lin(b)
    }
}

/** Motion physics tokens honoring display refresh rate and system Reduce Motion setting. */
@Immutable
data class AetherMotionTokens(
    val reduceMotion: Boolean,
    val stiffnessScale: Float = 1f,
) {
    private val s: Float get() = stiffnessScale.coerceIn(0.9f, 1.25f)

    fun <T> pressSpring(): FiniteAnimationSpec<T> = if (reduceMotion) {
        snap()
    } else {
        spring(dampingRatio = 0.68f, stiffness = 620f * s)
    }

    fun <T> layoutSpring(): FiniteAnimationSpec<T> = if (reduceMotion) {
        snap()
    } else {
        spring(dampingRatio = 0.82f, stiffness = 420f * s)
    }

    fun <T> toggleSpring(): FiniteAnimationSpec<T> = if (reduceMotion) {
        snap()
    } else {
        spring(dampingRatio = 0.72f, stiffness = 500f * s)
    }

    fun <T> fadeSpec(): FiniteAnimationSpec<T> = if (reduceMotion) {
        snap()
    } else {
        tween(durationMillis = 180)
    }
}

val LocalAetherMotion = staticCompositionLocalOf { AetherMotionTokens(reduceMotion = false) }
val LocalLiquidGlassTier = staticCompositionLocalOf { LiquidGlassTier.FROSTED_STATIC }

/** Scroll-driven optical light angle shift (zero idle GPU burn). */
val LocalGlassLightShift = compositionLocalOf { 0f }
