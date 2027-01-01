package com.aether.dynamic.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.dynamic.island.AppThemeMode
import com.aether.dynamic.island.DevicePerformanceProfile
import com.aether.dynamic.util.Format

/**
 * Single compact Master Header card combining brand title, ONE non-duplicated status pill,
 * live mode description, native [LiquidGlassSwitch], and compact CI-compatible Start/Stop button.
 */
@Composable
fun DashboardMasterHeader(
    strings: AppStrings,
    running: Boolean,
    accessibilityActive: Boolean,
    canStart: Boolean,
    stopEnabled: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    val statusLine = when {
        running && accessibilityActive -> strings.controlRunningEnhanced
        running -> strings.controlRunning
        !canStart -> strings.controlNeedPermission
        else -> strings.controlReady
    }

    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = AetherShapes.hero,
        cornerRadiusDp = 28.dp,
        elevated = true,
        accentTint = if (running) AetherGreen else null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Aether Dynamic",
                        color = palette.textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = statusLine,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                LiquidGlassStatusPill(
                    text = if (running) strings.statusRunning else strings.statusStandby,
                    active = running,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                LiquidGlassSwitch(
                    checked = running,
                    enabled = running || canStart,
                    onCheckedChange = { enable ->
                        if (enable) onStart() else onStop()
                    },
                )
                Spacer(Modifier.weight(1f))
                if (running || stopEnabled) {
                    LiquidGlassButton(
                        text = strings.stopButton,
                        variant = LiquidGlassButtonVariant.DESTRUCTIVE,
                        compact = true,
                        onClick = onStop,
                    )
                } else {
                    LiquidGlassButton(
                        text = strings.startButton,
                        variant = LiquidGlassButtonVariant.PRIMARY,
                        enabled = canStart,
                        compact = true,
                        onClick = onStart,
                    )
                }
            }
        }
    }
}

/** Real 3-metric horizontal status summary card with zero decorative clutter. */
@Composable
fun DashboardStatusSummaryCard(
    strings: AppStrings,
    accessibilityActive: Boolean,
    performanceProfile: DevicePerformanceProfile,
    mediaPlaying: Boolean,
    activeCount: Int,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    val activityValue = when {
        mediaPlaying -> strings.metricActivityPlaying
        activeCount > 0 -> strings.metricActivityCount(activeCount)
        else -> strings.metricActivityIdle
    }
    LiquidGlassCard(
        title = strings.statusSummaryTitle,
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            MetricTile(
                label = strings.metricOverlayLabel,
                value = if (accessibilityActive) strings.metricOverlayEnhanced else strings.metricOverlayStandard,
                accent = if (accessibilityActive) AetherGreen else palette.accent,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = strings.metricDisplayLabel,
                value = "${performanceProfile.refreshBucketHz}Hz · ${strings.renderTierLabel(performanceProfile.effectiveTier)}",
                accent = palette.accentSecondary,
                modifier = Modifier.weight(1f),
            )
            MetricTile(
                label = strings.metricActivityLabel,
                value = activityValue,
                accent = if (mediaPlaying || activeCount > 0) AetherOrange else palette.textSecondary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = AetherGlassTheme.palette
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(AetherShapes.chip)
            .background(palette.glassSubtleFill)
            .border(0.75.dp, palette.divider, AetherShapes.chip)
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            color = palette.textTertiary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = if (accent == palette.textSecondary) palette.textPrimary else accent,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 2×2 grid of real, immediately functional Dashboard quick actions. */
@Composable
fun DashboardQuickActionsCard(
    strings: AppStrings,
    manualGameActive: Boolean,
    timerRemainingMs: Long,
    currentThemeMode: AppThemeMode,
    alignedFeedback: String?,
    onToggleGameMode: () -> Unit,
    onToggleQuickTimer: () -> Unit,
    onCycleTheme: () -> Unit,
    onAutoAlign: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidGlassCard(
        title = strings.quickActionsTitle,
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                QuickActionTile(
                    icon = Icons.Filled.SportsEsports,
                    title = strings.quickActionGameMode,
                    subtitle = if (manualGameActive) strings.gameModeActiveBadge else strings.gameModeInactiveBadge,
                    active = manualGameActive,
                    onClick = onToggleGameMode,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Filled.Timer,
                    title = strings.quickActionTimer5m,
                    subtitle = if (timerRemainingMs > 0L) Format.durationWithHours(timerRemainingMs) else strings.quickTimerChip(5),
                    active = timerRemainingMs > 0L,
                    accent = AetherOrange,
                    onClick = onToggleQuickTimer,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                QuickActionTile(
                    icon = Icons.Filled.Palette,
                    title = strings.quickActionTheme,
                    subtitle = strings.appThemeLabel(currentThemeMode),
                    active = currentThemeMode != AppThemeMode.SYSTEM,
                    onClick = onCycleTheme,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Filled.CenterFocusStrong,
                    title = strings.quickActionAlign,
                    subtitle = alignedFeedback ?: strings.detectAlignButton,
                    active = alignedFeedback != null,
                    accent = AetherGlassTheme.palette.accentSecondary,
                    onClick = onAutoAlign,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color? = null,
) {
    val palette = AetherGlassTheme.palette
    val motion = AetherGlassTheme.motion
    val resolvedAccent = accent ?: palette.accent
    val interaction = remember { MutableInteractionSource() }
    val scale = if (!motion.reduceMotion) {
        val pressed by interaction.collectIsPressedAsState()
        val pressFraction by animateFloatAsState(
            targetValue = if (pressed) 1f else 0f,
            animationSpec = motion.pressSpring(),
            label = "quickActionPress",
        )
        1f - 0.03f * pressFraction
    } else {
        1f
    }
    val shape = AetherShapes.button
    val fillBrush = if (active) {
        Brush.verticalGradient(
            colors = listOf(
                resolvedAccent.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
                resolvedAccent.copy(alpha = if (palette.isDark) 0.12f else 0.08f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                palette.glassElevatedFill.copy(alpha = if (palette.isDark) 0.14f else 0.72f),
                palette.glassSubtleFill,
            ),
        )
    }
    val borderColor = if (active) {
        resolvedAccent.copy(alpha = if (palette.isDark) 0.45f else 0.38f)
    } else {
        palette.divider
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .then(
                if (scale < 0.999f) {
                    Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 0.85.dp, color = borderColor, shape = shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (active) resolvedAccent else palette.textSecondary,
            modifier = Modifier.size(20.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = if (active) resolvedAccent else palette.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Compact Dashboard permissions summary replacing the long inline checklist.
 * Links to the dedicated [PermissionsScreen] for full controls and privacy disclosures.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardPermissionsSummaryCard(
    strings: AppStrings,
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    accessibilityGranted: Boolean,
    batteryIgnored: Boolean,
    grantedTotal: Int,
    allTotal: Int,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coreReady = overlayGranted && notificationGranted
    LiquidGlassCard(
        title = strings.permSummaryTitle,
        trailingBadge = {
            LiquidGlassCapsule(
                text = if (coreReady) strings.permSummaryReady(grantedTotal, allTotal) else strings.permSummaryMissingCore,
                active = true,
                tint = if (coreReady) AetherGreen else AetherOrange,
            )
        },
        modifier = modifier,
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            PermSummaryChip(strings.permChipOverlay, overlayGranted)
            PermSummaryChip(strings.permChipNotif, notificationGranted)
            PermSummaryChip(strings.permChipAccess, accessibilityGranted)
            PermSummaryChip(strings.permChipBattery, batteryIgnored)
        }
        Spacer(Modifier.height(12.dp))
        LiquidGlassButton(
            text = strings.permSummaryManageButton,
            variant = if (coreReady) LiquidGlassButtonVariant.SECONDARY else LiquidGlassButtonVariant.PRIMARY,
            onClick = onOpenPermissions,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PermSummaryChip(label: String, granted: Boolean) {
    LiquidGlassCapsule(
        text = label,
        icon = if (granted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
        tint = if (granted) AetherGreen else AetherGlassTheme.palette.textTertiary,
        active = granted,
    )
}
