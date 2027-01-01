package com.aether.dynamic

import androidx.compose.ui.graphics.Color
import com.aether.dynamic.island.RenderTier
import com.aether.dynamic.ui.AetherGlassTokens
import com.aether.dynamic.ui.DarkGlassPalette
import com.aether.dynamic.ui.GlassSurfaceTier
import com.aether.dynamic.ui.LightGlassPalette
import com.aether.dynamic.ui.LiquidGlassTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassEngineTest {

    @Test
    fun resolvesGlassTierBySdkRenderTierAndReduceMotion() {
        assertEquals(
            LiquidGlassTier.SHADER_BLUR,
            AetherGlassTokens.resolveGlassTier(sdkInt = 33, renderTier = RenderTier.HIGH, isReduceMotion = false),
        )
        assertEquals(
            LiquidGlassTier.SHADER_BLUR,
            AetherGlassTokens.resolveGlassTier(sdkInt = 35, renderTier = RenderTier.HIGH, isReduceMotion = false),
        )
        assertEquals(
            LiquidGlassTier.RENDER_EFFECT_BLUR,
            AetherGlassTokens.resolveGlassTier(sdkInt = 33, renderTier = RenderTier.HIGH, isReduceMotion = true),
        )
        assertEquals(
            LiquidGlassTier.RENDER_EFFECT_BLUR,
            AetherGlassTokens.resolveGlassTier(sdkInt = 31, renderTier = RenderTier.HIGH, isReduceMotion = false),
        )
        assertEquals(
            LiquidGlassTier.FROSTED_STATIC,
            AetherGlassTokens.resolveGlassTier(sdkInt = 30, renderTier = RenderTier.HIGH, isReduceMotion = false),
        )
        assertEquals(
            LiquidGlassTier.FROSTED_STATIC,
            AetherGlassTokens.resolveGlassTier(sdkInt = 35, renderTier = RenderTier.BALANCED, isReduceMotion = false),
        )
        assertEquals(
            LiquidGlassTier.FROSTED_STATIC,
            AetherGlassTokens.resolveGlassTier(sdkInt = 35, renderTier = RenderTier.ECO, isReduceMotion = false),
        )
    }

    @Test
    fun glassSurfaceTierOpacityBorderAndElevationAreMonotonic() {
        val tiers = GlassSurfaceTier.entries
        for (isDark in listOf(false, true)) {
            for (i in 0 until tiers.lastIndex) {
                assertTrue(
                    "fill alpha must increase from ${tiers[i]} to ${tiers[i + 1]} (isDark=$isDark)",
                    AetherGlassTokens.tierFillAlpha(tiers[i + 1], isDark) > AetherGlassTokens.tierFillAlpha(tiers[i], isDark),
                )
                assertTrue(
                    "border alpha must increase from ${tiers[i]} to ${tiers[i + 1]} (isDark=$isDark)",
                    AetherGlassTokens.tierBorderAlpha(tiers[i + 1], isDark) > AetherGlassTokens.tierBorderAlpha(tiers[i], isDark),
                )
                assertTrue(
                    "elevation must increase from ${tiers[i]} to ${tiers[i + 1]}",
                    AetherGlassTokens.tierElevationDp(tiers[i + 1]) > AetherGlassTokens.tierElevationDp(tiers[i]),
                )
            }
        }
    }

    @Test
    fun contrastHelperPicksReadableForegroundColor() {
        val darkInk = Color(0xFF0F172A)
        val lightInk = Color.White
        assertEquals(darkInk, AetherGlassTokens.resolveContrastColor(Color.White, darkInk, lightInk))
        assertEquals(darkInk, AetherGlassTokens.resolveContrastColor(LightGlassPalette.bgTop, darkInk, lightInk))
        assertEquals(lightInk, AetherGlassTokens.resolveContrastColor(DarkGlassPalette.bgTop, darkInk, lightInk))
        assertEquals(lightInk, AetherGlassTokens.resolveContrastColor(Color(0xFF007AFF), darkInk, lightInk))
    }

    @Test
    fun darkSurfaceAccentLiftingEnsuresReadability() {
        val deepColors = listOf(
            0xFF4A148C.toInt(),
            0xFF5E35B1.toInt(),
            0xFF6200EE.toInt(),
            0xFF1A237E.toInt(),
        )
        for (raw in deepColors) {
            val lifted = Color(AetherGlassTokens.ensureDarkSurfaceTextArgb(raw, minLuminance = 0.36f))
            assertTrue(
                "Expected lifted color for 0x${Integer.toHexString(raw)} to reach luminance >= 0.36",
                relativeLuminance(lifted) >= 0.355f,
            )
            assertEquals(1f, lifted.alpha, 0.01f)
        }
        val brightCyan = 0xFF22D3EE.toInt()
        assertEquals(brightCyan, AetherGlassTokens.ensureDarkSurfaceTextArgb(brightCyan, minLuminance = 0.36f))
        val brightWhite = 0xFFFFFFFF.toInt()
        assertEquals(brightWhite, AetherGlassTokens.ensureDarkSurfaceTextArgb(brightWhite, minLuminance = 0.36f))
    }

    private fun relativeLuminance(c: Color): Float {
        fun lin(v: Float): Float = if (v <= 0.04045f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
        return 0.2126f * lin(c.red) + 0.7152f * lin(c.green) + 0.0722f * lin(c.blue)
    }
}
