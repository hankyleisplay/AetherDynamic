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
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Optical Liquid Glass 2.0 AGSL fragment shader (API 33+).
 * Renders rounded-rectangle SDF edge bevel, crisp Fresnel rim falloff (`pow(rim, 1.75)`),
 * neutral specular dispersion, and scroll/press light shifts driven strictly by in-app geometry
 * — never captures pixels from other applications.
 */
private const val LIQUID_GLASS_AGSL = """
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

    // Crisp Fresnel-inspired optical bevel falloff
    float rimWidth = clamp(min(uSize.x, uSize.y) * 0.13, 7.0, 20.0);
    float rawRim = 1.0 - smoothstep(0.0, rimWidth, edgeDist);
    float rim = pow(clamp(rawRim, 0.0, 1.0), 1.75);
    float hairline = 1.0 - smoothstep(0.0, 2.0, edgeDist);

    // Restrained directional overhead specular shifted gently by scroll/press
    float lx = 0.24 + sin(uLightShift * 0.85) * 0.14;
    float ly = 0.04 + cos(uLightShift * 0.55) * 0.05;
    float topGlaze = smoothstep(0.42, 0.0, normY + ly * 0.22);
    float caustic = smoothstep(0.62, 0.0, distance(float2(normX, normY), float2(lx, 0.06)));

    // Neutral silver-white specular dispersion (no heavy blue/purple wash)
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
    fun createShader(): RuntimeShader? = runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull()

    fun updateAndBrush(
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
 * Core reusable Liquid Glass 2.0 optical surface primitive supporting:
 * - Real API 31+ `RenderEffect` blur over internal optical refraction wells
 * - Real API 33+ AGSL `RuntimeShader` Fresnel edge bevel & neutral specular shift
 * - Crisp multi-layer `FROSTED_STATIC` fast path for API 29–30, Balanced/Eco, Reduce Motion, or software GPUs
 * - Zero idle `graphicsLayer` RenderNodes at rest and distinct [GlassSurfaceTier] opacity hierarchy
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
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = AetherGlassTheme.palette
    val motion = LocalAetherMotion.current
    val glassTier = LocalLiquidGlassTier.current
    val lightShift = LocalGlassLightShift.current
    val density = LocalDensity.current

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
        accentTint?.copy(alpha = 0.22f) ?: Color(0f, 0f, 0f, 0f)
    }

    val blurRadiusPx = remember(density, tier) {
        val dpVal = when (tier) {
            GlassSurfaceTier.SUBTLE -> 6.dp
            GlassSurfaceTier.STANDARD -> 10.dp
            GlassSurfaceTier.ELEVATED -> 14.dp
            GlassSurfaceTier.FLOATING -> 18.dp
        }
        with(density) { dpVal.toPx() }
    }
    val cornerRadiusPx = remember(density, cornerRadiusDp) {
        with(density) { cornerRadiusDp.toPx() }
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

    val runtimeShader = remember(glassTier) {
        if (glassTier == LiquidGlassTier.SHADER_BLUR && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            LiquidGlassShaderApi33.createShader()
        } else {
            null
        }
    }

    val useRichLayers = blurEffect != null || runtimeShader != null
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
                    // Flattened FROSTED_STATIC fast path: single node with zero extra matchParentSize children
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
            // Layer 1: Neutral internal optical refraction blur bed (never captures outside apps)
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

            // Layer 2: AGSL RuntimeShader optical bevel & neutral Fresnel refraction (API 33+ High)
            if (runtimeShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithCache {
                            val brush = LiquidGlassShaderApi33.updateAndBrush(
                                shader = runtimeShader,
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
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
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
                                        palette.glassShadowColor.copy(alpha = if (palette.isDark) 0.14f else 0.05f),
                                    ),
                                    startY = (size.height - bottomShadeH).coerceAtLeast(0f),
                                    endY = size.height,
                                ),
                            )
                        },
                )
            }

            // Layer 3: Precision hairline optical rim border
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

        content()
    }
}

/** Convenience overload preserving plain rounded-rectangle corner radius matching. */
@Composable
fun liquidGlassRoundedShape(radius: Dp = 24.dp): Shape = remember(radius) { RoundedCornerShape(radius) }
