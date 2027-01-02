package com.aether.dynamic.island

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aether.dynamic.ui.LiquidGlassMaterialConfig
import com.aether.dynamic.ui.LocalLiquidGlassConfig

/** Active rendering backend for the cross-app Dynamic Island optical engine. */
enum class IslandGlassBackend {
    /** API 33+ hardware-accelerated AGSL SDF material & smooth-union metaball fusion. */
    AGSL_OPTICAL,

    /** Safe Canvas/Brush + cubic Bezier fallback for API < 33, Balanced/Eco, Reduce Motion, or shader error. */
    CANVAS_FALLBACK,
}

/**
 * Pure JVM-testable selector for the Dynamic Island glass rendering backend.
 *
 * Cross-app security boundary: Android isolates pixels belonging to other applications.
 * AetherDynamic never uses `MediaProjection`, Accessibility screenshots, root, or hidden APIs
 * to capture screen contents outside its own windows. On cross-app overlay surfaces this engine
 * renders analytical AGSL optical materials plus legal local lensing strictly over AetherDynamic's
 * own expanded album art bitmap.
 */
fun resolveIslandGlassBackend(
    sdkInt: Int,
    renderTier: RenderTier,
    isReduceMotion: Boolean,
    isSoftwareRenderer: Boolean,
    shaderFailed: Boolean = false,
): IslandGlassBackend = if (
    sdkInt >= 33 &&
    renderTier == RenderTier.HIGH &&
    !isReduceMotion &&
    !isSoftwareRenderer &&
    !shaderFailed
) {
    IslandGlassBackend.AGSL_OPTICAL
} else {
    IslandGlassBackend.CANVAS_FALLBACK
}

/**
 * AGSL SDF capsule material (API 33+) supporting independent top/bottom corner radii
 * (for flush status-bar-top pills and floating capsules alike), gradient normals, optical edge
 * thickness, Fresnel rim, directional specular, and restrained activity ambient tint.
 */
private const val ISLAND_CAPSULE_AGSL = """
uniform float2 uSize;
uniform float uTopRadius;
uniform float uBottomRadius;
uniform float uThickness;
uniform float uFresnel;
uniform float uSpecular;
uniform float uInnerAmbient;
uniform float uTopSpecular;
uniform float uIsIdle;
uniform float uExpanded;
uniform half4 uAccent;

float sdRoundBoxCorners(float2 p, float2 b, float rTop, float rBottom) {
    float r = (p.y < 0.0) ? rTop : rBottom;
    float2 q = abs(p) - b + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 capsuleNormal(float2 p, float2 halfSize, float rTop, float rBottom) {
    float eps = 1.5;
    float dx = sdRoundBoxCorners(p + float2(eps, 0.0), halfSize, rTop, rBottom) -
        sdRoundBoxCorners(p - float2(eps, 0.0), halfSize, rTop, rBottom);
    float dy = sdRoundBoxCorners(p + float2(0.0, eps), halfSize, rTop, rBottom) -
        sdRoundBoxCorners(p - float2(0.0, eps), halfSize, rTop, rBottom);
    return normalize(float2(dx, dy) + float2(0.0001, 0.0001));
}

half4 main(float2 coord) {
    float2 safeSize = max(uSize, float2(2.0, 2.0));
    float2 halfSize = safeSize * 0.5;
    float2 p = coord - halfSize;
    float maxR = min(halfSize.x, halfSize.y);
    float rTop = clamp(uTopRadius, 1.0, maxR);
    float rBottom = clamp(uBottomRadius, 1.0, maxR);
    float dist = sdRoundBoxCorners(p, halfSize, rTop, rBottom);
    if (dist > 1.0) {
        return half4(0.0);
    }

    float edgeDist = max(-dist, 0.0);
    float thickness = clamp(uThickness, 5.0, maxR * 1.15);
    float bevel = pow(clamp(smoothstep(thickness, 0.0, edgeDist), 0.0, 1.0), 1.65);
    float2 grad = capsuleNormal(p, halfSize, rTop, rBottom);

    float normX = coord.x / safeSize.x;
    float normY = coord.y / safeSize.y;

    // Restrained activity ambient depth (no loud neon wash)
    float ambient = 0.0;
    if (uIsIdle < 0.5 && uInnerAmbient > 0.005) {
        float w1 = smoothstep(0.85, 0.0, distance(float2(normX, normY), float2(0.18, 0.16)));
        float w2 = smoothstep(0.75, 0.0, distance(float2(normX, normY), float2(0.86, 0.88)));
        ambient = (w1 * 0.72 + w2 * 0.36) * uInnerAmbient * (uExpanded > 0.5 ? 0.92 : 0.70);
    }

    // Optical Fresnel rim + directional overhead specular
    float fresnelRim = pow(clamp(1.0 - smoothstep(0.0, thickness * 0.75, edgeDist), 0.0, 1.0), 2.1) *
        uFresnel * (uExpanded > 0.5 ? 0.22 : 0.16);
    float hairline = (1.0 - smoothstep(0.0, 1.8, edgeDist)) *
        (0.14 + 0.16 * clamp(-grad.y, 0.0, 1.0)) * (0.65 + 0.35 * uSpecular);
    float topGlaze = smoothstep(0.46, 0.0, normY) * uTopSpecular * (0.35 + 0.65 * uSpecular) * 0.38;

    float z = sqrt(max(1.0 - bevel * bevel, 0.08));
    float3 n3 = normalize(float3(grad * bevel, z));
    float spec = pow(max(dot(n3, normalize(float3(-0.28, -0.78, 0.56))), 0.0), 12.0) *
        uSpecular * (0.12 + 0.18 * bevel);

    half3 neutralSpec = half3(0.95, 0.97, 1.0);
    half3 rgb = uAccent.rgb * half(ambient) + neutralSpec * half(fresnelRim + hairline + topGlaze + spec);
    half alpha = half(clamp(ambient + fresnelRim + hairline + topGlaze + spec, 0.0, 0.42));
    return half4(clamp(rgb, half3(0.0), half3(1.0)), alpha);
}
"""

/**
 * AGSL local optical lens shader (API 33+) applied strictly to AetherDynamic's own
 * expanded music album art bitmap inside the Dynamic Island overlay.
 */
private const val ISLAND_ALBUM_ART_AGSL = """
uniform shader uArt;
uniform float2 uSize;
uniform float uRefraction;
uniform float uDispersion;

half4 main(float2 coord) {
    float2 safeSize = max(uSize, float2(2.0, 2.0));
    float2 uv = coord / safeSize;
    float2 centered = uv - float2(0.5, 0.5);
    float dist = length(centered);
    float edgeLens = smoothstep(0.18, 0.72, dist);
    float2 dir = (dist > 0.001) ? (centered / dist) : float2(0.0, 0.0);
    float shiftPx = edgeLens * uRefraction * 18.0;
    float dispPx = edgeLens * uDispersion * 3.0;

    float2 basePos = clamp(coord - dir * shiftPx, float2(0.5), safeSize - float2(0.5));
    float2 posR = clamp(basePos + dir * dispPx, float2(0.5), safeSize - float2(0.5));
    float2 posB = clamp(basePos - dir * dispPx, float2(0.5), safeSize - float2(0.5));

    half4 cR = uArt.eval(posR);
    half4 cG = uArt.eval(basePos);
    half4 cB = uArt.eval(posB);
    float vignette = 1.0 - smoothstep(0.45, 0.92, dist) * 0.24;
    half3 rgb = half3(cR.r, cG.g, cB.b) * half(vignette);
    return half4(rgb, cG.a);
}
"""

/**
 * AGSL polynomial smooth-union (`smin`) metaball fluid bridge (API 33+).
 * Renders seamlessly inside the exact `MetaballBridgeCanvas` bounds (`gapPx` x `heightPx`)
 * so touch hitboxes (`CollapsedTouchProxyView` and `onSecondaryLeftPx`) remain 100% consistent.
 */
private const val ISLAND_METABALL_AGSL = """
uniform float2 uSize;
uniform float uSplit;
uniform half4 uFillColor;
uniform half4 uBorderColor;

float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

half4 main(float2 coord) {
    float2 safeSize = max(uSize, float2(2.0, 2.0));
    float h = safeSize.y;
    float r = h * 0.48;
    float cy = h * 0.5;
    // Left pill right hemisphere center sits slightly outside left edge; right satellite circle sits near right edge
    float leftOffset = -r * (0.62 + uSplit * 0.26);
    float rightOffset = safeSize.x + r * (0.62 + uSplit * 0.26);

    float dLeft = length(coord - float2(leftOffset, cy)) - r;
    float dRight = length(coord - float2(rightOffset, cy)) - r;
    float smoothK = r * mix(1.18, 0.42, clamp(uSplit, 0.0, 1.0));
    float d = smin(dLeft, dRight, smoothK);

    float fillAlpha = 1.0 - smoothstep(-1.0, 1.0, d);
    if (fillAlpha <= 0.001) {
        return half4(0.0);
    }
    float rim = (1.0 - smoothstep(0.0, 2.0, abs(d))) * (1.0 - clamp(uSplit, 0.0, 1.0) * 0.55);
    half3 rgb = mix(uFillColor.rgb, uBorderColor.rgb, half(rim * uBorderColor.a));
    half alpha = half(clamp(fillAlpha * uFillColor.a, 0.0, 1.0));
    return half4(rgb * alpha, alpha);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object IslandGlassShadersApi33 {
    fun createCapsuleShader(): RuntimeShader? = runCatching { RuntimeShader(ISLAND_CAPSULE_AGSL) }.getOrNull()
    fun createMetaballShader(): RuntimeShader? = runCatching { RuntimeShader(ISLAND_METABALL_AGSL) }.getOrNull()
    fun createAlbumArtShader(): RuntimeShader? = runCatching { RuntimeShader(ISLAND_ALBUM_ART_AGSL) }.getOrNull()

    fun capsuleBrush(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        topRadiusPx: Float,
        bottomRadiusPx: Float,
        thicknessPx: Float,
        config: LiquidGlassMaterialConfig,
        innerAmbientAlpha: Float,
        topSpecularAlpha: Float,
        isIdle: Boolean,
        expanded: Boolean,
        accent: Color,
    ): ShaderBrush? = runCatching {
        shader.setFloatUniform("uSize", width.coerceAtLeast(2f), height.coerceAtLeast(2f))
        shader.setFloatUniform("uTopRadius", topRadiusPx.coerceAtLeast(1f))
        shader.setFloatUniform("uBottomRadius", bottomRadiusPx.coerceAtLeast(1f))
        shader.setFloatUniform("uThickness", thicknessPx.coerceAtLeast(4f))
        shader.setFloatUniform("uFresnel", config.fresnelIntensity)
        shader.setFloatUniform("uSpecular", config.specularIntensity)
        shader.setFloatUniform("uInnerAmbient", innerAmbientAlpha)
        shader.setFloatUniform("uTopSpecular", topSpecularAlpha)
        shader.setFloatUniform("uIsIdle", if (isIdle) 1f else 0f)
        shader.setFloatUniform("uExpanded", if (expanded) 1f else 0f)
        shader.setFloatUniform("uAccent", accent.red, accent.green, accent.blue, accent.alpha)
        ShaderBrush(shader)
    }.getOrNull()

    fun metaballBrush(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        splitFraction: Float,
        fillColor: Color,
        borderColor: Color,
    ): ShaderBrush? = runCatching {
        shader.setFloatUniform("uSize", width.coerceAtLeast(2f), height.coerceAtLeast(2f))
        shader.setFloatUniform("uSplit", splitFraction.coerceIn(0f, 1f))
        shader.setFloatUniform("uFillColor", fillColor.red, fillColor.green, fillColor.blue, fillColor.alpha)
        shader.setFloatUniform("uBorderColor", borderColor.red, borderColor.green, borderColor.blue, borderColor.alpha)
        ShaderBrush(shader)
    }.getOrNull()

    fun albumArtEffect(
        shader: RuntimeShader,
        width: Float,
        height: Float,
        blurRadiusPx: Float,
        config: LiquidGlassMaterialConfig,
    ): androidx.compose.ui.graphics.RenderEffect? = runCatching {
        shader.setFloatUniform("uSize", width.coerceAtLeast(2f), height.coerceAtLeast(2f))
        shader.setFloatUniform("uRefraction", config.refractionStrength)
        shader.setFloatUniform("uDispersion", config.chromaticDispersion)
        val lensEffect = RenderEffect.createRuntimeShaderEffect(shader, "uArt")
        val combined = if (blurRadiusPx > 0.5f) {
            val blur = RenderEffect.createBlurEffect(blurRadiusPx, blurRadiusPx, Shader.TileMode.CLAMP)
            RenderEffect.createChainEffect(lensEffect, blur)
        } else {
            lensEffect
        }
        combined.asComposeRenderEffect()
    }.getOrNull()
}

/**
 * Shared Dynamic Island optical surface used on BOTH the primary capsule and `SecondarySatelliteBubble`.
 * Switches cleanly between API 33+ AGSL SDF material and the existing Canvas fallback.
 */
@Composable
fun IslandOpticalSurface(
    accentColor: Color,
    expanded: Boolean,
    isIdle: Boolean,
    topCornerRadiusDp: Dp,
    bottomCornerRadiusDp: Dp,
    innerAmbientAlpha: Float,
    topSpecularAlpha: Float,
    performanceProfile: DevicePerformanceProfile,
    modifier: Modifier = Modifier,
    materialConfig: LiquidGlassMaterialConfig = LocalLiquidGlassConfig.current,
) {
    val density = LocalDensity.current
    val safeConfig = remember(materialConfig) { materialConfig.clamped() }
    val isSoftwareRenderer = remember { DevicePerformanceProfile.isSoftwareRendererDevice() }
    var shaderFailed by remember(performanceProfile.effectiveTier) { mutableStateOf(false) }
    val backend = resolveIslandGlassBackend(
        sdkInt = Build.VERSION.SDK_INT,
        renderTier = performanceProfile.effectiveTier,
        isReduceMotion = performanceProfile.isReduceMotion,
        isSoftwareRenderer = isSoftwareRenderer,
        shaderFailed = shaderFailed,
    )
    val shader = remember(backend) {
        if (backend == IslandGlassBackend.AGSL_OPTICAL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            IslandGlassShadersApi33.createCapsuleShader().also {
                if (it == null) shaderFailed = true
            }
        } else {
            null
        }
    }

    if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val topRadiusPx = with(density) { topCornerRadiusDp.toPx() }
        val bottomRadiusPx = with(density) { bottomCornerRadiusDp.toPx() }
        val thicknessPx = with(density) { safeConfig.opticalThickness.dp.toPx() }
        Canvas(
            modifier = modifier.drawWithCache {
                val brush = IslandGlassShadersApi33.capsuleBrush(
                    shader = shader,
                    width = size.width,
                    height = size.height,
                    topRadiusPx = topRadiusPx,
                    bottomRadiusPx = bottomRadiusPx,
                    thicknessPx = thicknessPx,
                    config = safeConfig,
                    innerAmbientAlpha = innerAmbientAlpha,
                    topSpecularAlpha = topSpecularAlpha,
                    isIdle = isIdle,
                    expanded = expanded,
                    accent = accentColor,
                )
                onDrawBehind {
                    if (brush != null) {
                        drawRect(brush = brush)
                    } else {
                        shaderFailed = true
                    }
                }
            },
        ) {}
    } else {
        IslandLiquidGlassOverlay(
            accentColor = accentColor,
            expanded = expanded,
            isIdle = isIdle,
            innerAmbientAlpha = innerAmbientAlpha,
            topSpecularAlpha = topSpecularAlpha,
            modifier = modifier,
        )
    }
}

/**
 * Dual-activity fluid fusion bridge using GPU SDF polynomial smooth union on API 33+ High tier,
 * falling back seamlessly to cubic Bezier [MetaballBridgeCanvas] on lower tiers/APIs.
 */
@Composable
fun IslandMetaballBridge(
    splitFraction: Float,
    gapPx: Float,
    heightPx: Float,
    color: Color,
    borderColor: Color,
    performanceProfile: DevicePerformanceProfile,
    modifier: Modifier = Modifier,
) {
    if (splitFraction <= 0.01f || splitFraction >= 0.92f) return
    val isSoftwareRenderer = remember { DevicePerformanceProfile.isSoftwareRendererDevice() }
    var shaderFailed by remember(performanceProfile.effectiveTier) { mutableStateOf(false) }
    val backend = resolveIslandGlassBackend(
        sdkInt = Build.VERSION.SDK_INT,
        renderTier = performanceProfile.effectiveTier,
        isReduceMotion = performanceProfile.isReduceMotion,
        isSoftwareRenderer = isSoftwareRenderer,
        shaderFailed = shaderFailed,
    )
    val shader = remember(backend) {
        if (backend == IslandGlassBackend.AGSL_OPTICAL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            IslandGlassShadersApi33.createMetaballShader().also {
                if (it == null) shaderFailed = true
            }
        } else {
            null
        }
    }

    if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Canvas(
            modifier = modifier.drawWithCache {
                val brush = IslandGlassShadersApi33.metaballBrush(
                    shader = shader,
                    width = size.width,
                    height = size.height,
                    splitFraction = splitFraction,
                    fillColor = color,
                    borderColor = borderColor,
                )
                onDrawBehind {
                    if (brush != null) {
                        drawRect(brush = brush)
                    } else {
                        shaderFailed = true
                    }
                }
            },
        ) {}
    } else {
        MetaballBridgeCanvas(
            splitFraction = splitFraction,
            gapPx = gapPx,
            heightPx = heightPx,
            color = color,
            borderColor = borderColor,
            modifier = modifier,
        )
    }
}

/**
 * Applies legal local optical lensing + blur strictly to AetherDynamic's own expanded album art.
 * Falls back to standard Compose `Modifier.blur` on API 31–32 or scrim-only on API 29–30.
 */
@Composable
fun Modifier.islandAlbumArtOpticalEffect(
    performanceProfile: DevicePerformanceProfile,
    materialConfig: LiquidGlassMaterialConfig = LocalLiquidGlassConfig.current,
): Modifier {
    if (!performanceProfile.allowBlur || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return this
    }
    val density = LocalDensity.current
    val safeConfig = remember(materialConfig) { materialConfig.clamped() }
    val isSoftwareRenderer = remember { DevicePerformanceProfile.isSoftwareRendererDevice() }
    var shaderFailed by remember(performanceProfile.effectiveTier) { mutableStateOf(false) }
    val backend = resolveIslandGlassBackend(
        sdkInt = Build.VERSION.SDK_INT,
        renderTier = performanceProfile.effectiveTier,
        isReduceMotion = performanceProfile.isReduceMotion,
        isSoftwareRenderer = isSoftwareRenderer,
        shaderFailed = shaderFailed,
    )
    if (backend == IslandGlassBackend.AGSL_OPTICAL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember {
            IslandGlassShadersApi33.createAlbumArtShader().also {
                if (it == null) shaderFailed = true
            }
        }
        if (shader != null) {
            val blurPx = with(density) { (safeConfig.blurRadiusDp * 2.1f).coerceIn(8f, 52f).dp.toPx() }
            return this.graphicsLayer {
                val eff = IslandGlassShadersApi33.albumArtEffect(
                    shader = shader,
                    width = size.width,
                    height = size.height,
                    blurRadiusPx = blurPx,
                    config = safeConfig,
                )
                if (eff != null) {
                    renderEffect = eff
                } else {
                    shaderFailed = true
                }
            }
        }
    }
    return this.blur(38.dp)
}
