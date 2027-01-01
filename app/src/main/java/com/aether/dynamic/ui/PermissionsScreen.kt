package com.aether.dynamic.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri

/**
 * Dedicated full permissions & privacy screen navigated from the compact Dashboard summary card.
 * Keeps the main Dashboard scannable while providing full transparency and one-tap system deep links.
 */
@SuppressLint("BatteryLife")
@Composable
fun PermissionsScreen(
    strings: AppStrings,
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    accessibilityGranted: Boolean,
    batteryIgnored: Boolean,
    postNotifGranted: Boolean,
    btGranted: Boolean,
    onOpenNotificationsSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val palette = AetherGlassTheme.palette
    val scrollState = rememberScrollState()
    val lightShift by remember(scrollState) { derivedStateOf { (scrollState.value / 420f).coerceIn(0f, 3f) } }

    val grantedList = buildList {
        add(overlayGranted)
        add(notificationGranted)
        add(accessibilityGranted)
        add(batteryIgnored)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(postNotifGranted)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(btGranted)
    }
    val grantedCount = grantedList.count { it }
    val totalCount = grantedList.size

    CompositionLocalProvider(LocalGlassLightShift provides lightShift) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = AetherGlassTheme.layout.horizontalPaddingDp.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(AetherSpacing.cardGap),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LiquidGlassButton(
                        text = strings.permScreenBackDesc,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        compact = true,
                        onClick = onBack,
                    )
                    Text(
                        text = strings.permScreenTitle,
                        color = palette.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassCapsule(
                        text = strings.permSummaryReady(grantedCount, totalCount),
                        active = overlayGranted && notificationGranted,
                        tint = if (overlayGranted && notificationGranted) AetherGreen else AetherOrange,
                    )
                }

                LiquidGlassInfoBanner(text = strings.accessibilityPrivacyBanner)

                LiquidGlassCard(title = strings.permCoreGroupTitle) {
                    LiquidGlassPermissionRow(
                        title = strings.permOverlayTitle,
                        description = strings.permOverlayDesc,
                        granted = overlayGranted,
                        enabledLabel = strings.permEnabled,
                        setupLabel = strings.permSetup,
                        showDivider = true,
                        onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    "package:${context.packageName}".toUri(),
                                ),
                            )
                        },
                    )
                    LiquidGlassPermissionRow(
                        title = strings.permNotifAccessTitle,
                        description = strings.permNotifAccessDesc,
                        granted = notificationGranted,
                        enabledLabel = strings.permEnabled,
                        setupLabel = strings.permSetup,
                        onClick = onOpenNotificationsSettings,
                    )
                }

                LiquidGlassCard(title = strings.permOptionalGroupTitle) {
                    LiquidGlassPermissionRow(
                        title = strings.permAccessibilityTitle,
                        description = strings.permAccessibilityDesc,
                        granted = accessibilityGranted,
                        enabledLabel = strings.permEnabled,
                        setupLabel = strings.permSetup,
                        showDivider = true,
                        onClick = onOpenAccessibilitySettings,
                    )
                    LiquidGlassPermissionRow(
                        title = strings.permBatteryTitle,
                        description = strings.permBatteryDesc,
                        granted = batteryIgnored,
                        enabledLabel = strings.permEnabled,
                        setupLabel = strings.permSetup,
                        showDivider = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        "package:${context.packageName}".toUri(),
                                    ),
                                )
                            }.onFailure {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            }
                        },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        LiquidGlassPermissionRow(
                            title = strings.permPostNotifTitle,
                            description = strings.permPostNotifDesc,
                            granted = postNotifGranted,
                            enabledLabel = strings.permEnabled,
                            setupLabel = strings.permSetup,
                            showDivider = true,
                            onClick = {
                                (context as? ComponentActivity)?.let {
                                    ActivityCompat.requestPermissions(
                                        it,
                                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                                        1001,
                                    )
                                }
                            },
                        )
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        LiquidGlassPermissionRow(
                            title = strings.permBtTitle,
                            description = strings.permBtDesc,
                            granted = btGranted,
                            enabledLabel = strings.permEnabled,
                            setupLabel = strings.permSetup,
                            onClick = {
                                (context as? ComponentActivity)?.let {
                                    ActivityCompat.requestPermissions(
                                        it,
                                        arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                                        1002,
                                    )
                                }
                            },
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
