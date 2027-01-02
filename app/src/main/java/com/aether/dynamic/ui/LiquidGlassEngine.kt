package com.aether.dynamic.ui

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Native Liquid Glass 3.0 AGSL optical refraction shader (API 33+).
 * Samples the real in-app GPU backdrop layer passed through `uniform shader uBackdrop` via
 * `RenderEffect.createRuntimeShaderEffect(shader, "uBackdrop")` chained after Gaussian blur.
 *
 * Security boundary: operates strictly on in-app Compose `GraphicsLayer` pixels rendered inside
 * AetherDynamic — never captures or inspects windows belonging to other applications.
 */
private const val LIQUID_GLASS_REFRACTION_AGSL = """
uniform shader uBackdrop;
uniform float2 uSize;
uniform float uRadius;
uniform float uRefraction;
uniform float uThickness;
uniform float uFresnel;
uniform float uSpecular;
uniform float uDispersion;
uniform float uTintOpacity;
uniform float uEdgeSoftness;
uniform float uLightShift;
uniform float uPress;
uniform float uIsDark;
uniform half4 uTint;

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 sdfNormal(float2 p, float2 halfSize, float r) {
    float eps = 1.5;
    float dx = sdRoundBox(p + float2(eps, 0.0), halfSize, r) - sdRoundBox(p - float2(eps, 0.0), halfSize, r);
    float dy = sdRoundBox(p + float2(0.0, eps), halfSize, r) - sdRoundBox(p - float2(0.0, eps), halfSize, r);
    return normalize(float2(dx, dy) + float2(0.0001, 0.0001));
}

half4 main(float2 coord) {
    float2 safeSize = max(uSize, float2(2.0, 2.0));
    float2 halfSize = safeSize * 0.5;
    float2 p = coord - halfSize;
    float r = clamp(uRadius, 1.0, min(halfSize.x, halfSize.y));
    float dist = sdRoundBox(p, halfSize, r);
    float edgeAlpha = 1.0 - smoothstep(-max(uEdgeSoftness, 0.5), 0.75, dist);
    if (edgeAlpha <= 0.001) {
        return half4(0.0);
    }

    float edgeDist = max(-dist, 0.0);
    float thickness = clamp(uThickness, 4.0, min(halfSize.x, halfSize.y));
    float bevel = smoothstep(thickness, 0.0, edgeDist);
    float lensSlope = pow(clamp(bevel, 0.0, 1.0), 1.35);
    float2 grad = sdfNormal(p, halfSize, r);

    // Optical refraction bends background UV inward along the curved bevel normal
    float pressFactor = 1.0 + uPress * 0.35;
    float maxDisp = min(safeSize.x, safeSize.y) * 0.22;
    float dispPx = clamp(uRefraction * lensSlope * thickness * 0.52 * pressFactor, 0.0, maxDisp);
    float2 sampleBase = clamp(coord - grad * dispPx, float2(0.5), safeSize - float2(0.5));

    // Subtle RGB chromatic dispersion concentrated at the curved bevel
    float dispShift = uDispersion * lensSlope * 2.8 * pressFactor;
    float2 sampleR = clamp(sampleBase + grad * dispShift, float2(0.5), safeSize - float2(0.5));
    float2 sampleB = clamp(sampleBase - grad * dispShift, float2(0.5), safeSize - float2(0.5));
    half4 cR = uBackdrop.eval(sampleR);
    half4 cG = uBackdrop.eval(sampleBase);
    half4 cB = uBackdrop.eval(sampleB);
    half3 refracted = half3(cR.r, cG.g, cB.b);

    // Restrained theme-adapted glass veil (neutral obsidian or crisp daylight frost)
    half3 veilColor = (uIsDark > 0.5) ? half3(0.06, 0.075, 0.105) : half3(0.95, 0.965, 0.99);
    half tintAlpha = half(clamp(uTintOpacity, 0.0, 0.45));
    half3 glassRgb = mix(refracted, veilColor, tintAlpha);
    if (uTint.a > 0.005) {
        glassRgb = mix(glassRgb, uTint.rgb, half(clamp(uTint.a * 0.22, 0.0, 0.14)));
    }

    // 3D curved bevel normal for Fresnel rim, directional specular, and caustic gathering
    float z = sqrt(max(1.0 - lensSlope * lensSlope, 0.08));
    float3 n3 = normalize(float3(grad * lensSlope, z));
    float lx = -0.35 + sin(uLightShift * 0.85) * 0.28;
    float ly = -0.72 + cos(uLightShift * 0.55) * 0.14;
    float3 lightDir = normalize(float3(lx, ly, 0.62));
    float ndl = max(dot(n3, lightDir), 0.0);
    float spec = pow(ndl, 14.0) * uSpecular * (0.35 + 0.65 * bevel) * (1.0 + uPress * 0.22);

    float rawRim = 1.0 - smoothstep(0.0, clamp(thickness * 0.72, 4.0, 22.0), edgeDist);
    float fresnel = pow(clamp(rawRim, 0.0, 1.0), 2.15) * uFresnel * (uIsDark > 0.5 ? 0.34 : 0.26);
    float causticBand = smoothstep(thickness * 0.95, thickness * 0.42, edgeDist) *
        smoothstep(0.0, thickness * 0.32, edgeDist);
    float caustic = causticBand * uSpecular * (uIsDark > 0.5 ? 0.09 : 0.12);

    float hairline = (1.0 - smoothstep(0.0, 1.6, edgeDist)) * (uIsDark > 0.5 ? 0.18 : 0.26) *
        (0.55 + 0.45 * clamp(-grad.y, 0.0, 1.0));
    half3 neutralSpec = (uIsDark > 0.5) ? half3(0.92, 0.95, 1.0) : half3(1.0, 1.0, 1.0);
    half3 outRgb = glassRgb + neutralSpec * half(fresnel + spec * 0.48 + caustic + hairline);
    return half4(clamp(outRgb, half3(0.0), half3(1.0)) * half(edgeAlpha), half(edgeAlpha));
}
"""

/**
 * Legacy v0.4 simulated AGSL surface overlay (kept for side-by-side comparison in Material Debug Lab
 * and fallback when no `LiquidGlassBackdropState` is provided).
 */
private const val LIQUID_GLASS_FALLBACK_OVERLAY_AGSL = """
uniform float2 uSize;
uniform float uRadius;
uniform float uLightShift;
uniform float uPress;
uniform float uIsDark;
uniform float uTierAlpha;
uniform half4 uTint;

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 coord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float2 p = coord - halfSize;
    float r = clamp(uRadius, 1.0, min(halfSize.x, halfSize.y));
    float dist = sdRoundBox(p, halfSize, r);
    if (dist > 1.0) {
        return half4(0.0);
    }

    float edgeDist = abs(dist);
    float normY = coord.y / max(uSize.y, 1.0);
    float normX = coord.x / max(uSize.x, 1.0);

    float rimWidth = clamp(min(uSize.x, uSize.y) * 0.13, 7.0, 20.0);
    float rawRim = 1.0 - smoothstep(0.0, rimWidth, edgeDist);
    float rim = pow(clamp(rawRim, 0.0, 1.0), 1.75);
    float hairline = 1.0 - smoothstep(0.0, 2.0, edgeDist);

    float lx = 0.24 + sin(uLightShift * 0.85) * 0.14;
    float ly = 0.04 + cos(uLightShift * 0.55) * 0.05;
    float topGlaze = smoothstep(0.42, 0.0, normY + ly * 0.22);
    float caustic = smoothstep(0.62, 0.0, distance(float2(normX, normY), float2(lx, 0.06)));

    float diag = clamp((1.0 - normY) * 0.68 + (1.0 - normX) * 0.32, 0.0, 1.0);
    half3 coolNeutral = half3(0.94, 0.96, 1.0);
    half3 warmNeutral = half3(0.99, 0.99, 1.0);
    half3 specColor = mix(warmNeutral, coolNeutral, half(diag));

    float pressBoost = 1.0 + uPress * 0.28;
    float modeScale = (uIsDark > 0.5 ? 0.88 : 0.64) * clamp(uTierAlpha, 0.45, 1.18);

    float coreAlpha = (uIsDark > 0.5 ? 0.02 : 0.05) * clamp(uTierAlpha, 0.45, 1.18);
    float rimAlpha = rim * (0.08 + 0.04 * diag) * modeScale * pressBoost;
    float lineAlpha = hairline * (0.14 + 0.09 * diag) * (uIsDark > 0.5 ? 0.94 : 0.84) * pressBoost;
    float glazeAlpha = (topGlaze * 0.07 + caustic * 0.04) * modeScale * pressBoost;

    half tintWeight = half(clamp(uTint.a, 0.0, 0.24));
    half3 rgb = specColor * half(rimAlpha + lineAlpha + glazeAlpha) + uTint.rgb * tintWeight * half(coreAlpha + rim * 0.08);
    half a = half(clamp(coreAlpha + rimAlpha + lineAlpha + glazeAlpha, 0.0, 0.30));
    return half4(rgb, a);
}
"""

@RequiresApi(Build.VERSION_CODES.S)
private fun createOpticalBlurEffect(radiusPx: Float): androidx.compose.ui.graphics.RenderEffect? =
    if (radiusPx > 0.5f) {
        runCatching {
            RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
        }.getOrNull()
    } else {
        null
    }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object LiquidGlassShaderApi33 {
    fun createRefractionShader(): RuntimeShader? =
        runCatching { RuntimeShader(LIQUID_GLASS_REFRACTION_AGSL) }.getOrNull()

    fun createLegacyOverlayShader(): RuntimeShader? =
        runCatching { RuntimeShader(LIQUID_GLASS_FALLBACK_OVERLAY_AGSL) }.getOrNull()

    fun createRefractionRenderEffect(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        radiusPx: Float,
        blurRadiusPx: Float,
        thicknessPx: Float,
        config: LiquidGlassMaterialConfig,
        lightShift: Float,
        pressFraction: Float,
        isDark: Boolean,
        tint: Color,
    ): androidx.compose.ui.graphics.RenderEffect? = runCatching {
        shader.setFloatUniform("uSize", width.coerceAtLeast(2f), height.coerceAtLeast(2f))
        shader.setFloatUniform("uRadius", radiusPx.coerceAtLeast(1f))
        shader.setFloatUniform("uRefraction", config.refractionStrength)
        shader.setFloatUniform("uThickness", thicknessPx.coerceAtLeast(4f))
        shader.setFloatUniform("uFresnel", config.fresnelIntensity)
        shader.setFloatUniform("uSpecular", config.specularIntensity)
        shader.setFloatUniform("uDispersion", config.chromaticDispersion)
        shader.setFloatUniform("uTintOpacity", config.tintOpacity)
        shader.setFloatUniform("uEdgeSoftness", config.edgeSoftness)
        shader.setFloatUniform("uLightShift", lightShift)
        shader.setFloatUniform("uPress", pressFraction.coerceIn(0f, 1f))
        shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
        shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)

        val refractEffect = RenderEffect.createRuntimeShaderEffect(shader, "uBackdrop")
        val combined = if (blurRadiusPx > 0.5f) {
            val blurEffect = RenderEffect.createBlurEffect(
                blurRadiusPx,
                blurRadiusPx,
                Shader.TileMode.CLAMP,
            )
            RenderEffect.createChainEffect(refractEffect, blurEffect)
        } else {
            refractEffect
        }
        combined.asComposeRenderEffect()
    }.getOrNull()

    fun updateLegacyAndBrush(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        radiusPx: Float,
        lightShift: Float,
        pressFraction: Float,
        isDark: Boolean,
        tierAlpha: Float,
        tint: Color,
    ): ShaderBrush? = runCatching {
        shader.setFloatUniform("uSize", width.coerceAtLeast(1f), height.coerceAtLeast(1f))
        shader.setFloatUniform("uRadius", radiusPx.coerceAtLeast(1f))
        shader.setFloatUniform("uLightShift", lightShift)
        shader.setFloatUniform("uPress", pressFraction.coerceIn(0f, 1f))
        shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
        shader.setFloatUniform("uTierAlpha", tierAlpha)
        shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)
        ShaderBrush(shader)
    }.getOrNull()
}

/**
 * Core reusable Native Liquid Glass 3.0 optical surface primitive supporting:
 * - Path A (API 33+ `SHADER_BLUR` + backdrop): real GPU `GraphicsLayer` offscreen sampling passed
 *   into `LIQUID_GLASS_REFRACTION_AGSL` chained after Gaussian blur (zero Bitmaps, zero CPU readback)
 * - Path B (API 31–32 `RENDER_EFFECT_BLUR` or shader failure fallback): real GPU backdrop blur
 * - Path C (`legacySimulated = true` or no backdrop source): v0.4 internal optical well + overlay shader
 * - Path D (`FROSTED_STATIC`): flattened Canvas/Brush fast path for API 29–30, Balanced/Eco, Low-RAM,
 *   Power-Save, Reduce Motion, or software renderers
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AetherShapes.card,
    cornerRadiusDp: Dp = 24.dp,
    elevated: Boolean = false,
    tier: GlassSurfaceTier = if (elevated) GlassSurfaceTier.ELEVATED else GlassSurfaceTier.STANDARD,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    materialConfig: LiquidGlassMaterialConfig = LocalLiquidGlassConfig.current,
    legacySimulated: Boolean = false,
    invalidationSignal: Float = LocalGlassLightShift.current,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = AetherGlassTheme.palette
    val motion = LocalAetherMotion.current
    val glassTier = LocalLiquidGlassTier.current
    val lightShift = LocalGlassLightShift.current
    val backdrop = LocalGlassBackdropState.current
    val density = LocalDensity.current
    val safeConfig = remember(materialConfig) { materialConfig.clamped() }

    val animatePress = onClick != null && !motion.reduceMotion
    val resolvedInteraction = if (onClick != null) {
        interactionSource ?: remember { MutableInteractionSource() }
    } else {
        null
    }
    val pressFraction = if (animatePress && resolvedInteraction != null) {
        val isPressed by resolvedInteraction.collectIsPressedAsState()
        val animated by animateFloatAsState(
            targetValue = if (isPressed && enabled) 1f else 0f,
            animationSpec = motion.pressSpring(),
            label = "glassPress",
        )
        animated
    } else {
        0f
    }
    val pressScale = if (animatePress) (1f - 0.026f * pressFraction) else 1f

    val tierFillScale = AetherGlassTokens.tierFillAlpha(tier, palette.isDark)
    val tierBorderScale = AetherGlassTokens.tierBorderAlpha(tier, palette.isDark)
    val shadowElev = AetherGlassTokens.tierElevationDp(tier).dp
    val shaderTint = remember(accentTint) {
        accentTint?.copy(alpha = 0.28f) ?: Color(0f, 0f, 0f, 0f)
    }

    val tierBlurBaseDp = when (tier) {
        GlassSurfaceTier.SUBTLE -> safeConfig.blurRadiusDp * 0.55f
        GlassSurfaceTier.STANDARD -> safeConfig.blurRadiusDp * 0.85f
        GlassSurfaceTier.ELEVATED -> safeConfig.blurRadiusDp * 1.0f
        GlassSurfaceTier.FLOATING -> safeConfig.blurRadiusDp * 1.2f
    }
    val blurRadiusPx = remember(density, tierBlurBaseDp) {
        with(density) { tierBlurBaseDp.dp.toPx() }
    }
    val thicknessPx = remember(density, safeConfig.opticalThickness) {
        with(density) { safeConfig.opticalThickness.dp.toPx() }
    }
    val cornerRadiusPx = remember(density, cornerRadiusDp) {
        with(density) { cornerRadiusDp.toPx() }
    }

    var shaderFailed by remember(glassTier, legacySimulated) { mutableStateOf(false) }
    var surfaceOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val canUseRealBackdrop = backdrop != null && !legacySimulated && glassTier != LiquidGlassTier.FROSTED_STATIC
    val useRealAgsl = canUseRealBackdrop &&
        glassTier == LiquidGlassTier.SHADER_BLUR &&
        !shaderFailed &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val useRealBlurOnly = canUseRealBackdrop &&
        !useRealAgsl &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val refractionShader = remember(useRealAgsl) {
        if (useRealAgsl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            LiquidGlassShaderApi33.createRefractionShader().also {
                if (it == null) shaderFailed = true
            }
        } else {
            null
        }
    }

    val blurEffect = remember(glassTier, blurRadiusPx) {
        if ((glassTier == LiquidGlassTier.SHADER_BLUR || glassTier == LiquidGlassTier.RENDER_EFFECT_BLUR) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        ) {
            createOpticalBlurEffect(blurRadiusPx)
        } else {
            null
        }
    }

    val legacyOverlayShader = remember(glassTier, canUseRealBackdrop, legacySimulated) {
        if ((!canUseRealBackdrop || legacySimulated) &&
            glassTier == LiquidGlassTier.SHADER_BLUR &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            LiquidGlassShaderApi33.createLegacyOverlayShader()
        } else {
            null
        }
    }

    val useRichLayers = useRealAgsl || useRealBlurOnly || blurEffect != null || legacyOverlayShader != null
    val topFillColor = palette.glassFillTop.copy(
        alpha = (palette.glassFillTop.alpha * tierFillScale).coerceIn(0.10f, 0.98f),
    )
    val bottomFillColor = palette.glassFillBottom.copy(
        alpha = (palette.glassFillBottom.alpha * tierFillScale).coerceIn(0.08f, 0.96f),
    )
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            if (accentTint != null) {
                accentTint.copy(alpha = (if (palette.isDark) 0.42f else 0.34f) * tierBorderScale.coerceAtMost(1.1f))
            } else {
                palette.glassBorderTop.copy(alpha = (palette.glassBorderTop.alpha * tierBorderScale).coerceIn(0.08f, 0.98f))
            },
            palette.glassBorderBottom.copy(alpha = (palette.glassBorderBottom.alpha * tierBorderScale).coerceIn(0.04f, 0.55f)),
        ),
    )
    val borderWidth = when (tier) {
        GlassSurfaceTier.SUBTLE -> 0.65.dp
        GlassSurfaceTier.STANDARD -> 0.75.dp
        GlassSurfaceTier.ELEVATED -> 0.85.dp
        GlassSurfaceTier.FLOATING -> 0.90.dp
    }

    Box(
        modifier = modifier
            .then(
                if (canUseRealBackdrop) {
                    Modifier.onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        if ((pos - surfaceOriginInRoot).getDistanceSquared() > 0.25f) {
                            surfaceOriginInRoot = pos
                        }
                    }
                } else {
                    Modifier
                },
            )
            .then(
                if (pressFraction > 0.001f) {
                    Modifier.graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                } else {
                    Modifier
                },
            )
            .then(
                if (shadowElev > 0.dp) {
                    Modifier.shadow(
                        elevation = if (palette.isDark) shadowElev else shadowElev * 0.80f,
                        shape = shape,
                        ambientColor = palette.glassShadowColor,
                        spotColor = if (accentTint != null && !palette.isDark) {
                            accentTint.copy(alpha = 0.20f)
                        } else {
                            palette.glassShadowColor
                        },
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .then(
                if (!useRichLayers) {
                    // Path D: Flattened FROSTED_STATIC fast path (single node, zero RenderNode overhead)
                    Modifier
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(topFillColor, bottomFillColor),
                            ),
                        )
                        .border(
                            width = borderWidth,
                            brush = borderBrush,
                            shape = shape,
                        )
                        .drawBehind {
                            val glazeH = (size.height * 0.34f).coerceAtMost(88.dp.toPx())
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        palette.glassSpecularTop.copy(
                                            alpha = (palette.glassSpecularTop.alpha * tierFillScale * (1f + pressFraction * 0.24f)).coerceAtMost(0.72f),
                                        ),
                                        Color.Transparent,
                                    ),
                                    startY = 0f,
                                    endY = glazeH,
                                ),
                            )
                            val bottomShadeH = (size.height * 0.24f).coerceAtMost(64.dp.toPx())
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        palette.glassShadowColor.copy(alpha = if (palette.isDark) 0.16f else 0.06f),
                                    ),
                                    startY = (size.height - bottomShadeH).coerceAtLeast(0f),
                                    endY = size.height,
                                ),
                            )
                        }
                } else {
                    Modifier
                },
            )
            .then(
                if (onClick != null && resolvedInteraction != null) {
                    Modifier.clickable(
                        interactionSource = resolvedInteraction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        if (useRichLayers) {
            // Path A: True in-app GPU backdrop sampling + AGSL SDF refraction chained with blur (API 33+)
            if (useRealAgsl && refractionShader != null && backdrop != null &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            clip = true
                            val effect = LiquidGlassShaderApi33.createRefractionRenderEffect(
                                shader = refractionShader,
                                width = size.width,
                                height = size.height,
                                radiusPx = cornerRadiusPx,
                                blurRadiusPx = blurRadiusPx,
                                thicknessPx = thicknessPx,
                                config = safeConfig,
                                lightShift = lightShift,
                                pressFraction = pressFraction,
                                isDark = palette.isDark,
                                tint = shaderTint,
                            )
                            if (effect != null) {
                                renderEffect = effect
                            } else {
                                shaderFailed = true
                                renderEffect = blurEffect
                            }
                        }
                        .drawBehind {
                            // Reading invalidationSignal keeps scroll-driven backdrop sampling live
                            if (invalidationSignal.isFinite() && backdrop.hasRecorded) {
                                val dx = backdrop.originInRoot.x - surfaceOriginInRoot.x
                                val dy = backdrop.originInRoot.y - surfaceOriginInRoot.y
                                translate(left = dx, top = dy) {
                                    drawLayer(backdrop.graphicsLayer)
                                }
                            } else {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        listOf(topFillColor, bottomFillColor),
                                    ),
                                )
                            }
                        },
                )
            } else if (useRealBlurOnly && backdrop != null) {
                // Path B: API 31–32 (or shader failure fallback) real GPU backdrop blur + neutral tint
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            clip = true
                            renderEffect = blurEffect
                        }
                        .drawBehind {
                            if (invalidationSignal.isFinite() && backdrop.hasRecorded) {
                                val dx = backdrop.originInRoot.x - surfaceOriginInRoot.x
                                val dy = backdrop.originInRoot.y - surfaceOriginInRoot.y
                                translate(left = dx, top = dy) {
                                    drawLayer(backdrop.graphicsLayer)
                                }
                            }
                            drawRect(
                                color = if (palette.isDark) {
                                    Color(0xFF0E131B).copy(alpha = (safeConfig.tintOpacity * 1.9f).coerceIn(0.20f, 0.72f))
                                } else {
                                    Color(0xFFF3F6FB).copy(alpha = (safeConfig.tintOpacity * 2.1f).coerceIn(0.24f, 0.72f))
                                },
                            )
                        },
                )
            } else {
                // Path C: Legacy v0.4 internal optical well (used in Material Lab A/B or when no backdrop host exists)
                if (blurEffect != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { renderEffect = blurEffect }
                            .drawBehind {
                                val w = size.width
                                val h = size.height
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        listOf(topFillColor, bottomFillColor),
                                    ),
                                )
                                val shiftX = kotlin.math.sin(lightShift.toDouble()).toFloat() * 0.12f
                                if (accentTint != null) {
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                accentTint.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                                                Color.Transparent,
                                            ),
                                            center = Offset(w * (0.20f + shiftX), h * 0.14f),
                                            radius = w.coerceAtLeast(h) * 0.80f,
                                        ),
                                    )
                                } else {
                                    drawRect(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = if (palette.isDark) 0.05f else 0.20f),
                                                Color.Transparent,
                                            ),
                                            center = Offset(w * (0.22f + shiftX), h * 0.08f),
                                            radius = w.coerceAtLeast(h) * 0.72f,
                                        ),
                                    )
                                }
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.ambientOrbSecondary.copy(alpha = if (palette.isDark) 0.16f else 0.10f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(w * (0.86f - shiftX), h * 0.88f),
                                        radius = w.coerceAtLeast(h) * 0.68f,
                                    ),
                                )
                            },
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(topFillColor, bottomFillColor),
                                ),
                            ),
                    )
                }

                if (legacyOverlayShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawWithCache {
                                val brush = LiquidGlassShaderApi33.updateLegacyAndBrush(
                                    shader = legacyOverlayShader,
                                    width = size.width,
                                    height = size.height,
                                    radiusPx = cornerRadiusPx,
                                    lightShift = lightShift,
                                    pressFraction = pressFraction,
                                    isDark = palette.isDark,
                                    tierAlpha = tierFillScale,
                                    tint = shaderTint,
                                )
                                onDrawBehind {
                                    if (brush != null) {
                                        drawRect(brush = brush)
                                    }
                                }
                            },
                    )
                }
            }

            // Crisp specular glaze overlay for non-AGSL paths so API 31–32 stays rich
            if (!useRealAgsl && legacyOverlayShader == null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawBehind {
                            val glazeH = (size.height * 0.34f).coerceAtMost(88.dp.toPx())
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        palette.glassSpecularTop.copy(
                                            alpha = (palette.glassSpecularTop.alpha * tierFillScale * (1f + pressFraction * 0.24f)).coerceAtMost(0.68f),
                                        ),
                                        Color.Transparent,
                                    ),
                                    startY = 0f,
                                    endY = glazeH,
                                ),
                            )
                        },
                )
            }

            // Precision hairline optical rim border
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = borderWidth,
                        brush = borderBrush,
                        shape = shape,
                    ),
            )
        }

        // Foreground content remains razor sharp and completely unblurred above Layer 1
        content()
    }
}

/** Convenience overload preserving plain rounded-rectangle corner radius matching. */
@Composable
fun liquidGlassRoundedShape(radius: Dp = 24.dp): Shape = remember(radius) { RoundedCornerShape(radius) }
