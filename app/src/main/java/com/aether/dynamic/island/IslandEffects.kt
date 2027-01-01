package com.aether.dynamic.island

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 依使用者選擇的物理曲線回傳流體彈簧動畫規格 */
fun <T> islandSpringSpec(
    style: AnimationStyle,
    stiffnessScale: Float = 1f,
): SpringSpec<T> {
    val s = stiffnessScale.coerceIn(0.9f, 1.25f)
    return when (style) {
        AnimationStyle.FLUID_SPRING -> spring(
            dampingRatio = 0.72f,
            stiffness = 300f * s,
        )
        AnimationStyle.ELASTIC_JELLY -> spring(
            dampingRatio = 0.62f,
            stiffness = 285f * s,
        )
        AnimationStyle.SNAPPY -> spring(
            dampingRatio = 0.92f,
            stiffness = 560f * s,
        )
    }
}

/** 展開 / 收合非對稱彈簧：收合採高阻尼平滑收攏，避免 animateContentSize 過衝裁切膠囊內容 */
fun <T> islandMorphSpringSpec(
    style: AnimationStyle,
    expanding: Boolean,
    stiffnessScale: Float = 1f,
): SpringSpec<T> {
    val s = stiffnessScale.coerceIn(0.9f, 1.25f)
    return if (expanding) {
        when (style) {
            AnimationStyle.FLUID_SPRING -> spring(dampingRatio = 0.78f, stiffness = 360f * s)
            AnimationStyle.ELASTIC_JELLY -> spring(dampingRatio = 0.70f, stiffness = 300f * s)
            AnimationStyle.SNAPPY -> spring(dampingRatio = 0.90f, stiffness = 540f * s)
        }
    } else {
        when (style) {
            AnimationStyle.FLUID_SPRING -> spring(dampingRatio = 0.90f, stiffness = 380f * s)
            AnimationStyle.ELASTIC_JELLY -> spring(dampingRatio = 0.84f, stiffness = 300f * s)
            AnimationStyle.SNAPPY -> spring(dampingRatio = 0.96f, stiffness = 560f * s)
        }
    }
}

/** 計算膠囊底色、鏡面邊框與內部微光強度組合 */
data class IslandVisualPalette(
    val fillBrush: Brush,
    val borderBrush: Brush,
    val glowColor: Color,
    val solidFallback: Color,
    val innerAmbientAlpha: Float = 0f,
    val topSpecularAlpha: Float = 0f,
)

fun resolveIslandPalette(
    themeStyle: IslandThemeStyle,
    accentColor: Color,
    expanded: Boolean,
    edgeGlowEnabled: Boolean,
    glowPulse: Float,
): IslandVisualPalette = when (themeStyle) {
    IslandThemeStyle.OBSIDIAN_OLED -> {
        val fill = if (expanded) {
            Brush.verticalGradient(
                listOf(Color(0xF512151C), Color(0xF807090D), Color(0xFC000000))
            )
        } else {
            Brush.verticalGradient(
                listOf(Color(0xFF000000), Color(0xFF000000))
            )
        }
        val topRim = if (expanded) 0.30f else 0.16f
        IslandVisualPalette(
            fillBrush = fill,
            borderBrush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = topRim),
                    Color.White.copy(alpha = topRim * 0.28f),
                    Color.White.copy(alpha = 0.06f),
                )
            ),
            glowColor = if (edgeGlowEnabled) accentColor else Color.Black,
            solidFallback = Color.Black,
            innerAmbientAlpha = if (expanded) 0.15f else 0.09f,
            topSpecularAlpha = if (expanded) 0.26f else 0.14f,
        )
    }

    IslandThemeStyle.DYNAMIC_GLOW -> {
        val topSheen = if (expanded) {
            lerpColor(Color(0xF210131A), accentColor, 0.10f)
        } else {
            lerpColor(Color(0xFF000000), accentColor, 0.05f)
        }
        IslandVisualPalette(
            fillBrush = Brush.verticalGradient(
                listOf(topSheen, Color(0xF606080C), Color(0xFA000000))
            ),
            borderBrush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (expanded) 0.28f else 0.16f),
                    accentColor.copy(alpha = 0.15f + 0.09f * glowPulse),
                    Color.White.copy(alpha = 0.06f),
                )
            ),
            glowColor = accentColor,
            solidFallback = Color.Black,
            innerAmbientAlpha = if (expanded) 0.21f else 0.12f,
            topSpecularAlpha = if (expanded) 0.28f else 0.16f,
        )
    }

    IslandThemeStyle.AETHER_GLASS -> {
        IslandVisualPalette(
            fillBrush = Brush.verticalGradient(
                listOf(
                    Color(0xE81C222E),
                    Color(0xEE0F131C),
                    Color(0xF4080B12),
                )
            ),
            borderBrush = Brush.verticalGradient(
                listOf(
                    Color(0x66FFFFFF),
                    accentColor.copy(alpha = 0.24f + 0.10f * glowPulse),
                    Color(0x24FFFFFF),
                )
            ),
            glowColor = accentColor,
            solidFallback = Color(0xEE0F141D),
            innerAmbientAlpha = if (expanded) 0.19f else 0.12f,
            topSpecularAlpha = if (expanded) 0.32f else 0.20f,
        )
    }
}

/**
 * 在主膠囊與右側衛星圓球之間繪製液態金屬凹橋（Metaball Bridge）。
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
    val path = remember { Path() }
    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val h = heightPx.coerceAtLeast(1f)
        val w = gapPx.coerceAtLeast(1f)
        val cy = size.height / 2f
        val halfH = (h / 2f) * 0.90f
        val waist = halfH * (0.12f + 0.66f * neckStrength * neckStrength)
        path.reset()
        path.moveTo(-4f, cy - halfH)
        path.cubicTo(
            w * 0.28f, cy - halfH,
            w * 0.32f, cy - waist,
            w * 0.50f, cy - waist,
        )
        path.cubicTo(
            w * 0.68f, cy - waist,
            w * 0.72f, cy - halfH,
            w + 4f, cy - halfH,
        )
        path.lineTo(w + 4f, cy + halfH)
        path.cubicTo(
            w * 0.72f, cy + halfH,
            w * 0.68f, cy + waist,
            w * 0.50f, cy + waist,
        )
        path.cubicTo(
            w * 0.32f, cy + waist,
            w * 0.28f, cy + halfH,
            -4f, cy + halfH,
        )
        path.close()
        drawPath(path = path, color = color)
        drawPath(
            path = path,
            color = borderColor.copy(alpha = borderColor.alpha * neckStrength * 0.5f),
            style = Stroke(width = 1.dp.toPx()),
        )
    }
}

/**
 * 動態流光環邊框：
 * 使用柔和 5 色旋轉 sweepGradient 搭配極淡外暈與俐落細光線，維持純黑 OLED 高級感。
 */
@Composable
fun IslandAmbientAuraBorder(
    color: Color,
    cornerRadius: Dp,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    intensity: Float = 0.7f,
    topCornerRadius: Dp = cornerRadius,
    allowMotion: Boolean = true,
) {
    if (!enabled) return
    val angle = if (allowMotion) {
        val transition = rememberInfiniteTransition(label = "islandAura")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "auraAngle",
        )
        animated
    } else {
        42f
    }
    val paletteColors = remember(color) {
        val c1 = shiftHue(color, -28f)
        val c2 = lerpColor(color, Color(0xFFFFD6F6), 0.38f)
        val c3 = shiftHue(color, 34f)
        val c4 = lerpColor(shiftHue(color, 72f), Color.White, 0.25f)
        listOf(c1, c2, color, c3, c4, c1)
    }
    val safeBottom = cornerRadius.coerceAtLeast(0.dp)
    val safeTop = topCornerRadius.coerceAtLeast(0.dp)
    val shape = remember(safeTop, safeBottom) {
        RoundedCornerShape(
            topStart = safeTop,
            topEnd = safeTop,
            bottomStart = safeBottom,
            bottomEnd = safeBottom,
        )
    }
    val outerPath = remember { Path() }
    val innerPath = remember { Path() }
    Canvas(modifier = modifier.clip(shape)) {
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
        outerPath.reset()
        outerPath.addRoundRect(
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
        innerPath.reset()
        innerPath.addRoundRect(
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
        drawPath(
            path = innerPath,
            brush = sweepBrush,
            alpha = (0.85f * intensity).coerceIn(0f, 1f),
            style = Stroke(width = hairlinePx),
        )
    }
}

/**
 * 擬真前鏡頭玻璃質感裝飾元件。
 */
@Composable
fun PillCameraLens(
    modifier: Modifier = Modifier,
    size: Dp = 11.dp,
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
 * 極簡狀態指示燈：
 * 精準 5.5dp 實心圓點、緊緻柔和 2dp 微暈、輕微呼吸透明度。
 */
@Composable
fun PillIndicatorDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 5.5.dp,
    visible: Boolean = true,
    allowMotion: Boolean = true,
) {
    if (!visible) return
    val alpha = if (allowMotion) {
        val transition = rememberInfiniteTransition(label = "pillDotBreath")
        val animated by transition.animateFloat(
            initialValue = 0.84f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pillDotAlpha",
        )
        animated
    } else {
        0.96f
    }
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
 * 6 柱和諧音訊波形：
 * 多頻率相位差自然起伏；彩色模式會隨封面主色做色相位移漸層；暫停時平滑收為圓點。
 */
@Composable
fun IslandWaveform(
    playing: Boolean,
    accentColor: Color,
    multicolor: Boolean,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    barHeightDp: Float = 16f,
    allowMotion: Boolean = true,
) {
    val barCount = 6
    val durations = remember { listOf(420, 560, 380, 620, 470, 530) }
    val mins = remember { listOf(0.24f, 0.30f, 0.20f, 0.34f, 0.22f, 0.28f) }
    val maxs = remember { listOf(0.76f, 1.00f, 0.88f, 0.96f, 0.80f, 0.68f) }
    val staticBars = remember { listOf(0.45f, 0.82f, 0.60f, 0.94f, 0.56f, 0.38f) }

    val playAmount by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "waveformPlay",
    )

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

    val animateBars = allowMotion && (playing || playAmount > 0.02f)
    val transition = if (animateBars) rememberInfiniteTransition(label = "islandWaveform") else null

    Row(
        horizontalArrangement = Arrangement.spacedBy((2.2f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.height((barHeightDp * scale).dp),
    ) {
        for (i in 0 until barCount) {
            val raw = if (transition != null) {
                val animated by transition.animateFloat(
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
                animated
            } else {
                staticBars[i]
            }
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
 * 圓形進度環（用於充電、下載進度、計時器倒數、藍牙耳機電量）。
 */
@Composable
fun CircularProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.White.copy(alpha = 0.16f),
    size: Dp = 22.dp,
    strokeWidth: Dp = 2.6.dp,
    indeterminate: Boolean = false,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "ringProgress",
    )
    val spinAngle = if (indeterminate) {
        val spinTransition = rememberInfiniteTransition(label = "ringSpin")
        val animated by spinTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ringSpinAngle",
        )
        animated
    } else {
        0f
    }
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
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
    active: Boolean = true,
    allowMotion: Boolean = true,
) {
    val shouldPulse = active && allowMotion
    val haloScale: Float
    val haloAlpha: Float
    if (shouldPulse) {
        val transition = rememberInfiniteTransition(label = "pulseDot")
        val s by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "pulseScale",
        )
        val a by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "pulseAlpha",
        )
        haloScale = s
        haloAlpha = a
    } else {
        haloScale = 1f
        haloAlpha = 0f
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size * 1.9f),
    ) {
        if (shouldPulse) {
            Box(
                Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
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

/** Reduce-motion-aware helper returning `snap()` when motion is disabled or the tuned spring otherwise. */
fun <T> islandTransitionSpec(
    style: AnimationStyle,
    expanding: Boolean,
    stiffnessScale: Float = 1f,
    reduceMotion: Boolean = false,
): androidx.compose.animation.core.FiniteAnimationSpec<T> = if (reduceMotion) {
    snap()
} else {
    islandMorphSpringSpec(style, expanding = expanding, stiffnessScale = stiffnessScale)
}

/**
 * 柔焦切換容器：支援中斷重新定向與系統減少動畫模式。
 * 展開與收合皆使用自然物理彈簧，快速連點時由當前進度平滑銜接，不強制歸零閃爍。
 */
@Composable
fun IslandContentTransition(
    contentKey: Any,
    animationStyle: AnimationStyle,
    modifier: Modifier = Modifier,
    expanding: Boolean = true,
    allowBlur: Boolean = true,
    stiffnessScale: Float = 1f,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(contentKey, reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        // Only dip to 0 when the previous transition already settled — retarget cleanly mid-flight
        if (progress.value >= 0.85f) {
            progress.snapTo(0f)
        }
        progress.animateTo(
            1f,
            animationSpec = islandMorphSpringSpec(
                animationStyle,
                expanding = expanding,
                stiffnessScale = stiffnessScale,
            ),
        )
    }
    val p = progress.value.coerceIn(0f, 1.0f)
    val blurDp = if (!reduceMotion && allowBlur && expanding && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ((1f - p) * 3.6f).dp
    } else {
        0.dp
    }
    val startAlpha = if (expanding) 0.25f else 0.40f
    val startScale = if (expanding) 0.93f else 0.95f
    Box(
        contentAlignment = if (expanding) Alignment.TopCenter else Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                alpha = startAlpha + (1f - startAlpha) * p
                val s = startScale + (1f - startScale) * p
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 0.2f)
            }
            .then(if (blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier),
    ) {
        content()
    }
}

/**
 * Liquid Glass 2.0 optical material overlay rendered inside the Dynamic Island capsule.
 * Cross-app overlay note: Android isolates pixels rendered by other applications unless using
 * unauthorized screen capture (never done here), and applying `WindowManager.blurBehindRadius`
 * to a full-width `MATCH_PARENT` overlay window would blur the user's entire status bar.
 * Therefore this surface applies safe, high-precision Fresnel-inspired inner rim lighting,
 * directional specular sheen, and restrained activity-tinted ambient depth.
 */
@Composable
fun IslandLiquidGlassOverlay(
    accentColor: Color,
    expanded: Boolean,
    isIdle: Boolean,
    innerAmbientAlpha: Float,
    topSpecularAlpha: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val w = size.width
        val h = size.height

        if (!isIdle && innerAmbientAlpha > 0.005f) {
            if (expanded) {
                val c1 = accentColor
                val c2 = shiftHue(accentColor, 26f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            c1.copy(alpha = innerAmbientAlpha * 0.85f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.16f, h * 0.08f),
                        radius = w * 0.68f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            c2.copy(alpha = innerAmbientAlpha * 0.50f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.88f, h * 0.90f),
                        radius = w * 0.58f,
                    )
                )
            } else {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = innerAmbientAlpha * 0.72f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.14f, h * 0.5f),
                        radius = h * 1.8f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            shiftHue(accentColor, 24f).copy(alpha = innerAmbientAlpha * 0.45f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.88f, h * 0.5f),
                        radius = h * 1.6f,
                    )
                )
            }
        }

        if (topSpecularAlpha > 0.005f) {
            val sheenHeight = if (expanded) h * 0.24f else h * 0.40f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = topSpecularAlpha * 0.20f),
                        Color.White.copy(alpha = topSpecularAlpha * 0.04f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = sheenHeight.coerceAtLeast(1f),
                ),
                size = Size(w, sheenHeight.coerceAtLeast(1f)),
            )
            // Neutral silver-white Fresnel catchlight streak along the top optical bevel
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFF1F5FA).copy(alpha = topSpecularAlpha * 0.52f),
                        Color.White.copy(alpha = topSpecularAlpha * 0.82f),
                        Color(0xFFF1F5FA).copy(alpha = topSpecularAlpha * 0.48f),
                        Color.Transparent,
                    ),
                    startX = w * 0.12f,
                    endX = w * 0.88f,
                ),
                start = Offset(w * 0.12f, 1.dp.toPx()),
                end = Offset(w * 0.88f, 1.dp.toPx()),
                strokeWidth = 0.9.dp.toPx(),
                cap = StrokeCap.Round,
            )
            // Subtle bottom rim reflection grounding the floating expanded capsule
            if (expanded) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = topSpecularAlpha * 0.22f),
                            Color.Transparent,
                        ),
                        startX = w * 0.22f,
                        endX = w * 0.78f,
                    ),
                    start = Offset(w * 0.22f, h - 1.dp.toPx()),
                    end = Offset(w * 0.78f, h - 1.dp.toPx()),
                    strokeWidth = 0.75.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/**
 * Colorful animated waveform seek bar:
 * - Played segment flows smoothly as a multi-stop album-colored wave with soft neon bloom
 * - Flattens gracefully into a crisp glowing bar when paused (zero idle CPU burn)
 * - Consumes tap and horizontal drag gestures so parent card swipe does not conflict
 */
@Composable
fun LiquidWaveformSeekBar(
    progress: Float,
    isPlaying: Boolean,
    accentColor: Color,
    multicolor: Boolean,
    onSeekFraction: (Float) -> Unit,
    onSeekFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    allowMotion: Boolean = true,
) {
    val currentOnSeekFraction by rememberUpdatedState(onSeekFraction)
    val currentOnSeekFinished by rememberUpdatedState(onSeekFinished)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress.coerceIn(0f, 1f)) }

    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = LinearEasing),
        label = "waveformSeekProgress",
    )
    val displayedProgress = if (isDragging) dragFraction else smoothProgress

    val waveAmp by animateFloatAsState(
        targetValue = if (isPlaying && allowMotion) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "waveformSeekAmp",
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.28f else 1f,
        animationSpec = islandSpringSpec(AnimationStyle.SNAPPY),
        label = "waveformThumbScale",
    )

    var phase by remember { mutableFloatStateOf(0f) }
    val shouldAnimatePhase = allowMotion && (isPlaying || waveAmp > 0.01f)
    LaunchedEffect(shouldAnimatePhase) {
        if (!shouldAnimatePhase) return@LaunchedEffect
        var lastFrameMs = -1L
        while (true) {
            withFrameMillis { frameMs ->
                if (lastFrameMs >= 0L) {
                    val dt = (frameMs - lastFrameMs).coerceIn(0L, 64L)
                    phase = (phase + dt * 0.0052f) % (PI.toFloat() * 40f)
                }
                lastFrameMs = frameMs
            }
        }
    }

    val waveColors = remember(accentColor, multicolor) {
        if (multicolor) {
            val c0 = shiftHue(accentColor, -34f)
            val c1 = accentColor
            val c2 = shiftHue(accentColor, 32f)
            val c3 = lerpColor(shiftHue(accentColor, 62f), Color.White, 0.25f)
            listOf(c0, c1, c2, c3)
        } else {
            listOf(
                lerpColor(accentColor, Color.White, 0.15f),
                Color.White,
            )
        }
    }
    val wavePath = remember { Path() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    down.consume()
                    val initial = (down.position.x / w).coerceIn(0f, 1f)
                    isDragging = true
                    dragFraction = initial
                    currentOnSeekFraction(initial)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) {
                            change.consume()
                            val finalFrac = (change.position.x / w).coerceIn(0f, 1f)
                            dragFraction = finalFrac
                            isDragging = false
                            currentOnSeekFinished(finalFrac)
                            break
                        } else {
                            change.consume()
                            val nextFrac = (change.position.x / w).coerceIn(0f, 1f)
                            dragFraction = nextFrac
                            currentOnSeekFraction(nextFrac)
                        }
                    }
                }
            },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
        ) {
            if (size.width <= 4f || size.height <= 4f) return@Canvas
            val padX = 5.dp.toPx()
            val trackW = (size.width - padX * 2f).coerceAtLeast(1f)
            val cy = size.height / 2f
            val thumbX = padX + trackW * displayedProgress.coerceIn(0f, 1f)

            // Unplayed frosted glass track
            val unplayedStart = (thumbX + 5.dp.toPx()).coerceAtMost(size.width - padX)
            if (unplayedStart < size.width - padX) {
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(unplayedStart, cy),
                    end = Offset(size.width - padX, cy),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Played animated glowing waveform (flattens gracefully when paused or in ECO tier)
            val playedSpan = (thumbX - padX).coerceAtLeast(0f)
            if (playedSpan > 0.5f) {
                val maxAmpPx = 4.6.dp.toPx() * waveAmp
                val stepPx = 3.dp.toPx()
                val wavelength1 = 22.dp.toPx()
                val wavelength2 = 12.5.dp.toPx()
                val envelopeEdge = 10.dp.toPx()
                wavePath.reset()
                if (maxAmpPx < 0.1f) {
                    wavePath.moveTo(padX, cy)
                    wavePath.lineTo(thumbX, cy)
                } else {
                    var x = 0f
                    var first = true
                    while (x <= playedSpan) {
                        val envStart = (x / envelopeEdge).coerceIn(0f, 1f)
                        val envEnd = ((playedSpan - x) / envelopeEdge).coerceIn(0f, 1f)
                        val env = minOf(envStart, envEnd)
                        val w1 = sin((x / wavelength1) * (2f * PI.toFloat()) - phase)
                        val w2 = sin((x / wavelength2) * (2f * PI.toFloat()) - phase * 1.35f)
                        val y = cy + (w1 * 0.72f + w2 * 0.28f) * maxAmpPx * env
                        if (first) {
                            wavePath.moveTo(padX + x, y)
                            first = false
                        } else {
                            wavePath.lineTo(padX + x, y)
                        }
                        x += stepPx
                    }
                    wavePath.lineTo(thumbX, cy)
                }

                val waveBrush = Brush.horizontalGradient(
                    colors = waveColors,
                    startX = padX,
                    endX = (padX + trackW).coerceAtLeast(padX + 1f),
                )
                // Soft outer neon bloom
                drawPath(
                    path = wavePath,
                    brush = waveBrush,
                    alpha = 0.28f,
                    style = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                // Crisp luminous wave core
                drawPath(
                    path = wavePath,
                    brush = waveBrush,
                    alpha = 0.96f,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                // Fine white specular highlight
                drawPath(
                    path = wavePath,
                    color = Color.White.copy(alpha = 0.34f),
                    style = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            // Glowing vertical capsule thumb
            val haloR = 11.dp.toPx() * thumbScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = if (isDragging) 0.56f else 0.36f),
                        Color.Transparent,
                    ),
                    center = Offset(thumbX, cy),
                    radius = haloR,
                ),
                radius = haloR,
                center = Offset(thumbX, cy),
            )
            val capsuleW = 4.2.dp.toPx() * (0.95f + 0.15f * (thumbScale - 1f))
            val capsuleH = 14.dp.toPx() * thumbScale
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(thumbX - capsuleW / 2f, cy - capsuleH / 2f),
                size = Size(capsuleW, capsuleH),
                cornerRadius = CornerRadius(capsuleW / 2f, capsuleW / 2f),
            )
        }
    }
}

internal fun shiftHue(color: Color, degrees: Float): Color {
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

internal fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f,
    )
}
