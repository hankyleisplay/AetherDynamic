package com.aether.dynamic.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Optical and physical tuning configuration for Native Liquid Glass 3.0.
 * All 10 fields map directly to real shader uniforms or `IslandMotionEngine` spring multipliers,
 * and can be adjusted live in the Material Debug Lab.
 */
@Immutable
data class LiquidGlassMaterialConfig(
    /** UV refraction displacement strength (`0..1`). */
    val refractionStrength: Float = 0.24f,
    /** Optical edge bevel thickness in dp (`4..44`). */
    val opticalThickness: Float = 16f,
    /** Backdrop Gaussian blur radius in dp (`0..32`). */
    val blurRadiusDp: Float = 14f,
    /** Fresnel-inspired grazing-angle rim intensity (`0..1`). */
    val fresnelIntensity: Float = 0.55f,
    /** Directional overhead specular highlight intensity (`0..1`). */
    val specularIntensity: Float = 0.42f,
    /** RGB chromatic dispersion offset strength (`0..1`). */
    val chromaticDispersion: Float = 0.22f,
    /** Theme-adapted neutral tint veil opacity (`0..0.45`). */
    val tintOpacity: Float = 0.16f,
    /** SDF anti-aliased edge softness in px (`0.5..6`). */
    val edgeSoftness: Float = 1.5f,
    /** Multiplier applied to `IslandMotionEngine` damping ratio (`0.65..1.35`). */
    val springDampingMultiplier: Float = 1.0f,
    /** Multiplier applied to `IslandMotionEngine` stiffness (`0.65..1.50`). */
    val springStiffnessMultiplier: Float = 1.0f,
) {
    /** Returns a sanitized copy with finite values clamped to safe optical/physics ranges. */
    fun clamped(): LiquidGlassMaterialConfig = LiquidGlassMaterialConfig(
        refractionStrength = sanitize(refractionStrength, 0f, 1f, DEFAULT.refractionStrength),
        opticalThickness = sanitize(opticalThickness, 4f, 44f, DEFAULT.opticalThickness),
        blurRadiusDp = sanitize(blurRadiusDp, 0f, 32f, DEFAULT.blurRadiusDp),
        fresnelIntensity = sanitize(fresnelIntensity, 0f, 1f, DEFAULT.fresnelIntensity),
        specularIntensity = sanitize(specularIntensity, 0f, 1f, DEFAULT.specularIntensity),
        chromaticDispersion = sanitize(chromaticDispersion, 0f, 1f, DEFAULT.chromaticDispersion),
        tintOpacity = sanitize(tintOpacity, 0f, 0.45f, DEFAULT.tintOpacity),
        edgeSoftness = sanitize(edgeSoftness, 0.5f, 6f, DEFAULT.edgeSoftness),
        springDampingMultiplier = sanitize(springDampingMultiplier, 0.65f, 1.35f, DEFAULT.springDampingMultiplier),
        springStiffnessMultiplier = sanitize(springStiffnessMultiplier, 0.65f, 1.50f, DEFAULT.springStiffnessMultiplier),
    )

    companion object {
        val DEFAULT = LiquidGlassMaterialConfig()

        private fun sanitize(value: Float, min: Float, max: Float, fallback: Float): Float =
            if (value.isFinite()) value.coerceIn(min, max) else fallback
    }
}

/** CompositionLocal supplying active Liquid Glass 3.0 optical tuning parameters. */
val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassMaterialConfig.DEFAULT }

/** Explains why the active rendering pipeline selected its current fallback tier. */
enum class GlassFallbackReason {
    NONE,
    API_BELOW_31,
    API_31_32_NO_AGSL,
    REDUCE_MOTION,
    LOW_RAM_DEVICE,
    POWER_SAVE_MODE,
    SOFTWARE_RENDERER,
    USER_QUALITY_MODE,
    SHADER_INIT_FAILED,
}

/** Diagnostic report describing active in-app Liquid Glass rendering capabilities. */
@Immutable
data class GlassPipelineDiagnostics(
    val tier: LiquidGlassTier,
    val reason: GlassFallbackReason,
    val usesRealBackdropSampling: Boolean,
    val usesAgslRefraction: Boolean,
)
