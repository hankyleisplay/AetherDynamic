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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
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
        dampingRatio = 0.66f,
        stiffness = 250f,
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

/** 展開 / 收合非對稱彈簧：展開俐落帶Q彈，收回更柔和且具有明顯 Apple 回彈感 */
fun <T> islandMorphSpringSpec(style: AnimationStyle, expanding: Boolean): SpringSpec<T> =
    if (expanding) {
        when (style) {
            AnimationStyle.IOS_SPRING -> spring(dampingRatio = 0.66f, stiffness = 240f)
            AnimationStyle.ELASTIC_JELLY -> spring(dampingRatio = 0.52f, stiffness = 195f)
            AnimationStyle.SNAPPY -> spring(dampingRatio = 0.80f, stiffness = 420f)
        }
    } else {
        when (style) {
            AnimationStyle.IOS_SPRING -> spring(dampingRatio = 0.58f, stiffness = 185f)
            AnimationStyle.ELASTIC_JELLY -> spring(dampingRatio = 0.48f, stiffness = 155f)
            AnimationStyle.SNAPPY -> spring(dampingRatio = 0.72f, stiffness = 340f)
        }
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
        val rimAlpha = if (expanded) 0.14f else 0.08f
        IslandVisualPalette(
            fillBrush = Brush.verticalGradient(
                listOf(Color(0xFF000000), Color(0xFF000000))
            ),
            borderBrush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = rimAlpha),
                    Color.White.copy(alpha = rimAlpha * 0.45f),
                )
            ),
            glowColor = Color.Black,
            solidFallback = Color.Black,
        )
    }

    IslandThemeStyle.DYNAMIC_GLOW -> {
        // 純黑 OLED 核心，移除生硬的中央色塊；僅在展開時於頂緣保留極淡微光折射
        val topSheen = if (expanded) accentColor.copy(alpha = 0.075f) else Color.Black
        IslandVisualPalette(
            fillBrush = Brush.verticalGradient(
                listOf(topSheen, Color(0xFF000000), Color(0xFF000000))
            ),
            borderBrush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (expanded) 0.10f else 0.05f),
                    Color.White.copy(alpha = 0.03f),
                )
            ),
            glowColor = accentColor,
            solidFallback = Color.Black,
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
                    accentColor.copy(alpha = 0.36f + 0.18f * glowPulse),
                    Color(0x884CC9F0),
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
 * Apple Intelligence 風格流光環邊框：
 * 使用柔和 5 色旋轉 sweepGradient 搭配極淡外暈與俐落細光線，維持純黑 OLED 高級感。
 */
@Composable
fun AppleAmbientAuraBorder(
    color: Color,
    cornerRadius: Dp,
    enabled: Boolean,
    intensity: Float = 0.7f,
    topCornerRadius: Dp = cornerRadius,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val transition = rememberInfiniteTransition(label = "appleAura")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "auraAngle",
    )
    val paletteColors = remember(color) {
        val c1 = shiftHue(color, -28f)
        val c2 = lerpColor(color, Color(0xFFFFD6F6), 0.38f)
        val c3 = shiftHue(color, 34f)
        val c4 = lerpColor(shiftHue(color, 72f), Color.White, 0.25f)
        listOf(c1, c2, color, c3, c4, c1)
    }
    val safeBottom = cornerRadius.coerceAtLeast(0.dp)
    val safeTop = topCornerRadius.coerceAtLeast(0.dp)
    val shape = RoundedCornerShape(
        topStart = safeTop,
        topEnd = safeTop,
        bottomStart = safeBottom,
        bottomEnd = safeBottom,
    )
    Canvas(
        modifier = modifier
            .clip(shape)
            .graphicsLayer {
                // 保持座標中心旋轉色環而不歪斜圓角框
            },
    ) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rad = Math.toRadians(angle.toDouble())
        val dx = (cos(rad) * 14f).toFloat()
        val dy = (sin(rad) * 14f).toFloat()
        val topCr = CornerRadius(safeTop.toPx(), safeTop.toPx())
        val bottomCr = CornerRadius(safeBottom.toPx(), safeBottom.toPx())
        val sweepBrush = Brush.sweepGradient(
            colors = paletteColors,
            center = Offset(cx + dx, cy + dy),
        )
        val outerPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    topLeftCornerRadius = topCr,
                    topRightCornerRadius = topCr,
                    bottomRightCornerRadius = bottomCr,
                    bottomLeftCornerRadius = bottomCr,
                )
            )
        }
        // 外層柔暈
        drawPath(
            path = outerPath,
            brush = sweepBrush,
            alpha = (0.20f * intensity).coerceIn(0f, 1f),
            style = Stroke(width = 3.2.dp.toPx()),
        )
        // 內層俐落細虹彩光邊
        val hairlinePx = 1.25.dp.toPx()
        val half = hairlinePx / 2f
        val innerPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = half,
                    top = half,
                    right = (size.width - half).coerceAtLeast(half),
                    bottom = (size.height - half).coerceAtLeast(half),
                    topLeftCornerRadius = topCr,
                    topRightCornerRadius = topCr,
                    bottomRightCornerRadius = bottomCr,
                    bottomLeftCornerRadius = bottomCr,
                )
            )
        }
        drawPath(
            path = innerPath,
            brush = sweepBrush,
            alpha = (0.85f * intensity).coerceIn(0f, 1f),
            style = Stroke(width = hairlinePx),
        )
    }
}

/**
 * 擬真 iPhone Dynamic Island TrueDepth 前鏡頭玻璃質感。
 */
@Composable
fun IosCameraLens(
    size: Dp = 11.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        if (this.size.width <= 1f || this.size.height <= 1f) return@Canvas
        val r = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        // 深黑底圈
        drawCircle(color = Color(0xFF06080E), radius = r, center = center)
        // 內層藍寶石鍍膜微圈
        drawCircle(
            color = Color(0xFF0D1930),
            radius = r * 0.78f,
            center = center,
            style = Stroke(width = (r * 0.24f).coerceAtLeast(0.8f)),
        )
        // 鏡頭中心深孔
        drawCircle(color = Color(0xFF020408), radius = r * 0.48f, center = center)
        // 左上角微小鏡面反光
        drawCircle(
            color = Color(0x664C78C8),
            radius = r * 0.22f,
            center = Offset(center.x - r * 0.26f, center.y - r * 0.26f),
        )
    }
}

/**
 * 與 iOS Dynamic Island 一致的原生狀態指示燈：
 * 精準 5.5dp 實心圓點、緊緻柔和 2dp 微暈、輕微呼吸透明度（無雷達擴散圈）。
 */
@Composable
fun IosIndicatorDot(
    color: Color,
    size: Dp = 5.5.dp,
    visible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val transition = rememberInfiniteTransition(label = "iosDotBreath")
    val alpha by transition.animateFloat(
        initialValue = 0.84f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "iosDotAlpha",
    )
    Canvas(modifier = modifier.size(size + 4.dp)) {
        if (this.size.width <= 1f || this.size.height <= 1f) return@Canvas
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val coreR = size.toPx() / 2f
        val haloR = coreR + 2.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.42f * alpha), Color.Transparent),
                center = center,
                radius = haloR,
            ),
            radius = haloR,
            center = center,
        )
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = coreR,
            center = center,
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
    expanding: Boolean = true,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(contentKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = islandMorphSpringSpec(animationStyle, expanding = expanding))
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
