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
import com.aether.dynamic.island.IslandGlassBackend
import com.aether.dynamic.island.RenderQualityMode
import com.aether.dynamic.island.resolveIslandGlassBackend
import com.aether.dynamic.ui.GlassFallbackReason
import com.aether.dynamic.ui.LiquidGlassMaterialConfig
import org.junit.Assert.assertFalse

class LiquidGlassEngineTest {

    @Test
    fun islandGlassBackendSelectsAgslOnlyWhenSupportedAndHealthy() {
        assertEquals(
            IslandGlassBackend.AGSL_OPTICAL,
            resolveIslandGlassBackend(sdkInt = 33, renderTier = RenderTier.HIGH, isReduceMotion = false, isSoftwareRenderer = false),
        )
        assertEquals(
            IslandGlassBackend.CANVAS_FALLBACK,
            resolveIslandGlassBackend(sdkInt = 32, renderTier = RenderTier.HIGH, isReduceMotion = false, isSoftwareRenderer = false),
        )
        assertEquals(
            IslandGlassBackend.CANVAS_FALLBACK,
            resolveIslandGlassBackend(sdkInt = 35, renderTier = RenderTier.BALANCED, isReduceMotion = false, isSoftwareRenderer = false),
        )
        assertEquals(
            IslandGlassBackend.CANVAS_FALLBACK,
            resolveIslandGlassBackend(sdkInt = 35, renderTier = RenderTier.HIGH, isReduceMotion = true, isSoftwareRenderer = false),
        )
        assertEquals(
            IslandGlassBackend.CANVAS_FALLBACK,
            resolveIslandGlassBackend(sdkInt = 35, renderTier = RenderTier.HIGH, isReduceMotion = false, isSoftwareRenderer = true),
        )
        assertEquals(
            IslandGlassBackend.CANVAS_FALLBACK,
            resolveIslandGlassBackend(sdkInt = 35, renderTier = RenderTier.HIGH, isReduceMotion = false, isSoftwareRenderer = false, shaderFailed = true),
        )
    }

    @Test
    fun materialConfigClampsUnsafeAndNonFiniteValues() {
        val raw = LiquidGlassMaterialConfig(
            refractionStrength = 2.5f,
            opticalThickness = 1f,
            blurRadiusDp = -10f,
            fresnelIntensity = Float.NaN,
            specularIntensity = 1.8f,
            chromaticDispersion = -0.3f,
            tintOpacity = 0.9f,
            edgeSoftness = 12f,
            springDampingMultiplier = 0.1f,
            springStiffnessMultiplier = Float.POSITIVE_INFINITY,
        ).clamped()
        assertEquals(1f, raw.refractionStrength, 0.001f)
        assertEquals(4f, raw.opticalThickness, 0.001f)
        assertEquals(0f, raw.blurRadiusDp, 0.001f)
        assertEquals(LiquidGlassMaterialConfig.DEFAULT.fresnelIntensity, raw.fresnelIntensity, 0.001f)
        assertEquals(1f, raw.specularIntensity, 0.001f)
        assertEquals(0f, raw.chromaticDispersion, 0.001f)
        assertEquals(0.45f, raw.tintOpacity, 0.001f)
        assertEquals(6f, raw.edgeSoftness, 0.001f)
        assertEquals(0.65f, raw.springDampingMultiplier, 0.001f)
        assertEquals(LiquidGlassMaterialConfig.DEFAULT.springStiffnessMultiplier, raw.springStiffnessMultiplier, 0.001f)
    }

    @Test
    fun diagnosePipelineReportsAccurateFallbackReasons() {
        val api35Full = AetherGlassTokens.diagnosePipeline(
            sdkInt = 35,
            mode = RenderQualityMode.HIGH,
            isLowRamDevice = false,
            isPowerSaveMode = false,
            isReduceMotion = false,
            isSoftwareRenderer = false,
        )
        assertEquals(LiquidGlassTier.SHADER_BLUR, api35Full.tier)
        assertEquals(GlassFallbackReason.NONE, api35Full.reason)
        assertTrue(api35Full.usesRealBackdropSampling)
        assertTrue(api35Full.usesAgslRefraction)

        val api31 = AetherGlassTokens.diagnosePipeline(31, RenderQualityMode.AUTO, false, false, false, false)
        assertEquals(LiquidGlassTier.RENDER_EFFECT_BLUR, api31.tier)
        assertEquals(GlassFallbackReason.API_31_32_NO_AGSL, api31.reason)
        assertTrue(api31.usesRealBackdropSampling)
        assertFalse(api31.usesAgslRefraction)

        val api29 = AetherGlassTokens.diagnosePipeline(29, RenderQualityMode.HIGH, false, false, false, false)
        assertEquals(LiquidGlassTier.FROSTED_STATIC, api29.tier)
        assertEquals(GlassFallbackReason.API_BELOW_31, api29.reason)
        assertFalse(api29.usesRealBackdropSampling)

        val lowRam = AetherGlassTokens.diagnosePipeline(35, RenderQualityMode.HIGH, true, false, false, false)
        assertEquals(GlassFallbackReason.LOW_RAM_DEVICE, lowRam.reason)

        val powerSave = AetherGlassTokens.diagnosePipeline(35, RenderQualityMode.HIGH, false, true, false, false)
        assertEquals(GlassFallbackReason.POWER_SAVE_MODE, powerSave.reason)

        val swRenderer = AetherGlassTokens.diagnosePipeline(35, RenderQualityMode.HIGH, false, false, false, true)
        assertEquals(GlassFallbackReason.SOFTWARE_RENDERER, swRenderer.reason)

        val reduceMotion = AetherGlassTokens.diagnosePipeline(35, RenderQualityMode.HIGH, false, false, true, false)
        assertEquals(LiquidGlassTier.RENDER_EFFECT_BLUR, reduceMotion.tier)
        assertEquals(GlassFallbackReason.REDUCE_MOTION, reduceMotion.reason)

        val userBalanced = AetherGlassTokens.diagnosePipeline(35, RenderQualityMode.BALANCED, false, false, false, false)
        assertEquals(GlassFallbackReason.USER_QUALITY_MODE, userBalanced.reason)

        val shaderFail = AetherGlassTokens.diagnosePipeline(
            sdkInt = 35,
            mode = RenderQualityMode.HIGH,
            isLowRamDevice = false,
            isPowerSaveMode = false,
            isReduceMotion = false,
            isSoftwareRenderer = false,
            shaderInitFailed = true,
        )
        assertEquals(LiquidGlassTier.RENDER_EFFECT_BLUR, shaderFail.tier)
        assertEquals(GlassFallbackReason.SHADER_INIT_FAILED, shaderFail.reason)
        assertFalse(shaderFail.usesAgslRefraction)
    }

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
