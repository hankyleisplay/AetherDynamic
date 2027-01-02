package com.aether.dynamic.ui

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.island.DevicePerformanceProfile
import com.aether.dynamic.island.IslandCapsule
import com.aether.dynamic.island.IslandDisplayState
import com.aether.dynamic.island.IslandItem
import com.aether.dynamic.island.IslandPhase
import com.aether.dynamic.island.IslandSettings
import com.aether.dynamic.island.LocalIslandMotionTuning
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.island.MotionTuningOverrides
import com.aether.dynamic.island.NotificationActivity
import com.aether.dynamic.island.RenderQualityMode
import com.aether.dynamic.island.resolveIslandGlassBackend
import java.util.Locale
import kotlin.math.roundToInt

private enum class LabBackdropMode {
    CHECKERBOARD,
    GRADIENT,
    SCROLLABLE,
}

private enum class LabIslandPreset {
    IDLE,
    COMPACT,
    DUAL,
    EXPANDED_MUSIC,
    EXPANDED_NOTIF,
}

/**
 * Interactive Material Debug Lab for inspecting Native Liquid Glass 3.0 refraction,
 * Island Glass Engine AGSL rendering, and Motion Engine 3.0 springs.
 * Frame rate metrics are measured strictly via real Choreographer `withFrameNanos` deltas.
 */
@Composable
fun MaterialDebugLabScreen(
    settings: IslandSettings,
    strings: AppStrings,
    batteryPercent: Int,
    isCharging: Boolean,
    refreshRateHz: Float,
    isPowerSaveMode: Boolean,
    isReduceMotion: Boolean,
    isSoftwareRenderer: Boolean,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val palette = AetherGlassTheme.palette
    val layout = AetherGlassTheme.layout
    val isLowRam = remember(context) { DevicePerformanceProfile.isLowRam(context) }

    var labConfig by remember { mutableStateOf(LiquidGlassMaterialConfig.DEFAULT) }
    var backdropMode by remember { mutableStateOf(LabBackdropMode.CHECKERBOARD) }
    var useLegacySimulated by remember { mutableStateOf(false) }
    var islandPreset by remember { mutableStateOf(LabIslandPreset.COMPACT) }
    var observedPhase by remember { mutableStateOf(IslandPhase.COMPACT) }

    // Real Choreographer frame-time measurement over a rolling 30-frame window (never fake numbers)
    var measuredFps by remember { mutableFloatStateOf(0f) }
    var measuredFrameMs by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val deltas = LongArray(30)
        var count = 0
        var idx = 0
        var lastNs = 0L
        while (true) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs).coerceIn(1_000_000L, 500_000_000L)
                    deltas[idx] = dt
                    idx = (idx + 1) % deltas.size
                    if (count < deltas.size) count++
                    if (count >= 6 && idx % 6 == 0) {
                        var sum = 0L
                        for (i in 0 until count) sum += deltas[i]
                        val avgNs = sum.toDouble() / count.toDouble()
                        measuredFrameMs = (avgNs / 1_000_000.0).toFloat()
                        measuredFps = (1_000_000_000.0 / avgNs).toFloat()
                    }
                }
                lastNs = frameNs
            }
        }
    }

    val perfProfile = remember(
        settings.renderQualityMode,
        refreshRateHz,
        isLowRam,
        isPowerSaveMode,
        isReduceMotion,
        isSoftwareRenderer,
    ) {
        DevicePerformanceProfile.resolve(
            mode = settings.renderQualityMode,
            refreshRateHz = refreshRateHz,
            isLowRamDevice = isLowRam,
            isPowerSaveMode = isPowerSaveMode,
            sdkInt = Build.VERSION.SDK_INT,
            isReduceMotion = isReduceMotion,
            isSoftwareRenderer = isSoftwareRenderer,
        )
    }
    val diagnostics = remember(
        settings.renderQualityMode,
        isLowRam,
        isPowerSaveMode,
        isReduceMotion,
        isSoftwareRenderer,
    ) {
        AetherGlassTokens.diagnosePipeline(
            sdkInt = Build.VERSION.SDK_INT,
            mode = settings.renderQualityMode,
            isLowRamDevice = isLowRam,
            isPowerSaveMode = isPowerSaveMode,
            isReduceMotion = isReduceMotion,
            isSoftwareRenderer = isSoftwareRenderer,
        )
    }
    val islandBackend = remember(perfProfile, isSoftwareRenderer) {
        resolveIslandGlassBackend(
            sdkInt = Build.VERSION.SDK_INT,
            renderTier = perfProfile.effectiveTier,
            isReduceMotion = perfProfile.isReduceMotion,
            isSoftwareRenderer = isSoftwareRenderer,
        )
    }

    val pageScroll = rememberScrollState()
    val stageScroll = rememberScrollState()
    val lightShift by remember(pageScroll) {
        derivedStateOf { (pageScroll.value / 420f).coerceIn(0f, 3f) }
    }
    val stageSignal by remember(stageScroll, labConfig) {
        derivedStateOf { (stageScroll.value * 0.01f) + labConfig.refractionStrength + labConfig.blurRadiusDp * 0.01f }
    }

    val motionTuning = remember(labConfig.springDampingMultiplier, labConfig.springStiffnessMultiplier) {
        MotionTuningOverrides(
            dampingMultiplier = labConfig.springDampingMultiplier,
            stiffnessMultiplier = labConfig.springStiffnessMultiplier,
        )
    }

    val previewState = remember(islandPreset, strings) {
        buildLabDisplayState(islandPreset, strings)
    }
    val previewExpanded = islandPreset == LabIslandPreset.EXPANDED_MUSIC ||
        islandPreset == LabIslandPreset.EXPANDED_NOTIF

    CompositionLocalProvider(
        LocalGlassLightShift provides lightShift,
        LocalLiquidGlassTier provides diagnostics.tier,
        LocalLiquidGlassConfig provides labConfig,
        LocalIslandMotionTuning provides motionTuning,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (layout.useTwoColumns) layout.maxTwoColumnWidthDp.dp else layout.maxSingleColumnWidthDp.dp)
                    .verticalScroll(pageScroll)
                    .padding(horizontal = layout.horizontalPaddingDp.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(AetherSpacing.cardGap),
            ) {
                // Header with Back, Title, real Choreographer FPS pill, and Reset Defaults
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.permScreenBackDesc,
                            tint = palette.textPrimary,
                        )
                    }
                    Text(
                        text = strings.materialLabEntryTitle,
                        color = palette.textPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (measuredFps > 0f) {
                        LiquidGlassStatusPill(
                            text = String.format(Locale.US, "%.0f FPS · %.1fms", measuredFps, measuredFrameMs),
                            active = true,
                            activeColor = if (measuredFps >= refreshRateHz * 0.8f) Color(0xFF30D158) else Color(0xFFFF9F0A),
                        )
                    }
                    IconButton(onClick = { labConfig = LiquidGlassMaterialConfig.DEFAULT }) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = strings.materialLabResetButton,
                            tint = palette.textPrimary,
                        )
                    }
                }

                // Active Pipeline & Fallback Diagnostics Card
                LiquidGlassCard(title = strings.materialLabDiagnosticsTitle) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "API ${Build.VERSION.SDK_INT} · ${refreshRateHz.roundToInt()}Hz · " +
                                "In-App: ${diagnostics.tier.name} · Island: ${islandBackend.name}",
                            color = palette.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Fallback Reason: ${diagnostics.reason.name} · " +
                                "Backdrop Sampling: ${if (diagnostics.usesRealBackdropSampling) "REAL GPU" else "STATIC"} · " +
                                "AGSL Refraction: ${if (diagnostics.usesAgslRefraction) "ON" else "OFF"}",
                            color = palette.textSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                        )
                        Text(
                            text = strings.materialLabRealNote,
                            color = palette.textSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                        )
                        LiquidGlassChipRow(
                            items = RenderQualityMode.entries,
                            selected = settings.renderQualityMode,
                            labelOf = { strings.renderQualityLabel(it) },
                            onSelect = { mode -> onUpdateSettings { it.copy(renderQualityMode = mode) } },
                        )
                    }
                }

                // Interactive Optical Refraction Stage (Checkerboard / Gradient / Live Scrollable Content)
                LiquidGlassCard(title = strings.materialLabEntryTitle) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            LiquidGlassChip(
                                label = strings.materialLabBgChecker,
                                selected = backdropMode == LabBackdropMode.CHECKERBOARD,
                                onClick = { backdropMode = LabBackdropMode.CHECKERBOARD },
                            )
                            LiquidGlassChip(
                                label = strings.materialLabBgGradient,
                                selected = backdropMode == LabBackdropMode.GRADIENT,
                                onClick = { backdropMode = LabBackdropMode.GRADIENT },
                            )
                            LiquidGlassChip(
                                label = strings.materialLabBgScroll,
                                selected = backdropMode == LabBackdropMode.SCROLLABLE,
                                onClick = { backdropMode = LabBackdropMode.SCROLLABLE },
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            LiquidGlassChip(
                                label = strings.materialLabModeReal,
                                selected = !useLegacySimulated,
                                onClick = { useLegacySimulated = false },
                            )
                            LiquidGlassChip(
                                label = strings.materialLabModeLegacy,
                                selected = useLegacySimulated,
                                onClick = { useLegacySimulated = true },
                            )
                        }

                        val stageBackdrop = rememberLiquidGlassBackdropState()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(0.75.dp, palette.divider, RoundedCornerShape(22.dp)),
                        ) {
                            // Strictly non-recursive GPU recording source
                            LiquidGlassBackdropSource(
                                state = stageBackdrop,
                                enabled = diagnostics.tier != LiquidGlassTier.FROSTED_STATIC,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                when (backdropMode) {
                                    LabBackdropMode.CHECKERBOARD -> CheckerboardTestBackdrop()
                                    LabBackdropMode.GRADIENT -> VividGradientTestBackdrop()
                                    LabBackdropMode.SCROLLABLE -> ScrollableContentTestBackdrop(stageScroll)
                                }
                            }

                            // Floating optical lenses OUTSIDE LiquidGlassBackdropSource
                            CompositionLocalProvider(LocalGlassBackdropState provides stageBackdrop) {
                                if (layout.useTwoColumns) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 24.dp),
                                    ) {
                                        LabLensPreview(
                                            label = strings.materialLabModeReal,
                                            legacySimulated = false,
                                            config = labConfig,
                                            signal = stageSignal,
                                            modifier = Modifier.weight(1f).height(112.dp),
                                        )
                                        LabLensPreview(
                                            label = strings.materialLabModeLegacy,
                                            legacySimulated = true,
                                            config = labConfig,
                                            signal = stageSignal,
                                            modifier = Modifier.weight(1f).height(112.dp),
                                        )
                                    }
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                                    ) {
                                        LabLensPreview(
                                            label = if (useLegacySimulated) strings.materialLabModeLegacy else strings.materialLabModeReal,
                                            legacySimulated = useLegacySimulated,
                                            config = labConfig,
                                            signal = stageSignal,
                                            modifier = Modifier.fillMaxWidth().height(116.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Dynamic Island Live State Preview with PhaseTransitionTracker badge
                LiquidGlassCard(
                    title = strings.materialLabIslandPreviewTitle,
                    trailingBadge = {
                        LiquidGlassStatusPill(
                            text = strings.phaseLabel(observedPhase),
                            active = true,
                            activeColor = if (observedPhase == IslandPhase.TRANSITIONING) Color(0xFFFF9F0A) else palette.accent,
                        )
                    },
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            listOf(
                                LabIslandPreset.IDLE to "Idle",
                                LabIslandPreset.COMPACT to "Compact",
                                LabIslandPreset.DUAL to "Dual",
                                LabIslandPreset.EXPANDED_MUSIC to "Music",
                                LabIslandPreset.EXPANDED_NOTIF to "Notification",
                            ).forEach { (preset, label) ->
                                LiquidGlassChip(
                                    label = label,
                                    selected = islandPreset == preset,
                                    onClick = { islandPreset = preset },
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.TopCenter,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFF0A0E14))
                                .padding(horizontal = 10.dp, vertical = 18.dp),
                        ) {
                            IslandCapsule(
                                displayState = previewState,
                                settings = settings,
                                expanded = previewExpanded,
                                batteryPercent = batteryPercent,
                                isCharging = isCharging,
                                isLocked = false,
                                nowMillis = System.currentTimeMillis(),
                                quickReplyKey = null,
                                flashlightOn = false,
                                compactWindowMode = true,
                                performanceProfile = perfProfile,
                                onObservedPhaseChanged = { observedPhase = it },
                                onTapPrimary = {
                                    islandPreset = if (previewExpanded) LabIslandPreset.COMPACT else LabIslandPreset.EXPANDED_MUSIC
                                },
                                onLongPressPrimary = {},
                                onTapSecondary = {},
                                onSwipeCycle = {},
                                onSwipeDismiss = {},
                                onCollapse = { islandPreset = LabIslandPreset.COMPACT },
                                onOpenApp = {},
                                onPlayPause = {},
                                onNext = {},
                                onPrevious = {},
                                onSeekTo = {},
                                onPauseResumeTimer = {},
                                onAddMinuteTimer = {},
                                onCancelTimer = {},
                                onTriggerAction = { _, _ -> },
                                onSendQuickReply = { _, _, _ -> },
                                onOpenQuickReply = {},
                                onCloseQuickReply = {},
                                onLaunchPackage = {},
                                onToggleFlashlight = {},
                                onQuickStartTimer = {},
                                onOpenSettings = {},
                            )
                        }
                    }
                }

                // All 10 Live Optical & Spring Sliders
                LiquidGlassCard(title = strings.materialLabSlidersTitle) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassSlider(
                            label = strings.materialLabRefraction,
                            valueText = String.format(Locale.US, "%.2f", labConfig.refractionStrength),
                            value = labConfig.refractionStrength,
                            range = 0f..1f,
                            onValueChange = { labConfig = labConfig.copy(refractionStrength = it) },
                        )
                        LiquidGlassSlider(
                            label = strings.materialLabThickness,
                            valueText = "${labConfig.opticalThickness.roundToInt()} dp",
                            value = labConfig.opticalThickness,
                            range = 4f..44f,
                            onValueChange = { labConfig = labConfig.copy(opticalThickness = it) },
                        )
                        LiquidGlassSlider(
                            label = strings.materialLabBlur,
                            valueText = "${labConfig.blurRadiusDp.roundToInt()} dp",
                            value = labConfig.blurRadiusDp,
                            range = 0f..32f,
                            onValueChange = { labConfig = labConfig.copy(blurRadiusDp = it) },
                        )
                        LiquidGlassSlider(
                            label = strings.materialLabFresnel,
                            valueText = String.format(Locale.US, "%.2f", labConfig.fresnelIntensity),
                            value = labConfig.fresnelIntensity,
                            range = 0f..1f,
                            onValueChange = { labConfig = labConfig.copy(fresnelIntensity = it) },
                        )
                        LiquidGlassSlider(
                            label = strings.materialLabSpecular,
                            valueText = String.format(Locale.US, "%.2f", labConfig.specularIntensity),
                            value = labConfig.specularIntensity,
                            range = 0f..1f,
                            onValueChange = { labConfig = labConfig.copy(specularIntensity = it) },
                        )
                        LiquidGlassSlider(
                            label = strings.materialLabDispersion,
                            valueText = String.format(Locale.US, "%.2f", labConfig.chromaticDispersion),
                            value = labConfig.chromaticDispersion,
                            range = 0f..1f,
                            onValueChange = { labConfig = labConfig.copy(chromaticDispersion = it) },
                        )
                        LiquidGlassSlider(
                            label = strings.materialLabTint,
                            valueText = String.format(Locale.US, "%.2f", labConfig.tintOpacity),
                            value = labConfig.tintOpacity,
                            range = 0f..0.45f,
                            onValueChange = { labConfig = labConfig.copy(tintOpacity = it) },
                        )
                        LiquidGlassSlider(
                            label = strings.materialLabEdgeSoftness,
                            valueText = String.format(Locale.US, "%.1f px", labConfig.edgeSoftness),
                            value = labConfig.edgeSoftness,
                            range = 0.5f..6f,
                            onValueChange = { labConfig = labConfig.copy(edgeSoftness = it) },
                        )
                        LiquidGlassSlider(
                            label = strings.materialLabDamping,
                            valueText = String.format(Locale.US, "%.2fx", labConfig.springDampingMultiplier),
                            value = labConfig.springDampingMultiplier,
                            range = 0.65f..1.35f,
                            onValueChange = { labConfig = labConfig.copy(springDampingMultiplier = it) },
                        )
                        LiquidGlassSlider(
                            label = strings.materialLabStiffness,
                            valueText = String.format(Locale.US, "%.2fx", labConfig.springStiffnessMultiplier),
                            value = labConfig.springStiffnessMultiplier,
                            range = 0.65f..1.50f,
                            onValueChange = { labConfig = labConfig.copy(springStiffnessMultiplier = it) },
                        )
                        Spacer(Modifier.height(4.dp))
                        LiquidGlassButton(
                            text = strings.materialLabResetButton,
                            onClick = { labConfig = LiquidGlassMaterialConfig.DEFAULT },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun LabLensPreview(
    label: String,
    legacySimulated: Boolean,
    config: LiquidGlassMaterialConfig,
    signal: Float,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        cornerRadiusDp = 28.dp,
        tier = GlassSurfaceTier.FLOATING,
        materialConfig = config,
        legacySimulated = legacySimulated,
        invalidationSignal = signal,
        onClick = {},
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(14.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (legacySimulated) "Canvas / Overlay Fallback" else "GPU GraphicsLayer + AGSL",
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                )
            }
        }
    }
}

@Composable
private fun CheckerboardTestBackdrop() {
    val colors = remember {
        listOf(
            Color(0xFF0EA5E9), Color(0xFFF8FAFC),
            Color(0xFFF97316), Color(0xFF1E293B),
            Color(0xFF10B981), Color(0xFFFDE047),
            Color(0xFFEC4899), Color(0xFF0F172A),
        )
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cell = 28.dp.toPx()
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val color = colors[(r * 3 + c) % colors.size]
                drawRect(
                    color = color,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell + 1f, cell + 1f),
                )
            }
        }
    }
}

@Composable
private fun VividGradientTestBackdrop() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF0284C7),
                    Color(0xFF14B8A6),
                    Color(0xFFF59E0B),
                    Color(0xFFE11D48),
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
        drawCircle(
            color = Color(0xFFFDE047).copy(alpha = 0.85f),
            radius = size.minDimension * 0.28f,
            center = Offset(size.width * 0.24f, size.height * 0.36f),
        )
        drawCircle(
            color = Color(0xFF1E293B).copy(alpha = 0.72f),
            radius = size.minDimension * 0.24f,
            center = Offset(size.width * 0.78f, size.height * 0.64f),
        )
    }
}

@Composable
private fun ScrollableContentTestBackdrop(scrollState: androidx.compose.foundation.ScrollState) {
    val swatches = remember {
        listOf(
            Color(0xFF0284C7) to "Optical Refraction Line 01 · 折射測試",
            Color(0xFF10B981) to "Chromatic Edge Band 02 · 色散測試",
            Color(0xFFF59E0B) to "High-Contrast Text 03 · 銳利前景",
            Color(0xFFE11D48) to "Scroll Sync Verification 04 · 滾動同步",
            Color(0xFF475569) to "Depth Layer Check 05 · 景深層次",
        )
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .verticalScroll(scrollState)
            .padding(14.dp),
    ) {
        swatches.forEach { (tint, title) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tint)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Box(Modifier.size(22.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(140.dp))
    }
}

private fun buildLabDisplayState(preset: LabIslandPreset, strings: AppStrings): IslandDisplayState {
    val media = IslandItem.MusicItem(
        MediaState(
            packageName = "com.example.music",
            appLabel = "Aether Audio",
            title = "Midnight Refraction",
            artist = "Breakthrough Lab",
            isPlaying = true,
            positionMs = 64_000L,
            durationMs = 212_000L,
            accentColor = 0xFF22D3EE.toInt(),
        ),
    )
    val notif = IslandItem.NotificationItem(
        NotificationActivity(
            key = "lab-notif",
            packageName = "com.example.chat",
            appLabel = "Messages",
            kind = ActivityKind.NOTIFICATION,
            title = "Lin",
            text = strings.materialLabRealNote,
            accentColor = 0xFF34C759.toInt(),
            postedAtMillis = System.currentTimeMillis(),
        ),
    )
    return when (preset) {
        LabIslandPreset.IDLE -> IslandDisplayState(
            visible = true,
            primary = IslandItem.IdleItem,
            secondary = null,
            allItems = listOf(IslandItem.IdleItem),
            selectedIndex = 0,
            autoExpanded = false,
            unreadCount = 0,
        )
        LabIslandPreset.COMPACT, LabIslandPreset.EXPANDED_MUSIC -> IslandDisplayState(
            visible = true,
            primary = media,
            secondary = null,
            allItems = listOf(media),
            selectedIndex = 0,
            autoExpanded = false,
            unreadCount = 0,
        )
        LabIslandPreset.DUAL -> IslandDisplayState(
            visible = true,
            primary = media,
            secondary = notif,
            allItems = listOf(media, notif),
            selectedIndex = 0,
            autoExpanded = false,
            unreadCount = 1,
        )
        LabIslandPreset.EXPANDED_NOTIF -> IslandDisplayState(
            visible = true,
            primary = notif,
            secondary = null,
            allItems = listOf(notif),
            selectedIndex = 0,
            autoExpanded = false,
            unreadCount = 1,
        )
    }
}
