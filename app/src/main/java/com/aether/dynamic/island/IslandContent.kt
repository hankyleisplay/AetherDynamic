package com.aether.dynamic.island

import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.dynamic.ui.AetherGlassTokens
import com.aether.dynamic.ui.AppStrings
import com.aether.dynamic.ui.Strings
import com.aether.dynamic.ui.isEnglishActive
import com.aether.dynamic.util.AppIconCache
import com.aether.dynamic.util.Format
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AetherGreen = Color(0xFF30D158)
private val AetherOrange = Color(0xFFFF9F0A)
private val AetherRed = Color(0xFFFF453A)
private val AetherBlue = Color(0xFF0A84FF)
private val AetherCyan = Color(0xFF22D3EE)

private const val TABULAR_NUMS = "tnum"

private val LocalIslandPerformanceProfile = androidx.compose.runtime.staticCompositionLocalOf {
    DevicePerformanceProfile.DEFAULT
}

/**
 * 動態島專屬中英數統一排版樣式：
 * - 關閉 Android 預設 includeFontPadding，避免國字上下留白不均導致偏位
 * - LineHeightStyle.Center + Trim.Both 讓中文與數字完美垂直置中
 * - 明確覆蓋 lineHeight / letterSpacing，避免繼承 Material3 bodyLarge 造成字距過鬆
 */
@Suppress("DEPRECATION")
private fun islandTextStyle(
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = Color.White,
    lineHeightMultiplier: Float = 1.24f,
    tabularNums: Boolean = false,
    letterSpacing: TextUnit = 0.sp,
): TextStyle = TextStyle(
    color = color,
    fontSize = fontSize,
    fontWeight = fontWeight,
    lineHeight = (fontSize.value * lineHeightMultiplier).sp,
    letterSpacing = letterSpacing,
    fontFeatureSettings = if (tabularNums) TABULAR_NUMS else null,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)

/**
 * 液態動態島膠囊主體：懸浮窗、無障礙覆蓋層與設定頁即時預覽沙盒共用同一份 UI。
 * 支援：
 * - 極致純黑 OLED / 動態彩光 / Aether 玻璃三大主題
 * - 液態凹橋雙活動分裂（Primary Pill + Detached Satellite Circle）
 * - 點擊 / 長按 / 左右滑動切換活動 / 滑動清除 / 上滑收合
 * - Direct Quick Reply 內嵌快速回覆、彩色動態波形進度條、真實通知 Action 按鈕
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IslandCapsule(
    displayState: IslandDisplayState,
    settings: IslandSettings,
    expanded: Boolean,
    batteryPercent: Int,
    isCharging: Boolean,
    isLocked: Boolean,
    nowMillis: Long,
    quickReplyKey: String?,
    flashlightOn: Boolean,
    onTapPrimary: () -> Unit,
    onLongPressPrimary: () -> Unit,
    onTapSecondary: () -> Unit,
    onSwipeCycle: (delta: Int) -> Unit,
    onSwipeDismiss: () -> Unit,
    onCollapse: () -> Unit,
    onOpenApp: (IslandItem) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPauseResumeTimer: () -> Unit,
    onAddMinuteTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onTriggerAction: (NotificationActivity, NotificationActionItem) -> Unit,
    onSendQuickReply: (NotificationActivity, NotificationActionItem, String) -> Unit,
    onOpenQuickReply: (String) -> Unit,
    onCloseQuickReply: () -> Unit,
    onLaunchPackage: (String) -> Unit,
    onToggleFlashlight: () -> Unit,
    onQuickStartTimer: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalOffsetPx: Float = 0f,
    externalDragX: Float = 0f,
    compactWindowMode: Boolean = false,
    statusBarHeightDp: Int = 0,
    cutoutBottomDp: Int = 0,
    cutoutWidthDp: Int = 0,
    cutoutPosition: CutoutPosition = CutoutPosition.BEZEL_NO_CUTOUT,
    windowWidthDp: Int? = null,
    windowHeightDp: Int? = null,
    isLandscape: Boolean = false,
    hasFlashlight: Boolean? = null,
    onMediaCustomAction: (MediaCustomActionItem) -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onOpenAudioOutput: () -> Unit = {},
    onSecondaryLeftPx: (Float) -> Unit = {},
    performanceProfile: DevicePerformanceProfile = DevicePerformanceProfile.DEFAULT,
    useLiveLeafClocks: Boolean = true,
    onObservedPhaseChanged: (IslandPhase) -> Unit = {},
) {
    val context = LocalContext.current
    val windowInfo = LocalWindowInfo.current
    val strings = remember(settings.language) { Strings.of(settings.language) }
    val isEnglish = isEnglishActive(settings.language)
    val resolvedHasFlashlight = hasFlashlight ?: remember(context) { IslandService.hasFlashlight(context) }
    val view = LocalView.current
    val density = LocalDensity.current
    val primary = displayState.primary
    val secondary = displayState.secondary
    val accent = Color(primary.accentColor)
    val scale = settings.scale.coerceIn(0.8f, 1.3f)
    val pillHeight = (settings.pillHeightDp * scale).dp

    val hasCenterCutout = settings.alignment == 1 &&
        (cutoutPosition == CutoutPosition.CENTER_PUNCH ||
            cutoutPosition == CutoutPosition.CENTER_PILL ||
            cutoutPosition == CutoutPosition.TOP_NOTCH) &&
        cutoutWidthDp > 0
    val containerWidthPx = windowInfo.containerSize.width
    val containerHeightPx = windowInfo.containerSize.height
    val screenWidthDp = remember(windowWidthDp, containerWidthPx, density.density) {
        when {
            windowWidthDp != null && windowWidthDp > 0 -> windowWidthDp.coerceAtLeast(320)
            containerWidthPx > 0 && density.density > 0f -> (containerWidthPx / density.density).toInt().coerceAtLeast(320)
            else -> 360
        }
    }
    val screenHeightDp = remember(windowHeightDp, containerHeightPx, density.density) {
        when {
            windowHeightDp != null && windowHeightDp > 0 -> windowHeightDp.coerceAtLeast(320)
            containerHeightPx > 0 && density.density > 0f -> (containerHeightPx / density.density).toInt().coerceAtLeast(320)
            else -> 800
        }
    }
    val compactTier = CompactWindowMetrics.tierFor(primary, settings.idleStyle)
    val showSecondary = secondary != null && !expanded
    val compactSpec = remember(
        screenWidthDp,
        compactTier,
        settings.alignment,
        settings.horizontalOffsetDp,
        showSecondary,
        scale,
        settings.pillHeightDp,
        hasCenterCutout,
        cutoutWidthDp,
    ) {
        CompactWindowMetrics.compute(
            screenWidthDp = screenWidthDp,
            tier = compactTier,
            alignment = settings.alignment,
            horizontalOffsetDp = settings.horizontalOffsetDp,
            hasSecondary = showSecondary,
            scale = scale,
            pillHeightDp = settings.pillHeightDp,
            hasCenterCutout = hasCenterCutout,
            cutoutWidthDp = cutoutWidthDp,
        )
    }
    val baseDensity = LocalDensity.current
    val clampedDensity = remember(baseDensity.density, baseDensity.fontScale) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale.coerceIn(0.95f, 1.15f),
        )
    }
    val expandedCategory = remember(primary) { ExpandedIslandMetrics.categoryFor(primary) }
    val expandedGeom = remember(
        screenWidthDp,
        screenHeightDp,
        clampedDensity.fontScale,
        expandedCategory,
        displayState.allItems.size > 1,
        isLandscape,
        statusBarHeightDp,
        cutoutBottomDp,
        cutoutWidthDp,
        settings.topOffsetDp,
        settings.fillStatusBarGap,
    ) {
        ExpandedIslandMetrics.compute(
            windowWidthDp = screenWidthDp,
            windowHeightDp = screenHeightDp,
            fontScale = clampedDensity.fontScale,
            category = expandedCategory,
            hasDualActivity = displayState.allItems.size > 1,
            isLandscape = isLandscape,
            statusBarHeightDp = statusBarHeightDp,
            cutoutBottomDp = cutoutBottomDp,
            cutoutWidthDp = cutoutWidthDp,
            userTopOffsetDp = settings.topOffsetDp,
            fillStatusBarGap = settings.fillStatusBarGap,
        )
    }
    val centerHoleGapDp = if (hasCenterCutout) (cutoutWidthDp + 14).coerceIn(32, 64).dp else 0.dp
    val leadingSafePadDp = if (settings.alignment == 0 && cutoutPosition == CutoutPosition.LEFT_PUNCH && cutoutWidthDp > 0) {
        (cutoutWidthDp + 8).coerceIn(24, 44).dp
    } else 0.dp
    val trailingSafePadDp = if (settings.alignment == 2 && cutoutPosition == CutoutPosition.RIGHT_PUNCH && cutoutWidthDp > 0) {
        (cutoutWidthDp + 8).coerceIn(24, 44).dp
    } else 0.dp

    fun performHaptic(strong: Boolean = false) {
        if (!settings.hapticFeedback) return
        val code = if (strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY
        runCatching { view.performHapticFeedback(code) }
    }

    val stiffnessScale = performanceProfile.springStiffnessScale
    val reduceMotion = performanceProfile.isReduceMotion
    val motionTuning = LocalIslandMotionTuning.current
    val desiredPhase = IslandMotionEngine.targetPhaseFor(
        expanded = expanded,
        primary = primary,
        hasSecondary = showSecondary,
    )
    val phaseTracker = remember { IslandMotionEngine.PhaseTransitionTracker(desiredPhase) }
    val morphKind = when {
        expanded -> IslandMotionTransitionKind.EXPAND
        showSecondary && phaseTracker.settledPhase != IslandPhase.DUAL_ACTIVITY -> IslandMotionTransitionKind.DUAL_SPLIT
        !showSecondary && phaseTracker.settledPhase == IslandPhase.DUAL_ACTIVITY -> IslandMotionTransitionKind.DUAL_MERGE
        else -> IslandMotionTransitionKind.COLLAPSE
    }
    LaunchedEffect(desiredPhase, reduceMotion, settings.animationStyle) {
        val token = phaseTracker.requestTarget(desiredPhase, reduceMotion = reduceMotion)
        onObservedPhaseChanged(phaseTracker.observedPhase)
        if (phaseTracker.isInFlight) {
            delay(
                IslandMotionEngine.estimatedSettleMs(
                    style = settings.animationStyle,
                    kind = morphKind,
                    reduceMotion = reduceMotion,
                ),
            )
            if (phaseTracker.complete(token)) {
                onObservedPhaseChanged(phaseTracker.observedPhase)
            }
        }
    }
    val shouldPulseGlow = performanceProfile.allowGlowPulse &&
        primary !is IslandItem.IdleItem &&
        settings.themeStyle != IslandThemeStyle.OBSIDIAN_OLED
    val glowPulse = if (shouldPulseGlow) {
        val glowPulseTransition = rememberInfiniteTransition(label = "islandGlowPulse")
        val animated by glowPulseTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "glowPulseVal",
        )
        animated
    } else {
        0.62f
    }

    val palette = resolveIslandPalette(
        themeStyle = settings.themeStyle,
        accentColor = accent,
        expanded = expanded,
        edgeGlowEnabled = settings.edgeGlowEnabled,
        glowPulse = glowPulse,
    )

    // Floating superellipse corners always morph smoothly — never flattened to a 0dp banner
    val morphCornerSpec = IslandMotionEngine.animationSpec<Dp>(
        style = settings.animationStyle,
        kind = if (expanded) IslandMotionTransitionKind.EXPAND else IslandMotionTransitionKind.COLLAPSE,
        stiffnessScale = stiffnessScale,
        reduceMotion = reduceMotion,
        tuning = motionTuning,
    )
    val flushTopCollapsed = !expanded && settings.fillStatusBarGap && settings.topOffsetDp == 0
    val topCornerRadius by animateDpAsState(
        targetValue = when {
            expanded -> expandedGeom.topCornerRadiusDp.dp
            flushTopCollapsed -> 10.dp
            else -> pillHeight / 2f
        },
        animationSpec = morphCornerSpec,
        label = "islandTopCornerRadius",
    )
    val bottomCornerRadius by animateDpAsState(
        targetValue = if (expanded) expandedGeom.bottomCornerRadiusDp.dp else (pillHeight / 2f),
        animationSpec = morphCornerSpec,
        label = "islandBottomCornerRadius",
    )
    val safeTopCorner = topCornerRadius.coerceAtLeast(0.dp)
    val safeBottomCorner = bottomCornerRadius.coerceAtLeast(0.dp)
    val shape = RoundedCornerShape(
        topStart = safeTopCorner,
        topEnd = safeTopCorner,
        bottomStart = safeBottomCorner,
        bottomEnd = safeBottomCorner,
    )

    // 活動切換彈入（key 僅綁定 primary.id，收合展開時絕不觸發縮放抖動）
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(primary.id, reduceMotion) {
        if (reduceMotion) {
            popScale.snapTo(1f)
            return@LaunchedEffect
        }
        if (!expanded && primary !is IslandItem.IdleItem) {
            popScale.snapTo(0.94f)
            popScale.animateTo(
                1f,
                animationSpec = IslandMotionEngine.animationSpec(
                    style = settings.animationStyle,
                    kind = IslandMotionTransitionKind.ACTIVITY_MORPH,
                    stiffnessScale = stiffnessScale,
                    tuning = motionTuning,
                ),
            )
        }
    }

    // 卡片收合後輕微液態彈性落定（全物理彈簧，統一經由 IslandMotionEngine 3.0 驅動）
    val collapseBounceX = remember { Animatable(1f) }
    val collapseBounceY = remember { Animatable(1f) }
    var wasExpandedBefore by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded, settings.animationStyle, reduceMotion, motionTuning) {
        if (reduceMotion) {
            collapseBounceX.snapTo(1f)
            collapseBounceY.snapTo(1f)
            wasExpandedBefore = expanded
            return@LaunchedEffect
        }
        if (wasExpandedBefore && !expanded) {
            delay(85L)
            val dipX = if (settings.animationStyle == AnimationStyle.SNAPPY) 0.986f else 0.974f
            val stretchY = if (settings.animationStyle == AnimationStyle.SNAPPY) 1.012f else 1.022f
            val impulseSpec = IslandMotionEngine.springSpec<Float>(
                style = AnimationStyle.SNAPPY,
                kind = IslandMotionTransitionKind.PRESS,
                stiffnessScale = stiffnessScale,
                tuning = motionTuning,
            )
            val reboundSpec = IslandMotionEngine.springSpec<Float>(
                style = settings.animationStyle,
                kind = IslandMotionTransitionKind.EXPAND,
                stiffnessScale = stiffnessScale,
                tuning = motionTuning,
            )
            launch {
                collapseBounceX.animateTo(dipX, animationSpec = impulseSpec)
                collapseBounceX.animateTo(1f, animationSpec = reboundSpec)
            }
            launch {
                collapseBounceY.animateTo(stretchY, animationSpec = impulseSpec)
                collapseBounceY.animateTo(1f, animationSpec = reboundSpec)
            }
        } else if (expanded) {
            collapseBounceX.snapTo(1f)
            collapseBounceY.snapTo(1f)
        }
        wasExpandedBefore = expanded
    }

    LaunchedEffect(showSecondary) {
        if (!showSecondary) onSecondaryLeftPx(-1f)
    }

    // 雙活動分裂 / 合併物理動畫（0 = 合一, 1 = 完全分離）
    val splitFraction by animateFloatAsState(
        targetValue = if (showSecondary) 1f else 0f,
        animationSpec = IslandMotionEngine.animationSpec(
            style = settings.animationStyle,
            kind = if (showSecondary) IslandMotionTransitionKind.DUAL_SPLIT else IslandMotionTransitionKind.DUAL_MERGE,
            stiffnessScale = stiffnessScale,
            reduceMotion = reduceMotion,
            tuning = motionTuning,
        ),
        label = "splitFraction",
    )
    val splitGapDp = 9.dp
    val splitGapPx = with(density) { splitGapDp.toPx() }
    val pillHeightPx = with(density) { pillHeight.toPx() }
    val secondaryReservePx = with(density) { compactSpec.secondaryReserveDp.dp.roundToPx() }
    val compactSidePadPx = with(density) { compactSpec.sidePadDp.dp.roundToPx() }

    // 手勢拖曳位移（展開/收合時歸零避免殘留偏移）
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(expanded) {
        dragX = 0f
        dragY = 0f
    }
    val animatedDragX by animateFloatAsState(
        targetValue = dragX.coerceIn(-48f, 48f),
        animationSpec = IslandMotionEngine.animationSpec(
            style = settings.animationStyle,
            kind = IslandMotionTransitionKind.ACTIVITY_MORPH,
            stiffnessScale = stiffnessScale,
            reduceMotion = reduceMotion,
            tuning = motionTuning,
        ),
        label = "dragOffsetX",
    )
    val animatedHorizontalOffsetPx by animateFloatAsState(
        targetValue = if (expanded) 0f else horizontalOffsetPx,
        animationSpec = IslandMotionEngine.animationSpec(
            style = settings.animationStyle,
            kind = if (expanded) IslandMotionTransitionKind.EXPAND else IslandMotionTransitionKind.COLLAPSE,
            stiffnessScale = stiffnessScale,
            reduceMotion = reduceMotion,
            tuning = motionTuning,
        ),
        label = "horizontalOffsetPx",
    )
    val capsuleInteraction = remember { MutableInteractionSource() }
    val isCapsulePressed by capsuleInteraction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isCapsulePressed && !reduceMotion) 0.976f else 1f,
        animationSpec = IslandMotionEngine.animationSpec(
            style = settings.animationStyle,
            kind = IslandMotionTransitionKind.PRESS,
            stiffnessScale = stiffnessScale,
            reduceMotion = reduceMotion,
            tuning = motionTuning,
        ),
        label = "capsulePressScale",
    )

    val contentKey = "$expanded:${primary.id}:${quickReplyKey != null}"
    val showAuraBorder = primary !is IslandItem.IdleItem && (
        settings.themeStyle == IslandThemeStyle.DYNAMIC_GLOW ||
            (settings.edgeGlowEnabled && settings.themeStyle != IslandThemeStyle.OBSIDIAN_OLED)
        )

    CompositionLocalProvider(
        LocalDensity provides clampedDensity,
        LocalIslandPerformanceProfile provides performanceProfile,
    ) {
    CenteredSplitIslandLayout(
        expanded = expanded,
        alignment = settings.alignment,
        expandedSideMarginDp = expandedGeom.sideMarginDp,
        secondaryReservePx = secondaryReservePx,
        compactSidePadPx = compactSidePadPx,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = animatedHorizontalOffsetPx + (animatedDragX + externalDragX) * 0.45f
            },
        mainContent = {
            // ---------- 主膠囊 / 全寬展開大卡 ----------
            val collapsedMaxW = compactSpec.primaryMaxDp.dp
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = (1f + (popScale.value - 1f) * 0.85f) * collapseBounceX.value * pressScale
                        scaleY = (1f + (popScale.value - 1f) * 0.60f) * collapseBounceY.value * pressScale
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                    .shadow(
                        elevation = if (expanded) 24.dp else 10.dp,
                        shape = shape,
                        ambientColor = if (primary !is IslandItem.IdleItem) {
                            accent.copy(alpha = if (expanded) 0.34f else 0.18f)
                        } else {
                            Color.Black.copy(alpha = 0.25f)
                        },
                        spotColor = if (primary !is IslandItem.IdleItem) {
                            palette.glowColor.copy(alpha = if (expanded) 0.42f else 0.24f)
                        } else {
                            Color.Black.copy(alpha = 0.30f)
                        },
                    )
                    .clip(shape)
                    .background(palette.fillBrush)
                    .border(
                        width = if (showAuraBorder) 0.dp else 0.85.dp,
                        brush = palette.borderBrush,
                        shape = shape,
                    )
                    .combinedClickable(
                        interactionSource = capsuleInteraction,
                        indication = null,
                        onClick = {
                            performHaptic(false)
                            onTapPrimary()
                        },
                        onLongClick = {
                            performHaptic(true)
                            onLongPressPrimary()
                        },
                    )
                    .pointerInput(expanded, displayState.allItems.size, primary.id, settings.swipeToDismiss) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val threshold = 64f
                                when {
                                    dragX < -threshold -> {
                                        performHaptic(false)
                                        if (displayState.allItems.size > 1) {
                                            onSwipeCycle(1)
                                        } else if (settings.swipeToDismiss && primary is IslandItem.NotificationItem) {
                                            onSwipeDismiss()
                                        }
                                    }
                                    dragX > threshold -> {
                                        performHaptic(false)
                                        if (displayState.allItems.size > 1) {
                                            onSwipeCycle(-1)
                                        } else if (settings.swipeToDismiss && primary is IslandItem.NotificationItem) {
                                            onSwipeDismiss()
                                        }
                                    }
                                }
                                dragX = 0f
                            },
                            onDragCancel = { dragX = 0f },
                            onHorizontalDrag = { _, dragAmount -> dragX += dragAmount },
                        )
                    }
                    .pointerInput(expanded) {
                        if (expanded) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragY < -52f) {
                                        performHaptic(false)
                                        onCollapse()
                                    }
                                    dragY = 0f
                                },
                                onDragCancel = { dragY = 0f },
                                onVerticalDrag = { _, dragAmount -> dragY += dragAmount },
                            )
                        }
                    },
            ) {
                // 展開音樂卡：全幅鮮明柔焦封面氛圍底圖 + 保色漸層遮罩
                val musicArt = (primary as? IslandItem.MusicItem)?.media?.art
                    ?.takeIf { !it.isRecycled }
                val hasMusicBackdrop = expanded && settings.albumArtBlurBg && musicArt != null
                if (hasMusicBackdrop) {
                    Image(
                        painter = BitmapPainter(musicArt!!.asImageBitmap()),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                scaleX = 1.38f
                                scaleY = 1.38f
                                alpha = 0.68f
                            }
                            .islandAlbumArtOpticalEffect(performanceProfile = performanceProfile),
                    )
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        lerpColor(Color.Black, accent, 0.20f).copy(alpha = 0.30f),
                                        Color.Black.copy(alpha = 0.56f),
                                        Color.Black.copy(alpha = 0.80f),
                                    )
                                )
                            )
                    )
                }

                // Island Glass Engine：API 33+ 原生 AGSL SDF 材質，較低階裝置安全降級至 Canvas
                IslandOpticalSurface(
                    accentColor = accent,
                    expanded = expanded,
                    isIdle = primary is IslandItem.IdleItem,
                    topCornerRadiusDp = safeTopCorner,
                    bottomCornerRadiusDp = safeBottomCorner,
                    innerAmbientAlpha = if (hasMusicBackdrop) palette.innerAmbientAlpha * 0.45f else palette.innerAmbientAlpha,
                    topSpecularAlpha = palette.topSpecularAlpha,
                    performanceProfile = performanceProfile,
                    modifier = Modifier.matchParentSize(),
                )

                // 動態流光細環邊框（僅於動態彩光 / Aether 玻璃顯示）
                if (showAuraBorder) {
                    IslandAmbientAuraBorder(
                        color = accent,
                        cornerRadius = safeBottomCorner,
                        topCornerRadius = safeTopCorner,
                        enabled = true,
                        intensity = if (settings.themeStyle == IslandThemeStyle.DYNAMIC_GLOW) {
                            if (expanded) 0.92f else 0.84f
                        } else {
                            if (expanded) 0.62f else 0.52f
                        },
                        allowMotion = performanceProfile.allowAuraAnimation,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                // 內容區塊（外層由內層 animateContentSize 驅動尺寸，避免裁切彈跳縮放；展開時嚴格遵守浮動膠囊寬度上限）
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.animateContentSize(
                        animationSpec = IslandMotionEngine.animationSpec<IntSize>(
                            style = settings.animationStyle,
                            kind = if (expanded) IslandMotionTransitionKind.EXPAND else IslandMotionTransitionKind.COLLAPSE,
                            stiffnessScale = stiffnessScale,
                            reduceMotion = reduceMotion,
                            tuning = motionTuning,
                        ),
                        alignment = Alignment.TopCenter,
                    ),
                ) {
                IslandContentTransition(
                    contentKey = contentKey,
                    animationStyle = settings.animationStyle,
                    expanding = expanded,
                    allowBlur = performanceProfile.allowBlur,
                    stiffnessScale = stiffnessScale,
                    reduceMotion = reduceMotion,
                    modifier = if (expanded) {
                        Modifier
                            .width(expandedGeom.targetWidthDp.dp)
                            .heightIn(max = expandedGeom.maxHeightDp.dp)
                            .padding(
                                start = expandedGeom.contentHorizontalPadDp.dp,
                                end = expandedGeom.contentHorizontalPadDp.dp,
                                top = expandedGeom.contentTopPadDp.dp,
                                bottom = expandedGeom.contentBottomPadDp.dp,
                            )
                    } else {
                        Modifier
                            .widthIn(
                                min = if (primary is IslandItem.IdleItem) (122f * scale).dp else 132.dp,
                                max = collapsedMaxW,
                            )
                            .height(pillHeight)
                            .padding(
                                start = (12f * scale).dp + leadingSafePadDp,
                                end = (12f * scale).dp + trailingSafePadDp,
                            )
                    },
                ) {
                    if (expanded) {
                        ExpandedIslandBody(
                            displayState = displayState,
                            settings = settings,
                            strings = strings,
                            isEnglish = isEnglish,
                            batteryPercent = batteryPercent,
                            isCharging = isCharging,
                            isLocked = isLocked,
                            nowMillis = nowMillis,
                            useLiveLeafClocks = useLiveLeafClocks,
                            quickReplyKey = quickReplyKey,
                            flashlightOn = flashlightOn,
                            hasFlashlight = resolvedHasFlashlight,
                            onCollapse = onCollapse,
                            onOpenApp = onOpenApp,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onSeekTo = onSeekTo,
                            onMediaCustomAction = onMediaCustomAction,
                            onToggleFavorite = onToggleFavorite,
                            onOpenAudioOutput = onOpenAudioOutput,
                            onPauseResumeTimer = onPauseResumeTimer,
                            onAddMinuteTimer = onAddMinuteTimer,
                            onCancelTimer = onCancelTimer,
                            onTriggerAction = onTriggerAction,
                            onSendQuickReply = onSendQuickReply,
                            onOpenQuickReply = onOpenQuickReply,
                            onCloseQuickReply = onCloseQuickReply,
                            onSwipeDismiss = onSwipeDismiss,
                            onLaunchPackage = onLaunchPackage,
                            onToggleFlashlight = onToggleFlashlight,
                            onQuickStartTimer = onQuickStartTimer,
                            onOpenSettings = onOpenSettings,
                            onSelectIndex = { idx ->
                                val delta = idx - displayState.selectedIndex
                                if (delta != 0) onSwipeCycle(delta)
                            },
                        )
                    } else {
                        CompactIslandBody(
                            item = primary,
                            settings = settings,
                            strings = strings,
                            batteryPercent = batteryPercent,
                            isCharging = isCharging,
                            isLocked = isLocked,
                            nowMillis = nowMillis,
                            useLiveLeafClocks = useLiveLeafClocks,
                            pillHeight = pillHeight,
                            centerHoleGap = centerHoleGapDp,
                        )
                    }
                }
                }
            }
        },
        secondaryContent = if (splitFraction > 0.02f && secondary != null) {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.width(splitGapDp * splitFraction),
                    ) {
                        IslandMetaballBridge(
                            splitFraction = splitFraction,
                            gapPx = splitGapPx,
                            heightPx = pillHeightPx,
                            color = palette.solidFallback,
                            borderColor = Color.White.copy(alpha = 0.2f),
                            performanceProfile = performanceProfile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(pillHeight),
                        )
                    }
                    SecondarySatelliteBubble(
                        item = secondary,
                        palette = palette,
                        size = pillHeight,
                        settings = settings,
                        strings = strings,
                        nowMillis = nowMillis,
                        fraction = splitFraction,
                        modifier = Modifier.onGloballyPositioned { coords ->
                            onSecondaryLeftPx(coords.boundsInRoot().left)
                        },
                        onClick = {
                            performHaptic(false)
                            onTapSecondary()
                        },
                    )
                }
            }
        } else null,
    )
    }
}

/**
 * 置中固定錨點排版：
 * - 展開時：維持浮動動態島安全邊距（expandedSideMarginDp），嚴格置中於螢幕頂端，絕不拉伸為全寬通知橫幅。
 * - 收合時：始終維持全寬統一座標系（不因視窗模式切換而偏移），主膠囊嚴格錨定水平正中央（alignment = 1）。
 */
@Composable
private fun CenteredSplitIslandLayout(
    expanded: Boolean,
    alignment: Int,
    expandedSideMarginDp: Int,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") secondaryReservePx: Int = 0,
    @Suppress("UNUSED_PARAMETER") compactSidePadPx: Int = 0,
    mainContent: @Composable () -> Unit,
    secondaryContent: (@Composable () -> Unit)?,
) {
    Layout(
        content = {
            Box { mainContent() }
            if (secondaryContent != null) {
                Box { secondaryContent() }
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val maxW = constraints.maxWidth
        val compactEdgeMarginPx = 8.dp.roundToPx()
        val expandedEdgeMarginPx = expandedSideMarginDp.coerceAtLeast(12).dp.roundToPx()
        val maxAllowedW = if (expanded) {
            (maxW - expandedEdgeMarginPx * 2).coerceAtLeast(0)
        } else {
            maxW
        }

        val main = measurables[0].measure(
            Constraints(minWidth = 0, maxWidth = maxAllowedW)
        )
        val secondary = if (!expanded) {
            measurables.getOrNull(1)?.measure(
                Constraints(minWidth = 0, maxWidth = maxW)
            )
        } else {
            null
        }
        val layoutH = maxOf(main.height, secondary?.height ?: 0)
        val secW = secondary?.width ?: 0
        val mainX = if (expanded) {
            ((maxW - main.width) / 2).coerceAtLeast(expandedEdgeMarginPx.coerceAtMost((maxW - main.width).coerceAtLeast(0)))
        } else {
            when (alignment) {
                0 -> compactEdgeMarginPx.coerceAtMost((maxW - main.width).coerceAtLeast(0))
                2 -> (maxW - compactEdgeMarginPx - main.width - secW).coerceIn(0, (maxW - main.width).coerceAtLeast(0))
                else -> ((maxW - main.width) / 2).coerceAtLeast(0)
            }
        }
        layout(maxW, layoutH) {
            main.placeRelative(mainX, 0)
            if (secondary != null) {
                val secX = (mainX + main.width).coerceAtMost(
                    (maxW - secondary.width - 2.dp.roundToPx()).coerceAtLeast(0)
                )
                secondary.placeRelative(secX, 0)
            }
        }
    }
}

// =========================================================================
// 收合膠囊內容（Compact）
// =========================================================================

@Composable
private fun CutoutAwareCompactRow(
    centerHoleGap: Dp,
    pillHeight: Dp,
    spacing: Dp,
    left: @Composable () -> Unit,
    right: @Composable () -> Unit,
) {
    if (centerHoleGap <= 0.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing),
            modifier = Modifier.height(pillHeight),
        ) {
            left()
            right()
        }
    } else {
        Layout(
            content = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    modifier = Modifier.height(pillHeight),
                ) { left() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.End),
                    modifier = Modifier.height(pillHeight),
                ) { right() }
            },
            modifier = Modifier.height(pillHeight),
        ) { measurables, constraints ->
            val gapPx = centerHoleGap.roundToPx().coerceAtLeast(0)
            val maxW = if (constraints.hasBoundedWidth) constraints.maxWidth else 1200
            val maxWing = ((maxW - gapPx) / 2).coerceAtLeast(0)
            val leftP = measurables[0].measure(
                Constraints(minWidth = 0, maxWidth = maxWing, minHeight = 0, maxHeight = constraints.maxHeight)
            )
            val rightP = measurables[1].measure(
                Constraints(minWidth = 0, maxWidth = maxWing, minHeight = 0, maxHeight = constraints.maxHeight)
            )
            val wingW = maxOf(leftP.width, rightP.width)
            val totalW = (wingW * 2 + gapPx).coerceIn(constraints.minWidth, maxW)
            val height = maxOf(leftP.height, rightP.height, constraints.minHeight)
            layout(totalW, height) {
                leftP.placeRelative(0, (height - leftP.height) / 2)
                rightP.placeRelative((totalW - rightP.width).coerceAtLeast(0), (height - rightP.height) / 2)
            }
        }
    }
}

@Composable
private fun CompactIslandBody(
    item: IslandItem,
    settings: IslandSettings,
    strings: AppStrings,
    batteryPercent: Int,
    isCharging: Boolean,
    isLocked: Boolean,
    nowMillis: Long,
    useLiveLeafClocks: Boolean = true,
    pillHeight: Dp,
    centerHoleGap: Dp = 0.dp,
) {
    val scale = settings.scale.coerceIn(0.8f, 1.3f)
    val iconSize = (pillHeight.value * 0.60f).dp
    val accent = Color(item.accentColor)
    val perf = LocalIslandPerformanceProfile.current
    val spacing = (7f * scale).dp
    val shortTitleMax = if (centerHoleGap > 0.dp) 84.dp else 108.dp
    val wideTitleMax = if (centerHoleGap > 0.dp) 100.dp else 132.dp

    when (item) {
        is IslandItem.IdleItem -> when (settings.idleStyle) {
            IdleStyle.MINIMAL_PILL -> {
                // 極簡待機膠囊比例：中央完全保留純黑避開前鏡頭
                CutoutAwareCompactRow(
                    centerHoleGap = centerHoleGap,
                    pillHeight = pillHeight,
                    spacing = (6f * scale).dp,
                    left = {
                        Spacer(Modifier.width((18f * scale).dp))
                    },
                    right = {
                        PillIndicatorDot(
                            color = if (isCharging) AetherGreen else Color(0xFF30D158),
                            size = (5.5f * scale).dp,
                            visible = true,
                            allowMotion = perf.allowAuraAnimation,
                        )
                        PillCameraLens(size = (11f * scale).dp)
                    },
                )
            }

            IdleStyle.CLOCK_BATTERY -> {
                val loc = if (strings.isEnglish) Locale.US else Locale.TAIWAN
                val bPct = batteryPercent.coerceAtLeast(0)
                CutoutAwareCompactRow(
                    centerHoleGap = centerHoleGap,
                    pillHeight = pillHeight,
                    spacing = (6f * scale).dp,
                    left = {
                        LiveClockText(
                            locale = loc,
                            fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
                            style = islandTextStyle(
                                fontSize = (13f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                lineHeightMultiplier = 1.15f,
                                tabularNums = true,
                            ),
                        )
                    },
                    right = {
                        CircularProgressRing(
                            progress = bPct / 100f,
                            color = if (isCharging) AetherGreen else if (bPct <= 20) AetherRed else Color.White,
                            size = (15f * scale).dp,
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = if (batteryPercent >= 0) "$batteryPercent%" else "--",
                            maxLines = 1,
                            softWrap = false,
                            style = islandTextStyle(
                                fontSize = (12.5f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.90f),
                                lineHeightMultiplier = 1.15f,
                                tabularNums = true,
                            ),
                        )
                    },
                )
            }

            IdleStyle.SHORTCUTS_DOT -> {
                CutoutAwareCompactRow(
                    centerHoleGap = centerHoleGap,
                    pillHeight = pillHeight,
                    spacing = (6f * scale).dp,
                    left = {
                        Spacer(Modifier.width((16f * scale).dp))
                    },
                    right = {
                        if (isCharging) {
                            PillIndicatorDot(
                                color = AetherGreen,
                                size = (5.5f * scale).dp,
                                visible = true,
                                allowMotion = perf.allowAuraAnimation,
                            )
                        }
                        PillCameraLens(size = (11f * scale).dp)
                    },
                )
            }
        }

        is IslandItem.MusicItem -> {
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    ArtworkAvatar(
                        bitmap = item.media.art,
                        fallbackIcon = item.media.appIcon,
                        size = iconSize,
                        cornerRadius = iconSize * 0.28f,
                        rotating = settings.rotatingArtwork && item.media.isPlaying,
                        accentColor = accent,
                        strings = strings,
                        borderAlpha = 0.22f,
                    )
                    if (centerHoleGap <= 0.dp) {
                        Text(
                            text = item.media.title,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = islandTextStyle(
                                fontSize = (12.5f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                lineHeightMultiplier = 1.18f,
                            ),
                            modifier = Modifier.widthIn(max = shortTitleMax),
                        )
                    }
                },
                right = {
                    if (centerHoleGap > 0.dp) {
                        Text(
                            text = item.media.title,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = islandTextStyle(
                                fontSize = (12.5f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                lineHeightMultiplier = 1.18f,
                            ),
                            modifier = Modifier.widthIn(max = 84.dp),
                        )
                    }
                    IslandWaveform(
                        playing = item.media.isPlaying,
                        accentColor = accent,
                        multicolor = settings.multicolorVisualizer,
                        scale = scale * 0.88f,
                        allowMotion = perf.allowWaveformMotion,
                    )
                },
            )
        }

        is IslandItem.TimerItem -> {
            val timerTint = if (item.isPaused) AetherOrange.copy(alpha = 0.72f) else AetherOrange
            val timerTextStyle = islandTextStyle(
                fontSize = (13f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                color = timerTint,
                lineHeightMultiplier = 1.15f,
                tabularNums = true,
            )
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    LiveTimerProgressRing(
                        item = item,
                        color = timerTint,
                        size = iconSize,
                        strokeWidth = 2.4.dp,
                        fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
                    )
                    if (!item.isCountDown && centerHoleGap <= 0.dp) {
                        Text(
                            text = strings.stopwatchDefault,
                            maxLines = 1,
                            softWrap = false,
                            style = islandTextStyle(
                                fontSize = (12.5f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.88f),
                                lineHeightMultiplier = 1.18f,
                            ),
                        )
                    }
                },
                right = {
                    LiveCountdownText(
                        item = item,
                        style = timerTextStyle,
                        fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
                    )
                },
            )
        }

        is IslandItem.CallItem -> {
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(iconSize)
                            .clip(CircleShape)
                            .background(AetherGreen.copy(alpha = 0.22f)),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = strings.cdCall,
                            tint = AetherGreen,
                            modifier = Modifier.size(iconSize * 0.65f),
                        )
                    }
                    Text(
                        text = item.activity.title,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = (13f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.18f,
                        ),
                        modifier = Modifier.widthIn(max = shortTitleMax),
                    )
                },
                right = {
                    IslandWaveform(
                        playing = true,
                        accentColor = AetherGreen,
                        multicolor = false,
                        scale = scale * 0.78f,
                    )
                },
            )
        }

        is IslandItem.NavigationItem -> {
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(iconSize)
                            .clip(CircleShape)
                            .background(AetherBlue.copy(alpha = 0.24f)),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Navigation,
                            contentDescription = strings.cdNavigation,
                            tint = AetherBlue,
                            modifier = Modifier.size(iconSize * 0.65f),
                        )
                    }
                },
                right = {
                    Text(
                        text = item.activity.title,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = (13f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.18f,
                        ),
                        modifier = Modifier.widthIn(max = wideTitleMax),
                    )
                },
            )
        }

        is IslandItem.RecordingItem -> {
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    PulsingLiveDot(color = AetherRed, size = (7f * scale).dp, active = true, allowMotion = perf.allowAuraAnimation)
                },
                right = {
                    if (item.activity.usesChronometer) {
                        LiveElapsedText(
                            baseTimeMillis = item.activity.baseTimeMillis,
                            isPaused = item.activity.isPaused,
                            pausedDurationMs = item.activity.pausedDurationMs,
                            fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
                            fallbackText = "REC",
                            style = islandTextStyle(
                                fontSize = (13f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AetherRed,
                                lineHeightMultiplier = 1.15f,
                                tabularNums = true,
                            ),
                        )
                    } else {
                        Text(
                            text = "REC",
                            maxLines = 1,
                            softWrap = false,
                            style = islandTextStyle(
                                fontSize = (13f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AetherRed,
                                lineHeightMultiplier = 1.15f,
                                tabularNums = true,
                            ),
                        )
                    }
                },
            )
        }

        is IslandItem.DownloadItem -> {
            val p = if (item.activity.progressMax > 0) {
                (item.activity.progress.toFloat() / item.activity.progressMax.toFloat()).coerceIn(0f, 1f)
            } else 0f
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    NotificationAvatar(
                        avatar = item.activity.appIcon,
                        fallback = Icons.Filled.Download,
                        size = iconSize,
                        tint = accent,
                    )
                    Text(
                        text = item.activity.title,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = (12.5f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.18f,
                        ),
                        modifier = Modifier.widthIn(max = shortTitleMax),
                    )
                },
                right = {
                    CircularProgressRing(
                        progress = p,
                        color = accent,
                        size = (17f * scale).dp,
                        strokeWidth = 2.2.dp,
                        indeterminate = item.activity.progressIndeterminate || item.activity.progressMax <= 0,
                    )
                },
            )
        }

        is IslandItem.NotificationItem -> {
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    NotificationAvatar(
                        avatar = if (isLocked && settings.redactOnLockscreen) {
                            item.activity.appIcon
                        } else {
                            item.activity.largeIcon ?: item.activity.appIcon
                        },
                        fallback = Icons.Filled.Notifications,
                        size = iconSize,
                        tint = accent,
                    )
                },
                right = {
                    Text(
                        text = if (isLocked && settings.redactOnLockscreen) {
                            item.activity.appLabel
                        } else {
                            item.activity.title.ifBlank { item.activity.appLabel }
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = (13f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.18f,
                        ),
                        modifier = Modifier.widthIn(max = wideTitleMax),
                    )
                    Box(
                        Modifier
                            .size((6f * scale).dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                },
            )
        }

        is IslandItem.LiveOngoingItem -> {
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    NotificationAvatar(
                        avatar = item.activity.largeIcon ?: item.activity.appIcon,
                        fallback = Icons.Filled.NotificationsActive,
                        size = iconSize,
                        tint = accent,
                    )
                },
                right = {
                    Text(
                        text = item.activity.title.ifBlank { item.activity.appLabel },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = (13f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.18f,
                        ),
                        modifier = Modifier.widthIn(max = wideTitleMax),
                    )
                    PulsingLiveDot(color = accent, size = (5.5f * scale).dp, active = true, allowMotion = perf.allowAuraAnimation)
                },
            )
        }

        is IslandItem.SystemEventItem -> SystemEventCompact(item.event, strings, scale, pillHeight, centerHoleGap)
    }
}

@Composable
private fun SystemEventCompact(
    event: SystemEvent,
    strings: AppStrings,
    scale: Float,
    pillHeight: Dp,
    centerHoleGap: Dp = 0.dp,
) {
    val spacing = (6f * scale).dp
    when (event) {
        is SystemEvent.Charging -> {
            val c = Color(event.accentArgb)
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    Text(
                        text = strings.localizeChargingLabel(event.label, event.plugged),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = (13f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.18f,
                        ),
                    )
                },
                right = {
                    Text(
                        text = "${event.percent}%",
                        maxLines = 1,
                        softWrap = false,
                        style = islandTextStyle(
                            fontSize = (13f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c,
                            lineHeightMultiplier = 1.15f,
                            tabularNums = true,
                        ),
                    )
                    CircularProgressRing(
                        progress = event.percent / 100f,
                        color = c,
                        size = (18f * scale).dp,
                        strokeWidth = 2.4.dp,
                    )
                },
            )
        }

        is SystemEvent.BluetoothAudio -> {
            val tint = if (event.connected) AetherBlue else Color(0xFF94A3B8)
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    Icon(
                        imageVector = if (event.connected) Icons.Filled.Headphones else Icons.Filled.BluetoothConnected,
                        contentDescription = strings.cdBluetoothAudio,
                        tint = tint,
                        modifier = Modifier.size((18f * scale).dp),
                    )
                },
                right = {
                    Text(
                        text = event.deviceName.ifBlank {
                            if (event.connected) strings.btConnectedShort else strings.btDisconnectedShort
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = (13f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.18f,
                        ),
                        modifier = Modifier.widthIn(max = if (centerHoleGap > 0.dp) 96.dp else 124.dp),
                    )
                    if (event.batteryPercent in 0..100) {
                        CircularProgressRing(
                            progress = event.batteryPercent / 100f,
                            color = if (event.batteryPercent <= 20) AetherRed else AetherGreen,
                            size = (17f * scale).dp,
                            strokeWidth = 2.2.dp,
                        )
                    }
                },
            )
        }

        is SystemEvent.RingerMode -> {
            val (icon, label, color) = when (event.mode) {
                RingerModeType.SILENT -> Triple(Icons.Filled.NotificationsOff, strings.ringerSilentShort, AetherRed)
                RingerModeType.VIBRATE -> Triple(Icons.Filled.Vibration, strings.ringerVibrateShort, AetherOrange)
                RingerModeType.NORMAL -> Triple(Icons.Filled.NotificationsActive, strings.ringerNormalShort, AetherGreen)
            }
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.22f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size((15f * scale).dp))
                    }
                },
                right = {
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        style = islandTextStyle(
                            fontSize = (13f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = color,
                            lineHeightMultiplier = 1.18f,
                        ),
                    )
                },
            )
        }

        is SystemEvent.TimerDone -> {
            CutoutAwareCompactRow(
                centerHoleGap = centerHoleGap,
                pillHeight = pillHeight,
                spacing = spacing,
                left = {
                    PulsingLiveDot(color = AetherOrange, size = (6.5f * scale).dp, active = true, allowMotion = LocalIslandPerformanceProfile.current.allowAuraAnimation)
                    Icon(Icons.Filled.Timer, contentDescription = strings.cdTimerDone, tint = AetherOrange, modifier = Modifier.size((17f * scale).dp))
                },
                right = {
                    Text(
                        text = strings.timerDoneTitle(event.label),
                        maxLines = 1,
                        softWrap = false,
                        style = islandTextStyle(
                            fontSize = (13f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.18f,
                        ),
                    )
                },
            )
        }
    }
}

/** 雙活動分裂模式：右側獨立圓形衛星氣泡 */
@Composable
private fun SecondarySatelliteBubble(
    item: IslandItem,
    palette: IslandVisualPalette,
    size: Dp,
    settings: IslandSettings,
    strings: AppStrings,
    nowMillis: Long,
    fraction: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = Color(item.accentColor)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                alpha = fraction.coerceIn(0f, 1f)
                scaleX = 0.65f + 0.35f * fraction
                scaleY = 0.65f + 0.35f * fraction
            }
            .shadow(8.dp, CircleShape, ambientColor = accent.copy(alpha = 0.28f))
            .clip(CircleShape)
            .background(palette.fillBrush)
            .border(0.85.dp, palette.borderBrush, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = Color.White),
                onClick = onClick,
            ),
    ) {
        IslandOpticalSurface(
            accentColor = accent,
            expanded = false,
            isIdle = false,
            topCornerRadiusDp = size / 2f,
            bottomCornerRadiusDp = size / 2f,
            innerAmbientAlpha = palette.innerAmbientAlpha * 0.75f,
            topSpecularAlpha = palette.topSpecularAlpha,
            performanceProfile = LocalIslandPerformanceProfile.current,
            modifier = Modifier.matchParentSize(),
        )
        when (item) {
            is IslandItem.MusicItem -> ArtworkAvatar(
                bitmap = item.media.art,
                fallbackIcon = item.media.appIcon,
                size = size * 0.64f,
                cornerRadius = size,
                rotating = settings.rotatingArtwork && item.media.isPlaying,
                accentColor = accent,
                strings = strings,
            )

            is IslandItem.TimerItem -> CircularProgressRing(
                progress = if (item.totalMs > 0L) (item.remainingMs.toFloat() / item.totalMs).coerceIn(0f, 1f) else 0.72f,
                color = AetherOrange,
                size = size * 0.60f,
                strokeWidth = 2.4.dp,
            )

            is IslandItem.CallItem -> Icon(
                Icons.Filled.Call,
                contentDescription = strings.cdCall,
                tint = AetherGreen,
                modifier = Modifier.size(size * 0.48f),
            )

            is IslandItem.NavigationItem -> Icon(
                Icons.Filled.Navigation,
                contentDescription = strings.cdNavigation,
                tint = AetherBlue,
                modifier = Modifier.size(size * 0.48f),
            )

            is IslandItem.RecordingItem -> PulsingLiveDot(
                color = AetherRed,
                size = size * 0.26f,
                active = true,
                allowMotion = LocalIslandPerformanceProfile.current.allowAuraAnimation,
            )

            is IslandItem.DownloadItem -> {
                val p = if (item.activity.progressMax > 0) {
                    (item.activity.progress.toFloat() / item.activity.progressMax).coerceIn(0f, 1f)
                } else 0f
                CircularProgressRing(
                    progress = p,
                    color = accent,
                    size = size * 0.60f,
                    strokeWidth = 2.2.dp,
                    indeterminate = item.activity.progressIndeterminate || item.activity.progressMax <= 0,
                )
            }

            is IslandItem.NotificationItem -> NotificationAvatar(
                avatar = item.activity.appIcon ?: item.activity.largeIcon,
                fallback = Icons.Filled.Notifications,
                size = size * 0.60f,
                tint = accent,
            )

            is IslandItem.LiveOngoingItem -> NotificationAvatar(
                avatar = item.activity.appIcon ?: item.activity.largeIcon,
                fallback = Icons.Filled.NotificationsActive,
                size = size * 0.60f,
                tint = accent,
            )

            is IslandItem.SystemEventItem -> Icon(
                Icons.Filled.BatteryChargingFull,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(size * 0.48f),
            )

            is IslandItem.IdleItem -> PulsingLiveDot(
                color = AetherCyan,
                size = size * 0.24f,
                active = false,
                allowMotion = LocalIslandPerformanceProfile.current.allowAuraAnimation,
            )
        }
    }
}

// =========================================================================
// 展開卡片內容（Expanded）
// =========================================================================

@Composable
private fun ExpandedIslandBody(
    displayState: IslandDisplayState,
    settings: IslandSettings,
    strings: AppStrings,
    isEnglish: Boolean,
    batteryPercent: Int,
    isCharging: Boolean,
    isLocked: Boolean,
    nowMillis: Long,
    useLiveLeafClocks: Boolean = true,
    quickReplyKey: String?,
    flashlightOn: Boolean,
    hasFlashlight: Boolean = true,
    onCollapse: () -> Unit,
    onOpenApp: (IslandItem) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onMediaCustomAction: (MediaCustomActionItem) -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onOpenAudioOutput: () -> Unit = {},
    onPauseResumeTimer: () -> Unit,
    onAddMinuteTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onTriggerAction: (NotificationActivity, NotificationActionItem) -> Unit,
    onSendQuickReply: (NotificationActivity, NotificationActionItem, String) -> Unit,
    onOpenQuickReply: (String) -> Unit,
    onCloseQuickReply: () -> Unit,
    onSwipeDismiss: () -> Unit,
    onLaunchPackage: (String) -> Unit,
    onToggleFlashlight: () -> Unit,
    onQuickStartTimer: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onSelectIndex: (Int) -> Unit,
) {
    val item = displayState.primary
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (displayState.allItems.size > 1) {
            DualActivityExpandedHeader(
                items = displayState.allItems,
                selectedIndex = displayState.selectedIndex,
                strings = strings,
                onSelectIndex = onSelectIndex,
            )
        }

        when (item) {
            is IslandItem.MusicItem -> MusicExpanded(
                media = item.media,
                settings = settings,
                strings = strings,
                onOpenApp = { onOpenApp(item) },
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeekTo = onSeekTo,
                onMediaCustomAction = onMediaCustomAction,
                onToggleFavorite = onToggleFavorite,
                onOpenAudioOutput = onOpenAudioOutput,
            )

            is IslandItem.NotificationItem -> NotificationExpanded(
                activity = item.activity,
                settings = settings,
                strings = strings,
                isEnglish = isEnglish,
                isLocked = isLocked,
                nowMillis = nowMillis,
                useLiveLeafClocks = useLiveLeafClocks,
                isReplying = quickReplyKey == item.activity.key,
                onOpenApp = { onOpenApp(item) },
                onDismiss = onSwipeDismiss,
                onTriggerAction = { action -> onTriggerAction(item.activity, action) },
                onOpenQuickReply = { onOpenQuickReply(item.activity.key) },
                onCloseQuickReply = onCloseQuickReply,
                onSendQuickReply = { action, text -> onSendQuickReply(item.activity, action, text) },
            )

            is IslandItem.CallItem -> CallExpanded(
                activity = item.activity,
                strings = strings,
                nowMillis = nowMillis,
                useLiveLeafClocks = useLiveLeafClocks,
                onOpenApp = { onOpenApp(item) },
                onTriggerAction = { action -> onTriggerAction(item.activity, action) },
            )

            is IslandItem.TimerItem -> if (item.isCountDown) {
                CountdownTimerExpanded(
                    item = item,
                    strings = strings,
                    onPauseResume = onPauseResumeTimer,
                    onAddMinute = onAddMinuteTimer,
                    onCancel = onCancelTimer,
                    onTriggerAction = { act ->
                        item.externalActivity?.let { onTriggerAction(it, act) }
                    },
                    onOpenApp = { onOpenApp(item) },
                )
            } else {
                StopwatchExpanded(
                    item = item,
                    strings = strings,
                    onPauseResume = onPauseResumeTimer,
                    onCancel = onCancelTimer,
                    onTriggerAction = { act ->
                        item.externalActivity?.let { onTriggerAction(it, act) }
                    },
                    onOpenApp = { onOpenApp(item) },
                )
            }

            is IslandItem.NavigationItem -> NavigationExpanded(
                activity = item.activity,
                strings = strings,
                onOpenApp = { onOpenApp(item) },
                onTriggerAction = { onTriggerAction(item.activity, it) },
            )

            is IslandItem.RecordingItem -> {
                RecordingExpanded(
                    activity = item.activity,
                    nowMillis = nowMillis,
                    useLiveLeafClocks = useLiveLeafClocks,
                    strings = strings,
                    onOpenApp = { onOpenApp(item) },
                    onTriggerAction = { onTriggerAction(item.activity, it) },
                )
            }

            is IslandItem.DownloadItem -> DownloadExpanded(
                activity = item.activity,
                strings = strings,
                onOpenApp = { onOpenApp(item) },
                onTriggerAction = { onTriggerAction(item.activity, it) },
            )

            is IslandItem.LiveOngoingItem -> PersistentActivityExpanded(
                activity = item.activity,
                badgeColor = Color(item.accentColor),
                nowMillis = nowMillis,
                useLiveLeafClocks = useLiveLeafClocks,
                strings = strings,
                onOpenApp = { onOpenApp(item) },
                onTriggerAction = { onTriggerAction(item.activity, it) },
            )

            is IslandItem.SystemEventItem -> SystemEventExpanded(
                event = item.event,
                strings = strings,
                onCollapse = onCollapse,
            )

            is IslandItem.IdleItem -> IdleHubExpanded(
                settings = settings,
                strings = strings,
                batteryPercent = batteryPercent,
                isCharging = isCharging,
                nowMillis = nowMillis,
                useLiveLeafClocks = useLiveLeafClocks,
                flashlightOn = flashlightOn,
                hasFlashlight = hasFlashlight,
                onLaunchPackage = onLaunchPackage,
                onToggleFlashlight = onToggleFlashlight,
                onQuickStartTimer = onQuickStartTimer,
                onOpenSettings = onOpenSettings,
            )
        }

        // 多活動分頁指示圓點與計數膠囊（超過兩項活動時輔助呈現順序）
        if (displayState.allItems.size > 2) {
            val perf = LocalIslandPerformanceProfile.current
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    displayState.allItems.forEachIndexed { idx, it ->
                        val selected = idx == displayState.selectedIndex
                        val dotAccent = remember(it.accentColor) {
                            AetherGlassTokens.ensureDarkSurfaceTextColor(Color(it.accentColor))
                        }
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 18.dp else 5.dp,
                            animationSpec = IslandMotionEngine.animationSpec(
                                style = settings.animationStyle,
                                kind = IslandMotionTransitionKind.ACTIVITY_MORPH,
                                stiffnessScale = perf.springStiffnessScale,
                                reduceMotion = perf.isReduceMotion,
                            ),
                            label = "dotW$idx",
                        )
                        Box(
                            Modifier
                                .width(dotWidth.coerceAtLeast(2.dp))
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) dotAccent
                                    else Color.White.copy(alpha = 0.24f)
                                )
                                .clickable { onSelectIndex(idx) }
                        )
                    }
                }
                Text(
                    text = "${displayState.selectedIndex + 1}/${displayState.allItems.size}",
                    maxLines = 1,
                    softWrap = false,
                    style = islandTextStyle(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.62f),
                        lineHeightMultiplier = 1.1f,
                        tabularNums = true,
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 6.dp, vertical = 1.5.dp),
                )
            }
        }
    }
}

@Composable
private fun DualActivityExpandedHeader(
    items: List<IslandItem>,
    selectedIndex: Int,
    strings: AppStrings,
    onSelectIndex: (Int) -> Unit,
) {
    val perf = LocalIslandPerformanceProfile.current
    val shown = remember(items, selectedIndex) {
        val primaryIdx = selectedIndex.coerceIn(0, items.lastIndex)
        val secondaryIdx = (primaryIdx + 1) % items.size
        if (primaryIdx == secondaryIdx) listOf(primaryIdx to items[primaryIdx])
        else listOf(primaryIdx to items[primaryIdx], secondaryIdx to items[secondaryIdx])
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(3.dp),
    ) {
        shown.forEach { (idx, entry) ->
            val selected = idx == selectedIndex
            val entryAccent = remember(entry.accentColor) {
                AetherGlassTokens.ensureDarkSurfaceTextColor(Color(entry.accentColor))
            }
            val chipBg by animateColorAsState(
                targetValue = if (selected) Color.White.copy(alpha = 0.18f) else Color.Transparent,
                animationSpec = if (perf.isReduceMotion) snap() else tween(durationMillis = 160),
                label = "dualSegBg$idx",
            )
            val chipBorder by animateColorAsState(
                targetValue = if (selected) entryAccent.copy(alpha = 0.48f) else Color.Transparent,
                animationSpec = if (perf.isReduceMotion) snap() else tween(durationMillis = 160),
                label = "dualSegBorder$idx",
            )
            val icon = when (entry) {
                is IslandItem.MusicItem -> Icons.Filled.MusicNote
                is IslandItem.NotificationItem -> Icons.Filled.Notifications
                is IslandItem.CallItem -> Icons.Filled.Call
                is IslandItem.TimerItem -> Icons.Filled.Timer
                is IslandItem.NavigationItem -> Icons.Filled.Navigation
                is IslandItem.RecordingItem -> Icons.Filled.Mic
                is IslandItem.DownloadItem -> Icons.Filled.Download
                is IslandItem.LiveOngoingItem -> Icons.Filled.NotificationsActive
                is IslandItem.SystemEventItem -> when (entry.event) {
                    is SystemEvent.Charging -> Icons.Filled.BatteryChargingFull
                    is SystemEvent.BluetoothAudio -> Icons.Filled.BluetoothConnected
                    is SystemEvent.RingerMode -> Icons.Filled.Vibration
                    is SystemEvent.TimerDone -> Icons.Filled.Timer
                }
                is IslandItem.IdleItem -> Icons.Filled.Smartphone
            }
            val label = when (entry) {
                is IslandItem.MusicItem -> entry.media.title.ifBlank { entry.media.appLabel.ifBlank { strings.unknownTrack } }
                is IslandItem.NotificationItem -> entry.activity.appLabel.ifBlank { entry.activity.title }
                is IslandItem.CallItem -> entry.activity.title.ifBlank { strings.ongoingCallDefault }
                is IslandItem.TimerItem -> strings.localizeTimerLabel(entry.label, entry.isCountDown)
                is IslandItem.NavigationItem -> strings.navLabel
                is IslandItem.RecordingItem -> strings.recordingDefault
                is IslandItem.DownloadItem -> strings.downloadDefault
                is IslandItem.LiveOngoingItem -> entry.activity.appLabel.ifBlank { strings.ongoingBadgeLabel }
                is IslandItem.SystemEventItem -> when (val ev = entry.event) {
                    is SystemEvent.Charging -> "${ev.percent}%"
                    is SystemEvent.BluetoothAudio -> ev.deviceName.ifBlank { strings.btDeviceFallback }
                    is SystemEvent.RingerMode -> when (ev.mode) {
                        RingerModeType.SILENT -> strings.ringerSilentTitle
                        RingerModeType.VIBRATE -> strings.ringerVibrateTitle
                        RingerModeType.NORMAL -> strings.ringerNormalTitle
                    }
                    is SystemEvent.TimerDone -> strings.timerDoneExpandedTitle(ev.label)
                }
                is IslandItem.IdleItem -> "Aether"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(chipBg)
                    .border(
                        width = 0.75.dp,
                        color = chipBorder,
                        shape = RoundedCornerShape(13.dp),
                    )
                    .clickable { onSelectIndex(idx) }
                    .padding(horizontal = 10.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) entryAccent else Color.White.copy(alpha = 0.62f),
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = label,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = islandTextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
                        lineHeightMultiplier = 1.15f,
                    ),
                )
            }
        }
    }
}

@Composable
private fun MusicExpanded(
    media: MediaState,
    settings: IslandSettings,
    strings: AppStrings,
    onOpenApp: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onMediaCustomAction: (MediaCustomActionItem) -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenAudioOutput: () -> Unit,
) {
    val accent = Color(media.accentColor)
    val perf = LocalIslandPerformanceProfile.current
    val motionTuning = LocalIslandMotionTuning.current
    val artScale by animateFloatAsState(
        targetValue = if (media.isPlaying) 1f else 0.90f,
        animationSpec = IslandMotionEngine.animationSpec(
            style = settings.animationStyle,
            kind = IslandMotionTransitionKind.ACTIVITY_MORPH,
            stiffnessScale = perf.springStiffnessScale,
            reduceMotion = perf.isReduceMotion,
            tuning = motionTuning,
        ),
        label = "artPauseScale",
    )
    val flanking = remember(media.customActions, media.supportsRating) {
        AudioOutputResolver.selectFlankingActions(media.customActions, media.supportsRating)
    }
    val outputLabel = media.outputDeviceName.ifBlank {
        when (media.outputDeviceType) {
            AudioOutputType.BLUETOOTH -> strings.btDeviceFallback
            AudioOutputType.USB -> strings.audioOutputUsb
            AudioOutputType.WIRED -> strings.audioOutputWired
            AudioOutputType.SPEAKER_CAST -> strings.audioOutputCast
            AudioOutputType.PHONE -> strings.audioOutputPhone
        }
    }
    val outputIcon = when (media.outputDeviceType) {
        AudioOutputType.BLUETOOTH -> Icons.Filled.Headphones
        AudioOutputType.USB -> Icons.Filled.Usb
        AudioOutputType.WIRED -> Icons.Filled.Headset
        AudioOutputType.SPEAKER_CAST -> Icons.Filled.Cast
        AudioOutputType.PHONE -> Icons.Filled.Smartphone
    }

    // Top row: Artwork + generous two-line track title row alongside compact waveform, then artist/output/extra row
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    scaleX = artScale
                    scaleY = artScale
                }
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(15.dp),
                    ambientColor = accent.copy(alpha = 0.42f),
                    spotColor = accent.copy(alpha = 0.48f),
                )
                .clickable { onOpenApp() }
        ) {
            ArtworkAvatar(
                bitmap = media.art,
                fallbackIcon = media.appIcon,
                size = 56.dp,
                cornerRadius = 15.dp,
                rotating = settings.rotatingArtwork && media.isPlaying,
                accentColor = accent,
                strings = strings,
                borderAlpha = 0.24f,
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = media.title.ifBlank { strings.unknownTrack },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = islandTextStyle(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeightMultiplier = 1.24f,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenApp() },
                )
                IslandWaveform(
                    playing = media.isPlaying,
                    accentColor = accent,
                    multicolor = settings.multicolorVisualizer,
                    scale = 0.92f,
                    barHeightDp = 13f,
                    allowMotion = perf.allowWaveformMotion,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = listOf(media.artist, media.appLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = islandTextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.78f),
                        lineHeightMultiplier = 1.20f,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenApp() },
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                        .clickable(onClick = onOpenAudioOutput)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = outputIcon,
                        contentDescription = strings.cdAudioOutput,
                        tint = if (media.outputDeviceType == AudioOutputType.BLUETOOTH) {
                            shiftHue(accent, 18f)
                        } else {
                            Color.White.copy(alpha = 0.92f)
                        },
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = outputLabel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.94f),
                            lineHeightMultiplier = 1.12f,
                        ),
                        modifier = Modifier.widthIn(max = 96.dp),
                    )
                }
                flanking.extra.forEach { extra ->
                    MediaFlankActionButton(
                        action = extra,
                        accent = accent,
                        strings = strings,
                        size = 24.dp,
                        iconSize = 14.dp,
                        onClick = { onMediaCustomAction(extra) },
                    )
                }
            }
        }
    }

    // Colorful animated waveform seekbar (isolated leaf extrapolating smoothly while playing)
    if (media.durationMs > 0L) {
        val perf = LocalIslandPerformanceProfile.current
        MusicProgressLeafSection(
            media = media,
            accent = accent,
            multicolor = settings.multicolorVisualizer,
            allowMotion = perf.allowWaveformMotion,
            onSeekTo = onSeekTo,
        )
    } else if (media.isPlaying) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            PulsingLiveDot(
                color = accent,
                size = 6.dp,
                active = true,
                allowMotion = LocalIslandPerformanceProfile.current.allowAuraAnimation,
            )
            Text(
                text = strings.liveAudioLabel,
                maxLines = 1,
                softWrap = false,
                style = islandTextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.68f),
                    lineHeightMultiplier = 1.15f,
                ),
            )
        }
    }

    // 5-button transport deck: [Shuffle/Custom] — (Prev) (Play/Pause) (Next) — [Favorite/Rating/Custom]
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (flanking.left != null) {
            MediaFlankActionButton(
                action = flanking.left,
                accent = accent,
                strings = strings,
                size = 40.dp,
                iconSize = 21.dp,
                onClick = { onMediaCustomAction(flanking.left) },
            )
        } else {
            Spacer(Modifier.size(40.dp))
        }

        SpringCircleButton(
            icon = Icons.Filled.SkipPrevious,
            contentDescription = strings.cdPrevious,
            size = 44.dp,
            iconSize = 24.dp,
            background = Color.White.copy(alpha = 0.14f),
            tint = Color.White,
            borderColor = Color.White.copy(alpha = 0.22f),
            onClick = onPrevious,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.shadow(
                elevation = 16.dp,
                shape = CircleShape,
                ambientColor = accent.copy(alpha = 0.45f),
                spotColor = accent.copy(alpha = 0.55f),
            ),
        ) {
            SpringCircleButton(
                icon = if (media.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (media.isPlaying) strings.cdPause else strings.cdPlay,
                size = 56.dp,
                iconSize = 31.dp,
                background = Color.White,
                tint = Color.Black,
                borderColor = Color.White.copy(alpha = 0.65f),
                hasGlassSheen = false,
                onClick = onPlayPause,
            )
        }
        SpringCircleButton(
            icon = Icons.Filled.SkipNext,
            contentDescription = strings.cdNext,
            size = 44.dp,
            iconSize = 24.dp,
            background = Color.White.copy(alpha = 0.14f),
            tint = Color.White,
            borderColor = Color.White.copy(alpha = 0.22f),
            onClick = onNext,
        )

        when {
            flanking.right != null -> {
                MediaFlankActionButton(
                    action = flanking.right,
                    accent = accent,
                    strings = strings,
                    size = 40.dp,
                    iconSize = 21.dp,
                    isLikedOverride = if (flanking.right.kind == MediaCustomActionKind.FAVORITE) {
                        flanking.right.isActive || media.isLiked
                    } else null,
                    onClick = { onMediaCustomAction(flanking.right) },
                )
            }
            flanking.useRatingForRight -> {
                MediaRatingHeartButton(
                    liked = media.isLiked,
                    contentDescription = strings.cdFavorite,
                    size = 40.dp,
                    iconSize = 21.dp,
                    onClick = onToggleFavorite,
                )
            }
            else -> Spacer(Modifier.size(40.dp))
        }
    }
}

@Composable
private fun MediaFlankActionButton(
    action: MediaCustomActionItem,
    accent: Color,
    strings: AppStrings,
    size: Dp,
    iconSize: Dp,
    isLikedOverride: Boolean? = null,
    onClick: () -> Unit,
) {
    val active = isLikedOverride ?: action.isActive
    val tint = when {
        action.kind == MediaCustomActionKind.FAVORITE && active -> Color(0xFFFF4D6D)
        active -> shiftHue(accent, 14f)
        else -> Color.White.copy(alpha = 0.80f)
    }
    val cd = action.name.ifBlank {
        when (action.kind) {
            MediaCustomActionKind.SHUFFLE -> strings.cdShuffle
            MediaCustomActionKind.FAVORITE -> strings.cdFavorite
            MediaCustomActionKind.REPEAT -> strings.cdRepeat
            MediaCustomActionKind.OTHER -> strings.cdMusic
        }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val perf = LocalIslandPerformanceProfile.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = IslandMotionEngine.animationSpec(
            style = AnimationStyle.SNAPPY,
            kind = IslandMotionTransitionKind.PRESS,
            stiffnessScale = perf.springStiffnessScale,
            reduceMotion = perf.isReduceMotion,
            tuning = LocalIslandMotionTuning.current,
        ),
        label = "flankPress",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (active) tint.copy(alpha = 0.20f) else Color.Transparent)
            .then(
                if (active) Modifier.border(0.75.dp, tint.copy(alpha = 0.42f), CircleShape)
                else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tint),
                onClick = onClick,
            ),
    ) {
        val vector: ImageVector? = when (action.kind) {
            MediaCustomActionKind.SHUFFLE -> Icons.Filled.Shuffle
            MediaCustomActionKind.FAVORITE -> if (active) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
            MediaCustomActionKind.REPEAT -> Icons.Filled.Repeat
            MediaCustomActionKind.OTHER -> null
        }
        val bmp = action.icon?.takeIf { !it.isRecycled }
        when {
            bmp != null -> Image(
                painter = BitmapPainter(bmp.asImageBitmap()),
                contentDescription = cd,
                contentScale = ContentScale.Fit,
                colorFilter = if (action.iconIsColorized) null else ColorFilter.tint(tint),
                modifier = Modifier.size(iconSize),
            )
            vector != null -> Icon(
                imageVector = vector,
                contentDescription = cd,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
            else -> Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = cd,
                tint = tint,
                modifier = Modifier.size(iconSize),
            )
        }
        if (bmp == null && active && (action.kind == MediaCustomActionKind.SHUFFLE || action.kind == MediaCustomActionKind.REPEAT)) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
        }
    }
}

@Composable
private fun MediaRatingHeartButton(
    liked: Boolean,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    val heartColor = if (liked) Color(0xFFFF4D6D) else Color.White.copy(alpha = 0.80f)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val perf = LocalIslandPerformanceProfile.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else if (liked) 1.08f else 1f,
        animationSpec = IslandMotionEngine.animationSpec(
            style = AnimationStyle.SNAPPY,
            kind = IslandMotionTransitionKind.PRESS,
            stiffnessScale = perf.springStiffnessScale,
            reduceMotion = perf.isReduceMotion,
            tuning = LocalIslandMotionTuning.current,
        ),
        label = "heartScale",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (liked) heartColor.copy(alpha = 0.20f) else Color.Transparent)
            .then(
                if (liked) Modifier.border(0.75.dp, heartColor.copy(alpha = 0.44f), CircleShape)
                else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = heartColor),
                onClick = onClick,
            ),
    ) {
        Icon(
            imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = contentDescription,
            tint = heartColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun NotificationExpanded(
    activity: NotificationActivity,
    settings: IslandSettings,
    strings: AppStrings,
    isEnglish: Boolean,
    isLocked: Boolean,
    nowMillis: Long,
    useLiveLeafClocks: Boolean = true,
    isReplying: Boolean,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit,
    onTriggerAction: (NotificationActionItem) -> Unit,
    onOpenQuickReply: () -> Unit,
    onCloseQuickReply: () -> Unit,
    onSendQuickReply: (NotificationActionItem, String) -> Unit,
) {
    val accent = Color(activity.accentColor)
    val redacted = isLocked && settings.redactOnLockscreen
    val replyAction = activity.actions.firstOrNull { it.hasRemoteInput }

    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenApp() },
    ) {
        // 大頭貼 + 右下角 App 小角標
        Box(modifier = Modifier.size(46.dp)) {
            NotificationAvatar(
                avatar = if (redacted) activity.appIcon else (activity.largeIcon ?: activity.appIcon),
                fallback = Icons.Filled.Notifications,
                size = 44.dp,
                tint = accent,
            )
            if (!redacted && activity.largeIcon != null && activity.appIcon != null) {
                Image(
                    painter = BitmapPainter(activity.appIcon.asImageBitmap()),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .border(1.5.dp, Color.Black, CircleShape),
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (redacted) activity.appLabel else activity.title.ifBlank { activity.appLabel },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = islandTextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        lineHeightMultiplier = 1.24f,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                LiveRelativeTimeText(
                    postedAtMillis = activity.postedAtMillis,
                    isEnglish = isEnglish,
                    fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
                    style = islandTextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.56f),
                        lineHeightMultiplier = 1.15f,
                        tabularNums = true,
                    ),
                )
            }
            Text(
                text = activity.appLabel,
                maxLines = 1,
                softWrap = false,
                style = islandTextStyle(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = AetherGlassTokens.ensureDarkSurfaceTextColor(accent).copy(alpha = 0.96f),
                    lineHeightMultiplier = 1.20f,
                ),
            )
            Text(
                text = if (redacted) strings.redactedText else activity.text.ifBlank { strings.tapToOpenApp },
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = islandTextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.88f),
                    lineHeightMultiplier = 1.42f,
                ),
            )
        }
        SpringCircleButton(
            icon = Icons.Filled.Close,
            contentDescription = strings.cdClear,
            size = 26.dp,
            iconSize = 15.dp,
            background = Color.White.copy(alpha = 0.12f),
            tint = Color.White.copy(alpha = 0.8f),
            onClick = onDismiss,
        )
    }

    // 圖片預覽（BigPictureStyle）
    if (!redacted && activity.bigPicture != null && !activity.bigPicture.isRecycled && !isReplying) {
        Image(
            painter = BitmapPainter(activity.bigPicture.asImageBitmap()),
            contentDescription = strings.cdNotifImage,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onOpenApp() },
        )
    }

    // 內嵌 Quick Reply 輸入列
    if (isReplying && replyAction != null) {
        var replyText by remember(activity.key) { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            runCatching { focusRequester.requestFocus() }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        ) {
            Box(Modifier.weight(1f)) {
                if (replyText.isEmpty()) {
                    Text(
                        text = replyAction.remoteInputLabel ?: strings.replyPlaceholder,
                        maxLines = 1,
                        style = islandTextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.48f),
                            lineHeightMultiplier = 1.24f,
                        ),
                    )
                }
                BasicTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    textStyle = islandTextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White,
                        lineHeightMultiplier = 1.24f,
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(AetherCyan),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (replyText.isNotBlank()) {
                                onSendQuickReply(replyAction, replyText)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
            SpringCircleButton(
                icon = Icons.AutoMirrored.Filled.Send,
                contentDescription = strings.cdSendReply,
                size = 32.dp,
                iconSize = 16.dp,
                background = if (replyText.isNotBlank()) AetherBlue else Color.White.copy(alpha = 0.15f),
                tint = Color.White,
                onClick = {
                    if (replyText.isNotBlank()) onSendQuickReply(replyAction, replyText)
                    else onCloseQuickReply()
                },
            )
        }
    } else if (!redacted && activity.actions.isNotEmpty()) {
        // 真實 Android 通知動作按鈕列（依按鈕數量維持精緻比例，不拉伸單一按鈕）
        val visibleActions = activity.actions.take(3)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, if (visibleActions.size == 1) Alignment.End else Alignment.Start),
            modifier = Modifier.fillMaxWidth(),
        ) {
            visibleActions.forEach { action ->
                ActionPillButton(
                    text = action.title,
                    icon = if (action.hasRemoteInput) Icons.AutoMirrored.Filled.Reply else null,
                    background = if (action.hasRemoteInput) AetherBlue.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.17f),
                    tint = if (action.hasRemoteInput) Color(0xFFEAF5FF) else Color(0xFFF6F8FC),
                    borderColor = if (action.hasRemoteInput) Color(0xFF7BC0FF).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.26f),
                    modifier = if (visibleActions.size == 1) {
                        Modifier.widthIn(min = 108.dp, max = 180.dp)
                    } else {
                        Modifier.weight(1f)
                    },
                    onClick = {
                        if (action.hasRemoteInput) onOpenQuickReply()
                        else onTriggerAction(action)
                    },
                )
            }
        }
    }
}

@Composable
private fun CallExpanded(
    activity: NotificationActivity,
    strings: AppStrings,
    nowMillis: Long,
    useLiveLeafClocks: Boolean = true,
    onOpenApp: () -> Unit,
    onTriggerAction: (NotificationActionItem) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenApp() },
    ) {
        NotificationAvatar(
            avatar = activity.largeIcon ?: activity.appIcon,
            fallback = Icons.Filled.Call,
            size = 50.dp,
            tint = AetherGreen,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = activity.title.ifBlank { strings.ongoingCallDefault },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = islandTextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    lineHeightMultiplier = 1.24f,
                ),
            )
            if (activity.usesChronometer && activity.baseTimeMillis > 0L) {
                LiveElapsedText(
                    baseTimeMillis = activity.baseTimeMillis,
                    isPaused = activity.isPaused,
                    pausedDurationMs = activity.pausedDurationMs,
                    prefix = "${activity.appLabel} · ",
                    fallbackText = activity.text.ifBlank { activity.appLabel },
                    fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
                    style = islandTextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = AetherGreen,
                        lineHeightMultiplier = 1.20f,
                        tabularNums = true,
                    ),
                )
            } else {
                Text(
                    text = activity.text.ifBlank { activity.appLabel },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = islandTextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = AetherGreen,
                        lineHeightMultiplier = 1.20f,
                        tabularNums = true,
                    ),
                )
            }
        }
        val declineAction = activity.actions.firstOrNull {
            val t = it.title.lowercase()
            t.contains("掛斷") || t.contains("拒絕") || t.contains("decline") || t.contains("hang") || t.contains("end")
        }
        val answerAction = activity.actions.firstOrNull {
            val t = it.title.lowercase()
            t.contains("接聽") || t.contains("answer") || t.contains("accept")
        }
        if (declineAction != null) {
            SpringCircleButton(
                icon = Icons.Filled.CallEnd,
                contentDescription = declineAction.title,
                size = 44.dp,
                iconSize = 22.dp,
                background = AetherRed,
                tint = Color.White,
                onClick = { onTriggerAction(declineAction) },
            )
        }
        if (answerAction != null) {
            SpringCircleButton(
                icon = Icons.Filled.Call,
                contentDescription = answerAction.title,
                size = 44.dp,
                iconSize = 22.dp,
                background = AetherGreen,
                tint = Color.White,
                onClick = { onTriggerAction(answerAction) },
            )
        }
        if (declineAction == null && answerAction == null) {
            SpringCircleButton(
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = strings.cdOpenCall,
                size = 40.dp,
                iconSize = 20.dp,
                background = AetherGreen.copy(alpha = 0.25f),
                tint = AetherGreen,
                onClick = onOpenApp,
            )
        }
    }
}

@Composable
private fun CountdownTimerExpanded(
    item: IslandItem.TimerItem,
    strings: AppStrings,
    onPauseResume: () -> Unit,
    onAddMinute: () -> Unit,
    onCancel: () -> Unit,
    onTriggerAction: (NotificationActionItem) -> Unit,
    onOpenApp: () -> Unit,
) {
    val timerTint = if (item.isPaused) AetherOrange.copy(alpha = 0.72f) else AetherOrange
    val progress = if (item.totalMs > 0L) {
        (item.remainingMs.toFloat() / item.totalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0.72f
    }
    val statusText = if (item.isPaused) strings.timerStatusPaused else strings.timerStatusCountdown

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (item.externalActivity != null) onOpenApp() },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .background(
                    Brush.radialGradient(
                        listOf(timerTint.copy(alpha = 0.22f), Color.Transparent)
                    ),
                    CircleShape,
                ),
        ) {
            CircularProgressRing(
                progress = progress,
                color = timerTint,
                size = 44.dp,
                strokeWidth = 3.8.dp,
            )
            Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = null,
                tint = timerTint,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = strings.localizeTimerLabel(item.label, isCountDown = true),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = islandTextStyle(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    lineHeightMultiplier = 1.24f,
                ),
            )
            Text(
                text = statusText,
                maxLines = 1,
                softWrap = false,
                style = islandTextStyle(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.70f),
                    lineHeightMultiplier = 1.20f,
                ),
            )
        }
        LiveCountdownText(
            item = item,
            style = islandTextStyle(
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = timerTint,
                lineHeightMultiplier = 1.15f,
                tabularNums = true,
            ),
        )
    }

    if (item.totalMs > 0L) {
        LinearProgressIndicator(
            progress = { progress },
            color = timerTint,
            trackColor = Color.White.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
        )
    }

    if (item.externalActivity == null) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ActionPillButton(
                text = if (item.isPaused) strings.resumeLabel else strings.pauseLabel,
                icon = if (item.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                background = AetherOrange.copy(alpha = 0.22f),
                tint = AetherOrange,
                borderColor = AetherOrange.copy(alpha = 0.42f),
                modifier = Modifier.weight(1f),
                onClick = onPauseResume,
            )
            ActionPillButton(
                text = strings.addMinuteShort,
                icon = Icons.Filled.Add,
                background = Color.White.copy(alpha = 0.12f),
                tint = Color.White,
                modifier = Modifier.weight(0.9f),
                onClick = onAddMinute,
            )
            ActionPillButton(
                text = strings.cancelLabel,
                icon = Icons.Filled.Close,
                background = AetherRed.copy(alpha = 0.20f),
                tint = AetherRed,
                borderColor = AetherRed.copy(alpha = 0.36f),
                modifier = Modifier.weight(0.9f),
                onClick = onCancel,
            )
        }
    } else if (item.externalActivity.actions.isNotEmpty()) {
        val acts = item.externalActivity.actions.take(3)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, if (acts.size == 1) Alignment.End else Alignment.Start),
            modifier = Modifier.fillMaxWidth(),
        ) {
            acts.forEach { act ->
                ActionPillButton(
                    text = act.title,
                    icon = null,
                    background = AetherOrange.copy(alpha = 0.22f),
                    tint = AetherOrange,
                    borderColor = AetherOrange.copy(alpha = 0.42f),
                    modifier = if (acts.size == 1) Modifier.widthIn(min = 108.dp, max = 180.dp) else Modifier.weight(1f),
                    onClick = { onTriggerAction(act) },
                )
            }
        }
    }
}

@Composable
private fun StopwatchExpanded(
    item: IslandItem.TimerItem,
    strings: AppStrings,
    onPauseResume: () -> Unit,
    onCancel: () -> Unit,
    onTriggerAction: (NotificationActionItem) -> Unit,
    onOpenApp: () -> Unit,
) {
    val swTint = if (item.isPaused) AetherCyan.copy(alpha = 0.72f) else AetherCyan
    val sweepProgress = ((item.remainingMs % 60_000L) / 60_000f).coerceIn(0.04f, 1f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (item.externalActivity != null) onOpenApp() },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .background(
                    Brush.radialGradient(
                        listOf(swTint.copy(alpha = 0.20f), Color.Transparent)
                    ),
                    CircleShape,
                ),
        ) {
            CircularProgressRing(
                progress = sweepProgress,
                color = swTint,
                size = 44.dp,
                strokeWidth = 3.5.dp,
            )
            Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = null,
                tint = swTint,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = strings.localizeTimerLabel(item.label, isCountDown = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = islandTextStyle(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    lineHeightMultiplier = 1.24f,
                ),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                PulsingLiveDot(
                    color = swTint,
                    size = 6.dp,
                    active = !item.isPaused,
                    allowMotion = LocalIslandPerformanceProfile.current.allowAuraAnimation,
                )
                Text(
                    text = if (item.isPaused) strings.timerStatusPaused else strings.stopwatchRunningBadge,
                    maxLines = 1,
                    softWrap = false,
                    style = islandTextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.72f),
                        lineHeightMultiplier = 1.15f,
                    ),
                )
            }
        }
        StopwatchMillisText(item = item, color = swTint)
    }

    if (item.externalActivity == null) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ActionPillButton(
                text = if (item.isPaused) strings.resumeLabel else strings.pauseLabel,
                icon = if (item.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                background = AetherCyan.copy(alpha = 0.22f),
                tint = AetherCyan,
                borderColor = AetherCyan.copy(alpha = 0.42f),
                modifier = Modifier.weight(1f),
                onClick = onPauseResume,
            )
            ActionPillButton(
                text = strings.cancelLabel,
                icon = Icons.Filled.Close,
                background = AetherRed.copy(alpha = 0.20f),
                tint = AetherRed,
                borderColor = AetherRed.copy(alpha = 0.36f),
                modifier = Modifier.weight(1f),
                onClick = onCancel,
            )
        }
    } else if (item.externalActivity.actions.isNotEmpty()) {
        val acts = item.externalActivity.actions.take(3)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, if (acts.size == 1) Alignment.End else Alignment.Start),
            modifier = Modifier.fillMaxWidth(),
        ) {
            acts.forEach { act ->
                ActionPillButton(
                    text = act.title,
                    icon = null,
                    background = AetherCyan.copy(alpha = 0.20f),
                    tint = AetherCyan,
                    borderColor = AetherCyan.copy(alpha = 0.40f),
                    modifier = if (acts.size == 1) Modifier.widthIn(min = 108.dp, max = 180.dp) else Modifier.weight(1f),
                    onClick = { onTriggerAction(act) },
                )
            }
        }
    }
}

@Composable
private fun RecordingExpanded(
    activity: NotificationActivity,
    nowMillis: Long,
    useLiveLeafClocks: Boolean = true,
    strings: AppStrings,
    onOpenApp: () -> Unit,
    onTriggerAction: (NotificationActionItem) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenApp() },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(AetherRed.copy(alpha = 0.20f)),
        ) {
            Icon(Icons.Filled.Mic, contentDescription = strings.cdRecording, tint = AetherRed, modifier = Modifier.size(24.dp))
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = activity.title.ifBlank { strings.recordingDefault },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = islandTextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    lineHeightMultiplier = 1.24f,
                ),
            )
            Text(
                text = strings.recordingStatus,
                maxLines = 1,
                softWrap = false,
                style = islandTextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.68f),
                    lineHeightMultiplier = 1.20f,
                ),
            )
        }
        LiveElapsedText(
            baseTimeMillis = activity.baseTimeMillis,
            isPaused = activity.isPaused,
            pausedDurationMs = activity.pausedDurationMs,
            fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
            fallbackText = "00:00",
            style = islandTextStyle(
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = AetherRed,
                lineHeightMultiplier = 1.15f,
                tabularNums = true,
            ),
        )
        PulsingLiveDot(color = AetherRed, size = 8.dp, active = true, allowMotion = LocalIslandPerformanceProfile.current.allowAuraAnimation)
    }
    if (activity.actions.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            activity.actions.take(2).forEach { act ->
                ActionPillButton(
                    text = act.title,
                    icon = null,
                    background = AetherRed.copy(alpha = 0.22f),
                    tint = AetherRed,
                    modifier = Modifier.weight(1f),
                    onClick = { onTriggerAction(act) },
                )
            }
        }
    }
}

@Composable
private fun DownloadExpanded(
    activity: NotificationActivity,
    strings: AppStrings,
    onOpenApp: () -> Unit,
    onTriggerAction: (NotificationActionItem) -> Unit,
) {
    val accent = Color(activity.accentColor)
    val readableAccent = remember(activity.accentColor) {
        AetherGlassTokens.ensureDarkSurfaceTextColor(accent)
    }
    val hasDeterminate = activity.progressMax > 0 && !activity.progressIndeterminate
    val fraction = if (hasDeterminate) {
        (activity.progress.toFloat() / activity.progressMax.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenApp() },
    ) {
        NotificationAvatar(
            avatar = activity.appIcon,
            fallback = Icons.Filled.Download,
            size = 40.dp,
            tint = readableAccent,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = activity.title.ifBlank { strings.downloadDefault },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = islandTextStyle(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    lineHeightMultiplier = 1.24f,
                ),
            )
            if (activity.text.isNotBlank()) {
                Text(
                    text = activity.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = islandTextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.68f),
                        lineHeightMultiplier = 1.20f,
                    ),
                )
            }
        }
        if (hasDeterminate) {
            Text(
                text = "${(fraction * 100).toInt()}%",
                maxLines = 1,
                softWrap = false,
                style = islandTextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = readableAccent,
                    lineHeightMultiplier = 1.15f,
                    tabularNums = true,
                ),
            )
        }
    }
    if (hasDeterminate) {
        LinearProgressIndicator(
            progress = { fraction },
            color = readableAccent,
            trackColor = Color.White.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
        )
    } else {
        LinearProgressIndicator(
            color = accent,
            trackColor = Color.White.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
        )
    }
    if (activity.actions.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            activity.actions.take(2).forEach { act ->
                ActionPillButton(
                    text = act.title,
                    icon = null,
                    background = Color.White.copy(alpha = 0.12f),
                    tint = Color.White,
                    modifier = Modifier.weight(1f),
                    onClick = { onTriggerAction(act) },
                )
            }
        }
    }
}

@Composable
private fun NavigationExpanded(
    activity: NotificationActivity,
    strings: AppStrings,
    onOpenApp: () -> Unit,
    onTriggerAction: (NotificationActionItem) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenApp() },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.linearGradient(
                        listOf(AetherBlue.copy(alpha = 0.34f), AetherCyan.copy(alpha = 0.22f))
                    )
                )
                .border(0.85.dp, AetherCyan.copy(alpha = 0.44f), RoundedCornerShape(15.dp)),
        ) {
            Icon(
                imageVector = Icons.Filled.Navigation,
                contentDescription = strings.navLabel,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = activity.appLabel.ifBlank { strings.navLabel },
                    maxLines = 1,
                    softWrap = false,
                    style = islandTextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AetherCyan,
                        lineHeightMultiplier = 1.15f,
                    ),
                )
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(AetherBlue.copy(alpha = 0.22f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = strings.navActiveBadge,
                        maxLines = 1,
                        softWrap = false,
                        style = islandTextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF8CC8FF),
                            lineHeightMultiplier = 1.1f,
                        ),
                    )
                }
            }
            Text(
                text = activity.title.ifBlank { strings.navLabel },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = islandTextStyle(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    lineHeightMultiplier = 1.24f,
                ),
            )
            if (activity.text.isNotBlank()) {
                Text(
                    text = activity.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = islandTextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.78f),
                        lineHeightMultiplier = 1.32f,
                    ),
                )
            }
        }
    }
    val navActions = activity.actions.take(2)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, if (navActions.isEmpty()) Alignment.End else Alignment.Start),
        modifier = Modifier.fillMaxWidth(),
    ) {
        navActions.forEach { act ->
            ActionPillButton(
                text = act.title,
                icon = null,
                background = AetherBlue.copy(alpha = 0.22f),
                tint = Color(0xFF8CC8FF),
                borderColor = AetherBlue.copy(alpha = 0.42f),
                modifier = Modifier.weight(1f),
                onClick = { onTriggerAction(act) },
            )
        }
        ActionPillButton(
            text = strings.openButton,
            icon = Icons.AutoMirrored.Filled.OpenInNew,
            background = Color.White.copy(alpha = 0.12f),
            tint = Color.White,
            modifier = if (navActions.isEmpty()) {
                Modifier.widthIn(min = 104.dp, max = 168.dp)
            } else {
                Modifier.weight(0.9f)
            },
            onClick = onOpenApp,
        )
    }
}

@Composable
private fun PersistentActivityExpanded(
    activity: NotificationActivity,
    badgeColor: Color,
    nowMillis: Long,
    useLiveLeafClocks: Boolean = true,
    strings: AppStrings,
    onOpenApp: () -> Unit,
    onTriggerAction: (NotificationActionItem) -> Unit,
) {
    val readableBadge = remember(badgeColor) {
        AetherGlassTokens.ensureDarkSurfaceTextColor(badgeColor)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenApp() },
    ) {
        NotificationAvatar(
            avatar = activity.largeIcon ?: activity.appIcon,
            fallback = Icons.Filled.NotificationsActive,
            size = 44.dp,
            tint = readableBadge,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PulsingLiveDot(
                    color = readableBadge,
                    size = 6.dp,
                    active = true,
                    allowMotion = LocalIslandPerformanceProfile.current.allowAuraAnimation,
                )
                Text(
                    text = activity.appLabel.ifBlank { strings.ongoingBadgeLabel },
                    maxLines = 1,
                    softWrap = false,
                    style = islandTextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = readableBadge,
                        lineHeightMultiplier = 1.15f,
                    ),
                )
                if (activity.usesChronometer && activity.baseTimeMillis > 0L) {
                    LiveElapsedText(
                        baseTimeMillis = activity.baseTimeMillis,
                        isPaused = activity.isPaused,
                        pausedDurationMs = activity.pausedDurationMs,
                        fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
                        showWhenZero = false,
                        style = islandTextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.65f),
                            lineHeightMultiplier = 1.15f,
                            tabularNums = true,
                        ),
                    )
                }
            }
            Text(
                text = activity.title.ifBlank { activity.appLabel },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = islandTextStyle(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    lineHeightMultiplier = 1.28f,
                ),
            )
            if (activity.text.isNotBlank()) {
                Text(
                    text = activity.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = islandTextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.74f),
                        lineHeightMultiplier = 1.34f,
                    ),
                )
            }
        }
    }
    val actions = activity.actions.take(2)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, if (actions.isEmpty()) Alignment.End else Alignment.Start),
        modifier = Modifier.fillMaxWidth(),
    ) {
        actions.forEach { act ->
            ActionPillButton(
                text = act.title,
                icon = null,
                background = readableBadge.copy(alpha = 0.24f),
                tint = readableBadge,
                borderColor = readableBadge.copy(alpha = 0.48f),
                modifier = Modifier.weight(1f),
                onClick = { onTriggerAction(act) },
            )
        }
        ActionPillButton(
            text = strings.openButton,
            icon = Icons.AutoMirrored.Filled.OpenInNew,
            background = Color.White.copy(alpha = 0.17f),
            tint = Color(0xFFF6F8FC),
            borderColor = Color.White.copy(alpha = 0.26f),
            modifier = if (actions.isEmpty()) {
                Modifier.widthIn(min = 104.dp, max = 168.dp)
            } else {
                Modifier.weight(0.9f)
            },
            onClick = onOpenApp,
        )
    }
}

@Composable
private fun SystemEventExpanded(
    event: SystemEvent,
    strings: AppStrings,
    onCollapse: () -> Unit,
) {
    when (event) {
        is SystemEvent.Charging -> {
            val c = Color(event.accentArgb)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressRing(
                        progress = event.percent / 100f,
                        color = c,
                        size = 48.dp,
                        strokeWidth = 4.5.dp,
                    )
                    Icon(
                        imageVector = if (event.plugged) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                        contentDescription = null,
                        tint = c,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = strings.localizeChargingLabel(event.label, event.plugged),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.24f,
                        ),
                    )
                    Text(
                        text = if (event.plugged) strings.chargingPluggedDesc else strings.chargingBatteryDesc,
                        maxLines = 1,
                        softWrap = false,
                        style = islandTextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.68f),
                            lineHeightMultiplier = 1.20f,
                        ),
                    )
                }
                Text(
                    text = "${event.percent}%",
                    maxLines = 1,
                    softWrap = false,
                    style = islandTextStyle(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = c,
                        lineHeightMultiplier = 1.15f,
                        tabularNums = true,
                    ),
                )
            }
            LinearProgressIndicator(
                progress = { (event.percent / 100f).coerceIn(0f, 1f) },
                color = c,
                trackColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
            )
        }

        is SystemEvent.BluetoothAudio -> {
            val tint = if (event.connected) AetherBlue else Color(0xFF94A3B8)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.22f)),
                ) {
                    Icon(Icons.Filled.Headphones, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = if (event.connected) strings.btConnectedTitle else strings.btDisconnectedTitle,
                        maxLines = 1,
                        softWrap = false,
                        style = islandTextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.68f),
                            lineHeightMultiplier = 1.20f,
                        ),
                    )
                    Text(
                        text = event.deviceName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = islandTextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            lineHeightMultiplier = 1.24f,
                        ),
                    )
                }
                if (event.batteryPercent in 0..100) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        CircularProgressRing(
                            progress = event.batteryPercent / 100f,
                            color = if (event.batteryPercent <= 20) AetherRed else AetherGreen,
                            size = 38.dp,
                            strokeWidth = 3.5.dp,
                        )
                        Text(
                            text = "${event.batteryPercent}%",
                            maxLines = 1,
                            softWrap = false,
                            style = islandTextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.86f),
                                lineHeightMultiplier = 1.15f,
                                tabularNums = true,
                            ),
                        )
                    }
                }
            }
        }

        is SystemEvent.RingerMode -> {
            val (icon, title, desc, color) = when (event.mode) {
                RingerModeType.SILENT -> Quad(Icons.Filled.NotificationsOff, strings.ringerSilentTitle, strings.ringerSilentDesc, AetherRed)
                RingerModeType.VIBRATE -> Quad(Icons.Filled.Vibration, strings.ringerVibrateTitle, strings.ringerVibrateDesc, AetherOrange)
                RingerModeType.NORMAL -> Quad(Icons.Filled.NotificationsActive, strings.ringerNormalTitle, strings.ringerNormalDesc, AetherGreen)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.22f)),
                ) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        maxLines = 1,
                        style = islandTextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = color,
                            lineHeightMultiplier = 1.24f,
                        ),
                    )
                    Text(
                        text = desc,
                        maxLines = 1,
                        style = islandTextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.72f),
                            lineHeightMultiplier = 1.22f,
                        ),
                    )
                }
            }
        }

        is SystemEvent.TimerDone -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                PulsingLiveDot(color = AetherOrange, size = 12.dp, active = true, allowMotion = LocalIslandPerformanceProfile.current.allowAuraAnimation)
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = strings.timerDoneExpandedTitle(event.label),
                        maxLines = 1,
                        style = islandTextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            lineHeightMultiplier = 1.24f,
                        ),
                    )
                    Text(
                        text = strings.timerDoneSub,
                        maxLines = 1,
                        style = islandTextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.68f),
                            lineHeightMultiplier = 1.20f,
                        ),
                    )
                }
                ActionPillButton(
                    text = strings.gotItButton,
                    icon = null,
                    background = AetherOrange,
                    tint = Color.Black,
                    onClick = onCollapse,
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun IdleHubExpanded(
    settings: IslandSettings,
    strings: AppStrings,
    batteryPercent: Int,
    isCharging: Boolean,
    nowMillis: Long,
    useLiveLeafClocks: Boolean = true,
    flashlightOn: Boolean,
    hasFlashlight: Boolean = true,
    onLaunchPackage: (String) -> Unit,
    onToggleFlashlight: () -> Unit,
    onQuickStartTimer: (Int) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val locale = if (strings.isEnglish) Locale.US else Locale.TAIWAN

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            LiveClockText(
                locale = locale,
                fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
                style = islandTextStyle(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    lineHeightMultiplier = 1.15f,
                    tabularNums = true,
                ),
            )
            LiveDateText(
                pattern = strings.datePattern,
                locale = locale,
                fixedNowMillis = if (useLiveLeafClocks) null else nowMillis,
                style = islandTextStyle(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.78f),
                    lineHeightMultiplier = 1.22f,
                ),
            )
        }
        val bPct = batteryPercent.coerceAtLeast(0)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = if (isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryFull,
                contentDescription = null,
                tint = if (isCharging) AetherGreen else if (bPct <= 20) AetherRed else Color.White,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = if (batteryPercent >= 0) "$batteryPercent%" else "--%",
                maxLines = 1,
                softWrap = false,
                style = islandTextStyle(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    lineHeightMultiplier = 1.15f,
                    tabularNums = true,
                ),
            )
        }
    }

    // 快捷最愛 App（待機中樞快捷啟動）
    if (settings.favoritePackages.isNotEmpty()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            settings.favoritePackages.take(5).forEach { pkg ->
                val bmp = remember(pkg) { AppIconCache.getOrLoad(context, pkg, 96) }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable { onLaunchPackage(pkg) },
                ) {
                    if (bmp != null && !bmp.isRecycled) {
                        Image(
                            painter = BitmapPainter(bmp.asImageBitmap()),
                            contentDescription = pkg,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp)),
                        )
                    } else {
                        Icon(
                            Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = pkg,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    // 快捷工具列：手電筒（僅有閃光燈裝置顯示） / 5 分倒數 / 設定
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (hasFlashlight) {
            ActionPillButton(
                text = if (flashlightOn) strings.flashlightOnButton else strings.flashlightOffButton,
                icon = Icons.Filled.FlashlightOn,
                background = if (flashlightOn) AetherOrange else Color.White.copy(alpha = 0.12f),
                tint = if (flashlightOn) Color.Black else Color.White,
                modifier = Modifier.weight(1f),
                onClick = onToggleFlashlight,
            )
        }
        ActionPillButton(
            text = strings.quickTimer5MinButton,
            icon = Icons.Filled.Timer,
            background = Color.White.copy(alpha = 0.12f),
            tint = AetherOrange,
            modifier = Modifier.weight(1f),
            onClick = { onQuickStartTimer(5) },
        )
        ActionPillButton(
            text = strings.settingsButton,
            icon = Icons.Filled.Settings,
            background = Color.White.copy(alpha = 0.12f),
            tint = AetherCyan,
            modifier = Modifier.weight(0.85f),
            onClick = onOpenSettings,
        )
    }
}

// =========================================================================
// 共用視覺元件
// =========================================================================

@Composable
private fun StopwatchMillisText(
    item: IslandItem.TimerItem,
    color: Color,
) {
    // Key strictly on identity/pause/direction/base — NEVER on item.remainingMs — so 500ms polls never stutter
    val anchorBase = item.liveBaseTimeMillis
    val initialMs = remember(item.id, item.isPaused, item.isCountDown, anchorBase) {
        if (!item.isPaused && anchorBase > 0L) {
            (System.currentTimeMillis() - anchorBase).coerceAtLeast(0L)
        } else {
            item.remainingMs.coerceAtLeast(0L)
        }
    }
    var elapsedMs by remember(item.id, item.isPaused, item.isCountDown, anchorBase) {
        mutableLongStateOf(initialMs)
    }
    LaunchedEffect(item.id, item.isPaused, item.isCountDown, anchorBase) {
        if (item.isPaused) return@LaunchedEffect
        val startElapsedRealtime = SystemClock.elapsedRealtime() - initialMs
        while (true) {
            withFrameMillis {
                elapsedMs = (SystemClock.elapsedRealtime() - startElapsedRealtime).coerceAtLeast(0L)
            }
        }
    }
    val displayMs = if (item.isPaused) item.remainingMs.coerceAtLeast(0L) else elapsedMs
    val label = Format.durationWithMillis(displayMs)
    val fontSize = if (label.length >= 10) 19.sp else 20.5.sp
    Text(
        text = label,
        maxLines = 1,
        softWrap = false,
        style = islandTextStyle(
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = color,
            lineHeightMultiplier = 1.15f,
            tabularNums = true,
        ),
    )
}

@Composable
private fun MusicProgressLeafSection(
    media: MediaState,
    accent: Color,
    multicolor: Boolean,
    allowMotion: Boolean,
    onSeekTo: (Long) -> Unit,
) {
    var draggingFraction by remember(media.title, media.packageName) { mutableStateOf<Float?>(null) }
    val livePosMs by rememberLiveMusicPositionMs(media = media, active = draggingFraction == null)
    val baseFraction = (livePosMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
    val displayFraction = draggingFraction ?: baseFraction
    val displayPosMs = (displayFraction * media.durationMs).toLong()

    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        LiquidWaveformSeekBar(
            progress = baseFraction,
            isPlaying = media.isPlaying,
            accentColor = accent,
            multicolor = multicolor,
            onSeekFraction = { draggingFraction = it },
            onSeekFinished = { f ->
                draggingFraction = null
                onSeekTo((f * media.durationMs).toLong())
            },
            allowMotion = allowMotion,
        )
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = Format.durationWithHours(displayPosMs),
                maxLines = 1,
                softWrap = false,
                style = islandTextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.72f),
                    lineHeightMultiplier = 1.15f,
                    tabularNums = true,
                ),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = Format.remainingNegative(displayPosMs, media.durationMs),
                maxLines = 1,
                softWrap = false,
                style = islandTextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.72f),
                    lineHeightMultiplier = 1.15f,
                    tabularNums = true,
                ),
            )
        }
    }
}

@Composable
private fun LiveCountdownText(
    item: IslandItem.TimerItem,
    style: TextStyle,
    fixedNowMillis: Long? = null,
) {
    LiveCountdownLeafText(
        id = item.id,
        remainingMs = item.remainingMs,
        isPaused = item.isPaused,
        isCountDown = item.isCountDown,
        anchorWallBaseMillis = item.liveBaseTimeMillis,
        displayFallback = item.displayFallback,
        style = style,
        fixedNowMillis = fixedNowMillis,
    )
}

@Composable
private fun ArtworkAvatar(
    bitmap: Bitmap?,
    fallbackIcon: Bitmap?,
    size: Dp,
    cornerRadius: Dp,
    rotating: Boolean,
    accentColor: Color,
    strings: AppStrings,
    borderAlpha: Float = 0f,
) {
    val spinTransition = rememberInfiniteTransition(label = "artSpin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "artSpinDeg",
    )
    val shape = RoundedCornerShape(cornerRadius)
    val chosen = bitmap?.takeIf { !it.isRecycled } ?: fallbackIcon?.takeIf { !it.isRecycled }
    val rimModifier = if (borderAlpha > 0.01f) {
        Modifier.border(0.75.dp, Color.White.copy(alpha = borderAlpha), shape)
    } else {
        Modifier
    }

    if (chosen != null) {
        Image(
            painter = BitmapPainter(chosen.asImageBitmap()),
            contentDescription = strings.cdArtwork,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    if (rotating) rotationZ = spinAngle
                }
                .clip(shape)
                .then(rimModifier),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            accentColor.copy(alpha = 0.34f),
                            accentColor.copy(alpha = 0.16f),
                        )
                    )
                )
                .then(rimModifier),
        ) {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = strings.cdMusic,
                tint = Color.White.copy(alpha = 0.94f),
                modifier = Modifier.size(size * 0.56f),
            )
        }
    }
}

@Composable
private fun NotificationAvatar(
    avatar: Bitmap?,
    fallback: ImageVector,
    size: Dp,
    tint: Color,
) {
    val valid = avatar?.takeIf { !it.isRecycled }
    if (valid != null) {
        Image(
            painter = BitmapPainter(valid.asImageBitmap()),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(0.65.dp, Color.White.copy(alpha = 0.18f), CircleShape),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(tint.copy(alpha = 0.30f), tint.copy(alpha = 0.14f))
                    )
                )
                .border(0.65.dp, tint.copy(alpha = 0.34f), CircleShape),
        ) {
            Icon(
                imageVector = fallback,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size * 0.56f),
            )
        }
    }
}

@Composable
private fun SpringCircleButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    background: Color,
    tint: Color,
    borderColor: Color = Color.White.copy(alpha = 0.16f),
    hasGlassSheen: Boolean = true,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val perf = LocalIslandPerformanceProfile.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = IslandMotionEngine.animationSpec(
            style = AnimationStyle.SNAPPY,
            kind = IslandMotionTransitionKind.PRESS,
            stiffnessScale = perf.springStiffnessScale,
            reduceMotion = perf.isReduceMotion,
            tuning = LocalIslandMotionTuning.current,
        ),
        label = "btnPress",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(background)
            .then(
                if (hasGlassSheen) {
                    Modifier.background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                        )
                    )
                } else {
                    Modifier
                }
            )
            .border(0.75.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tint),
                onClick = onClick,
            ),
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun ActionPillButton(
    text: String,
    icon: ImageVector?,
    background: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    borderColor: Color = Color.White.copy(alpha = 0.18f),
    onClick: () -> Unit,
) {
    val perf = LocalIslandPerformanceProfile.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !perf.isReduceMotion) 0.945f else 1f,
        animationSpec = IslandMotionEngine.animationSpec(
            style = AnimationStyle.SNAPPY,
            kind = IslandMotionTransitionKind.PRESS,
            stiffnessScale = perf.springStiffnessScale,
            reduceMotion = perf.isReduceMotion,
        ),
        label = "pillPress",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = 36.dp)
            .then(
                if (scale < 0.999f) {
                    Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(background)
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
                )
            )
            .border(0.75.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tint),
                onClick = onClick,
            )
            .padding(padding),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        }
        Text(
            text = text,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = islandTextStyle(
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                lineHeightMultiplier = 1.18f,
            ),
        )
    }
}
