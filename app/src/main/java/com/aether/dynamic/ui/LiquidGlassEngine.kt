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
 * Optical Liquid Glass AGSL fragment shader (API 33+).
 * Renders rounded-rectangle SDF edge refraction, Fresnel rim dispersion, and directional specular sheen
 * driven strictly by in-app geometry and scroll/press light shift — never captures other apps.
 */
private const val LIQUID_GLASS_AGSL = """
uniform float2 uSize;
uniform float uRadius;
uniform float uLightShift;
uniform float uPress;
uniform float uIsDark;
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

    // Optical Fresnel rim falloff near the bevel edge (thickness ~16px)
    float rimWidth = clamp(min(uSize.x, uSize.y) * 0.14, 8.0, 22.0);
    float rim = 1.0 - smoothstep(0.0, rimWidth, edgeDist);
    float hairline = 1.0 - smoothstep(0.0, 2.2, edgeDist);

    // Directional optical light angle gently shifted by scroll position and press state
    float lx = 0.22 + sin(uLightShift * 0.9) * 0.16;
    float ly = 0.04 + cos(uLightShift * 0.6) * 0.06;
    float topGlaze = smoothstep(0.46, 0.0, normY + ly * 0.25);
    float caustic = smoothstep(0.65, 0.0, distance(float2(normX, normY), float2(lx, 0.08)));

    // Subtle cool/warm optical dispersion at the top-left vs bottom-right refraction edge
    float diag = clamp((1.0 - normY) * 0.65 + (1.0 - normX) * 0.35, 0.0, 1.0);
    half3 coolRefract = half3(0.72, 0.90, 1.0);
    half3 warmRefract = half3(0.95, 0.97, 1.0);
    half3 specColor = mix(warmRefract, coolRefract, half(diag));

    float pressBoost = 1.0 + uPress * 0.35;
    float darkScale = uIsDark > 0.5 ? 1.0 : 0.72;

    float coreAlpha = uIsDark > 0.5 ? 0.05 : 0.12;
    float rimAlpha = rim * (0.14 + 0.08 * diag) * darkScale * pressBoost;
    float lineAlpha = hairline * (0.28 + 0.22 * diag) * (uIsDark > 0.5 ? 1.0 : 0.95) * pressBoost;
    float glazeAlpha = (topGlaze * 0.12 + caustic * 0.08) * darkScale * pressBoost;

    half3 rgb = specColor * half(rimAlpha + lineAlpha + glazeAlpha) + uTint.rgb * half(coreAlpha + rim * 0.08);
    half a = half(clamp(coreAlpha + rimAlpha + lineAlpha + glazeAlpha, 0.0, 0.55));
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
        tint: Color,
    ): ShaderBrush? = runCatching {
        shader.setFloatUniform("uSize", width.coerceAtLeast(1f), height.coerceAtLeast(1f))
        shader.setFloatUniform("uRadius", radiusPx.coerceAtLeast(1f))
        shader.setFloatUniform("uLightShift", lightShift)
        shader.setFloatUniform("uPress", pressFraction.coerceIn(0f, 1f))
        shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
        shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)
        ShaderBrush(shader)
    }.getOrNull()
}

/**
 * Core reusable optical glass primitive supporting:
 * - Real API 31+ `RenderEffect` backdrop blur over internal ambient refraction light wells
 * - Real API 33+ AGSL `RuntimeShader` Fresnel edge refraction & scroll/press specular shift
 * - Crisp multi-layer `FROSTED_STATIC` fallback for API 29–30, Balanced/Eco, Reduce Motion, or software GPUs
 * - Multi-layer shadows and physical spring press compression
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = AetherShapes.card,
    cornerRadiusDp: Dp = 24.dp,
    elevated: Boolean = false,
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
    val pressScale = if (animatePress) (1f - 0.028f * pressFraction) else 1f

    val resolvedTint = accentTint ?: palette.accent
    val shadowElev = if (elevated) AetherElevation.floating else AetherElevation.card
    val blurRadiusPx = remember(density, elevated) {
        with(density) { (if (elevated) 14.dp else 10.dp).toPx() }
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
    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            if (accentTint != null) accentTint.copy(alpha = if (palette.isDark) 0.45f else 0.38f)
            else palette.glassBorderTop,
            palette.glassBorderBottom,
        ),
    )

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
            .shadow(
                elevation = if (palette.isDark) shadowElev else shadowElev * 0.85f,
                shape = shape,
                ambientColor = palette.glassShadowColor,
                spotColor = if (accentTint != null && !palette.isDark) {
                    accentTint.copy(alpha = 0.24f)
                } else {
                    palette.glassShadowColor
                },
            )
            .clip(shape)
            .then(
                if (!useRichLayers) {
                    // Flattened FROSTED_STATIC fast path: single node with zero extra matchParentSize children
                    Modifier
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(palette.glassFillTop, palette.glassFillBottom),
                            ),
                        )
                        .border(
                            width = if (elevated) 1.15.dp else 0.9.dp,
                            brush = borderBrush,
                            shape = shape,
                        )
                        .drawBehind {
                            val glazeH = (size.height * 0.36f).coerceAtMost(96.dp.toPx())
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        palette.glassSpecularTop.copy(
                                            alpha = (palette.glassSpecularTop.alpha * (1f + pressFraction * 0.3f)).coerceAtMost(1f),
                                        ),
                                        Color.Transparent,
                                    ),
                                    startY = 0f,
                                    endY = glazeH,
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
            // Layer 1: Internal optical refraction blur bed (never captures outside apps)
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
                                    listOf(palette.glassFillTop, palette.glassFillBottom),
                                ),
                            )
                            val shiftX = kotlin.math.sin(lightShift.toDouble()).toFloat() * 0.14f
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        resolvedTint.copy(alpha = if (palette.isDark) 0.18f else 0.11f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(w * (0.20f + shiftX), h * 0.14f),
                                    radius = w.coerceAtLeast(h) * 0.85f,
                                ),
                            )
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.ambientOrbSecondary.copy(alpha = if (palette.isDark) 0.22f else 0.20f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(w * (0.86f - shiftX), h * 0.88f),
                                    radius = w.coerceAtLeast(h) * 0.72f,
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
                                colors = listOf(palette.glassFillTop, palette.glassFillBottom),
                            ),
                        ),
                )
            }

            // Layer 2: AGSL RuntimeShader optical bevel & specular refraction (API 33+ High)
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
                                tint = resolvedTint,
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
                            val glazeH = (size.height * 0.36f).coerceAtMost(96.dp.toPx())
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        palette.glassSpecularTop.copy(
                                            alpha = (palette.glassSpecularTop.alpha * (1f + pressFraction * 0.3f)).coerceAtMost(1f),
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

            // Layer 3: Precision hairline optical rim border
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = if (elevated) 1.15.dp else 0.9.dp,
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
