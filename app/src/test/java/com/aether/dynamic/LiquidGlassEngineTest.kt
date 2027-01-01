package com.aether.dynamic

import androidx.compose.ui.graphics.Color
import com.aether.dynamic.island.RenderTier
import com.aether.dynamic.ui.AetherGlassTokens
import com.aether.dynamic.ui.LiquidGlassTier
import org.junit.Assert.assertEquals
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
    fun contrastHelperPicksReadableForegroundColor() {
        val darkInk = Color(0xFF0F172A)
        val lightInk = Color.White
        assertEquals(darkInk, AetherGlassTokens.resolveContrastColor(Color.White, darkInk, lightInk))
        assertEquals(darkInk, AetherGlassTokens.resolveContrastColor(Color(0xFFEAF0FA), darkInk, lightInk))
        assertEquals(lightInk, AetherGlassTokens.resolveContrastColor(Color(0xFF0F172A), darkInk, lightInk))
        assertEquals(lightInk, AetherGlassTokens.resolveContrastColor(Color(0xFF007AFF), darkInk, lightInk))
    }
}
