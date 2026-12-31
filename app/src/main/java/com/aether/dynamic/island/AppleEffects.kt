package com.aether.dynamic.island

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** 依使用者選擇的物理曲線回傳 Apple 級彈簧動畫規格 */
fun <T> islandSpringSpec(style: AnimationStyle): SpringSpec<T> = when (style) {
    AnimationStyle.IOS_SPRING -> spring(
        dampingRatio = 0.74f,
        stiffness = 360f,
    )
    AnimationStyle.ELASTIC_JELLY -> spring(
        dampingRatio = 0.56f,
        stiffness = 285f,
    )
    AnimationStyle.SNAPPY -> spring(
        dampingRatio = 0.90f,
        stiffness = 560f,
    )
}

/** 計算膠囊底色與邊框色彩組合 */
data class IslandVisualPalette(
    val fillBrush: Brush,
    val borderBrush: Brush,
    val glowColor: Color,
    val solidFallback: Color,
)

fun resolveIslandPalette(
    themeStyle: IslandThemeStyle,
    accentColor: Color,
    expanded: Boolean,
    edgeGlowEnabled: Boolean,
    glowPulse: Float,
): IslandVisualPalette = when (themeStyle) {
    IslandThemeStyle.APPLE_OLED -> {
        val rimTopAlpha = if (edgeGlowEnabled) (0.28f + 0.16f * glowPulse) else 0.18f
        val rimBottomAlpha = if (expanded) 0.12f else 0.08f
        val rimAccent = if (edgeGlowEnabled) accentColor.copy(alpha = 0.30f * glowPulse) else Color.White.copy(alpha = 0.08f)
        IslandVisualPalette(
            fillBrush = Brush.verticalGradient(
                listOf(Color(0xFF000000), Color(0xFF020203))
            ),
            borderBrush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = rimTopAlpha),
                    rimAccent,
                    Color.White.copy(alpha = rimBottomAlpha),
                )
            ),
            glowColor = if (edgeGlowEnabled) accentColor else Color.White,
            solidFallback = Color.Black,
        )
    }

    IslandThemeStyle.DYNAMIC_GLOW -> {
        IslandVisualPalette(
            fillBrush = Brush.verticalGradient(
                listOf(
                    Color(0xFF040507),
                    accentColor.copy(alpha = if (expanded) 0.22f else 0.16f),
                    Color(0xFF030406),
                )
            ),
            borderBrush = Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = 0.72f + 0.22f * glowPulse),
                    Color.White.copy(alpha = 0.35f),
                    accentColor.copy(alpha = 0.48f + 0.25f * glowPulse),
                )
            ),
            glowColor = accentColor,
            solidFallback = Color(0xFF050608),
        )
    }

    IslandThemeStyle.AETHER_GLASS -> {
        IslandVisualPalette(
            fillBrush = Brush.verticalGradient(
                listOf(
                    Color(0xEE183346),
                    Color(0xF20B1726),
                    Color(0xF5050B14),
                )
            ),
            borderBrush = Brush.linearGradient(
                listOf(
                    Color(0xCCE0F9FF),
                    accentColor.copy(alpha = 0.42f + 0.22f * glowPulse),
                    Color(0x994CC9F0),
                )
            ),
            glowColor = accentColor,
            solidFallback = Color(0xEE0B1726),
        )
    }
}

/**
 * 在主膠囊與右側衛星圓球之間繪製 Apple 液態金屬凹橋（Metaball Bridge）。
 * 當 splitFraction 從 0f（黏合）過渡到 1f（完全分離）時，橋梁會先拉長再細化斷開。
 */
@Composable
fun MetaballBridgeCanvas(
    splitFraction: Float,
    gapPx: Float,
    heightPx: Float,
    color: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    if (splitFraction <= 0.01f || splitFraction >= 0.92f) return
    val neckStrength = (1f - splitFraction).coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val h = heightPx.coerceAtLeast(1f)
        val w = gapPx.coerceAtLeast(1f)
        val cy = size.height / 2f
        val halfH = (h / 2f) * 0.90f
        val waist = halfH * (0.12f + 0.66f * neckStrength * neckStrength)
        val path = Path().apply {
            moveTo(-4f, cy - halfH)
            cubicTo(
                w * 0.28f, cy - halfH,
                w * 0.32f, cy - waist,
                w * 0.50f, cy - waist,
            )
            cubicTo(
                w * 0.68f, cy - waist,
                w * 0.72f, cy - halfH,
                w + 4f, cy - halfH,
            )
            lineTo(w + 4f, cy + halfH)
            cubicTo(
                w * 0.72f, cy + halfH,
                w * 0.68f, cy + waist,
                w * 0.50f, cy + waist,
            )
            cubicTo(
                w * 0.32f, cy + waist,
                w * 0.28f, cy + halfH,
                -4f, cy + halfH,
            )
            close()
        }
        drawPath(path = path, color = color)
        drawPath(
            path = path,
            color = borderColor.copy(alpha = borderColor.alpha * neckStrength * 0.5f),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

/**
 * 動態邊緣微光掃描效果（Edge Glow LED 脈衝）。
 */
@Composable
fun EdgeGlowHalo(
    color: Color,
    cornerRadius: Dp,
    enabled: Boolean,
    intensity: Float = 0.45f,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val transition = rememberInfiniteTransition(label = "edgeGlow")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "glowAngle",
    )
    val shape = RoundedCornerShape(cornerRadius)
    Canvas(
        modifier = modifier.clip(shape),
    ) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val rad = Math.toRadians(angle.toDouble())
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = maxOf(size.width, size.height) * 0.65f
        val start = Offset(
            cx + (cos(rad) * radius).toFloat(),
            cy + (sin(rad) * radius).toFloat(),
        )
        val end = Offset(
            cx - (cos(rad) * radius).toFloat(),
            cy - (sin(rad) * radius).toFloat(),
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    color.copy(alpha = intensity * 0.9f),
                    Color.Transparent,
                    color.copy(alpha = intensity * 0.35f),
                    Color.Transparent,
                ),
                start = start,
                end = end,
            ),
            style = Stroke(width = 2.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                cornerRadius.toPx(),
                cornerRadius.toPx(),
            ),
        )
    }
}

/**
 * Apple 6 柱和諧音訊波形：
 * 多頻率相位差自然起伏；彩色模式會隨封面主色做色相位移漸層；暫停時平滑收為圓點。
 */
@Composable
fun AppleWaveform(
    playing: Boolean,
    accentColor: Color,
    multicolor: Boolean,
    scale: Float = 1f,
    barHeightDp: Float = 16f,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "appleWaveform")
    val playAmount by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "waveformPlay",
    )
    val barCount = 6
    val durations = remember { listOf(420, 560, 380, 620, 470, 530) }
    val mins = remember { listOf(0.24f, 0.30f, 0.20f, 0.34f, 0.22f, 0.28f) }
    val maxs = remember { listOf(0.76f, 1.00f, 0.88f, 0.96f, 0.80f, 0.68f) }

    val colors = remember(accentColor, multicolor) {
        if (!multicolor) {
            List(barCount) { Color.White.copy(alpha = 0.92f) }
        } else {
            val secondary = shiftHue(accentColor, 38f)
            val tertiary = shiftHue(accentColor, -34f)
            listOf(
                accentColor,
                lerpColor(accentColor, secondary, 0.45f),
                secondary,
                lerpColor(secondary, tertiary, 0.5f),
                tertiary,
                lerpColor(tertiary, accentColor, 0.4f),
            )
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy((2.2f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.height((barHeightDp * scale).dp),
    ) {
        for (i in 0 until barCount) {
            val raw by transition.animateFloat(
                initialValue = mins[i],
                targetValue = maxs[i],
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = durations[i],
                        delayMillis = i * 65,
                        easing = FastOutSlowInEasing,
                    ),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "waveBar$i",
            )
            val hFraction = 0.18f + (raw - 0.18f) * playAmount
            Box(
                Modifier
                    .width((2.6f * scale).dp)
                    .height((barHeightDp * scale).dp)
                    .graphicsLayer {
                        scaleY = hFraction.coerceIn(0.16f, 1f)
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .clip(CircleShape)
                    .background(colors[i])
            )
        }
    }
}

/**
 * Apple 圓形進度環（用於充電、下載進度、計時器倒數、藍牙耳機電量）。
 */
@Composable
fun CircularProgressRing(
    progress: Float,
    color: Color,
    trackColor: Color = Color.White.copy(alpha = 0.16f),
    size: Dp = 22.dp,
    strokeWidth: Dp = 2.6.dp,
    indeterminate: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "ringProgress",
    )
    val spinTransition = rememberInfiniteTransition(label = "ringSpin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ringSpinAngle",
    )
    Canvas(modifier = modifier.size(size)) {
        val stroke = strokeWidth.toPx()
        if (this.size.width <= stroke || this.size.height <= stroke) return@Canvas
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        if (indeterminate) {
            drawArc(
                color = color,
                startAngle = spinAngle - 90f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        } else {
            val sweep = 360f * animatedProgress
            if (sweep > 0.5f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
    }
}

/**
 * 呼吸動態指示燈（用於來電、錄音、待機狀態）。
 */
@Composable
fun PulsingLiveDot(
    color: Color,
    size: Dp = 8.dp,
    active: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "pulseDot")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseScale",
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseAlpha",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size * 1.9f),
    ) {
        if (active) {
            Box(
                Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = haloAlpha
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Apple 柔焦切換容器：展開/收合或切換活動時，內容伴隨縮放、淡入與 API 31+ 微模糊清晰化。
 */
@Composable
fun AppleContentTransition(
    contentKey: Any,
    animationStyle: AnimationStyle,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(contentKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = islandSpringSpec(animationStyle))
    }
    val p = progress.value.coerceIn(0f, 1.05f)
    val blurDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ((1f - p.coerceIn(0f, 1f)) * 5.5f).dp
    } else {
        0.dp
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = (0.28f + 0.72f * p.coerceIn(0f, 1f))
                val s = 0.92f + 0.08f * p
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 0.2f)
            }
            .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier),
    ) {
        content()
    }
}

private fun shiftHue(color: Color, degrees: Float): Color {
    val hsv = FloatArray(3)
    val argb = android.graphics.Color.argb(
        (color.alpha * 255).toInt(),
        (color.red * 255).toInt(),
        (color.green * 255).toInt(),
        (color.blue * 255).toInt(),
    )
    android.graphics.Color.colorToHSV(argb, hsv)
    hsv[0] = ((hsv[0] + degrees) % 360f + 360f) % 360f
    hsv[1] = (hsv[1] * 1.05f).coerceIn(0.35f, 0.95f)
    hsv[2] = hsv[2].coerceAtLeast(0.82f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f,
    )
}
