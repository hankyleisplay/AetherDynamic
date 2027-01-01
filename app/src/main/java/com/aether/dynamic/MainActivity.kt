package com.aether.dynamic

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.island.AnimationStyle
import com.aether.dynamic.island.AppLanguage
import com.aether.dynamic.island.AudioOutputType
import com.aether.dynamic.island.DeviceCutoutDetector
import com.aether.dynamic.island.DeviceCutoutProfile
import com.aether.dynamic.island.IdleStyle
import com.aether.dynamic.island.IslandAccessibilityService
import com.aether.dynamic.island.IslandBus
import com.aether.dynamic.island.IslandCapsule
import com.aether.dynamic.island.IslandDisplayState
import com.aether.dynamic.island.IslandItem
import com.aether.dynamic.island.IslandOverlayController
import com.aether.dynamic.island.IslandService
import com.aether.dynamic.island.IslandSettings
import com.aether.dynamic.island.IslandThemeStyle
import com.aether.dynamic.island.MediaCustomActionItem
import com.aether.dynamic.island.MediaCustomActionKind
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.island.NotificationActionItem
import com.aether.dynamic.island.NotificationActivity
import com.aether.dynamic.island.PersistenceMode
import com.aether.dynamic.island.Prefs
import com.aether.dynamic.island.SystemEvent
import com.aether.dynamic.island.TimerState
import com.aether.dynamic.notify.DynamicNotificationListener
import com.aether.dynamic.ui.AetherCyan
import com.aether.dynamic.ui.AetherDynamicTheme
import com.aether.dynamic.ui.AetherNavyBg
import com.aether.dynamic.ui.AetherNavyCard
import com.aether.dynamic.ui.AetherNavySurface
import com.aether.dynamic.ui.AppPickerSheet
import com.aether.dynamic.ui.AppStrings
import com.aether.dynamic.ui.AetherBlue
import com.aether.dynamic.ui.AetherGreen
import com.aether.dynamic.ui.AetherOrange
import com.aether.dynamic.ui.AetherRed
import com.aether.dynamic.ui.MarkdownText
import com.aether.dynamic.ui.OledCardBorder
import com.aether.dynamic.ui.Strings
import com.aether.dynamic.update.AppUpdater
import com.aether.dynamic.update.ReleaseInfo
import com.aether.dynamic.util.Format
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Aether Dynamic OLED 控制中心。
 * 首次啟動直接顯示「控制台」分頁，「Aether Dynamic」與「啟動動態島」按鈕位於首屏無需捲動。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IslandBus.updateSettings(Prefs.load(this))
        setContent {
            AetherDynamicTheme {
                ControlCenterApp()
            }
        }
    }
}

private enum class ControlTab(val icon: ImageVector) {
    HOME(Icons.Filled.Dashboard),
    APPS(Icons.Filled.Apps),
    APPEARANCE(Icons.Filled.AutoAwesome),
    BEHAVIOR(Icons.Filled.TouchApp),
}

private fun ControlTab.label(strings: AppStrings): String = when (this) {
    ControlTab.HOME -> strings.tabHome
    ControlTab.APPS -> strings.tabApps
    ControlTab.APPEARANCE -> strings.tabAppearance
    ControlTab.BEHAVIOR -> strings.tabBehavior
}

private enum class DemoScene {
    IDLE,
    MUSIC,
    SPLIT,
    NOTIFICATION,
    CALL,
    CHARGING,
    BLUETOOTH,
    TIMER,
    STOPWATCH,
    NAV,
    DOWNLOAD,
}

private fun DemoScene.label(strings: AppStrings): String = when (this) {
    DemoScene.IDLE -> strings.sceneIdle
    DemoScene.MUSIC -> strings.sceneMusic
    DemoScene.SPLIT -> strings.sceneSplit
    DemoScene.NOTIFICATION -> strings.sceneNotification
    DemoScene.CALL -> strings.sceneCall
    DemoScene.CHARGING -> strings.sceneCharging
    DemoScene.BLUETOOTH -> strings.sceneBluetooth
    DemoScene.TIMER -> strings.sceneTimer
    DemoScene.STOPWATCH -> strings.sceneStopwatch
    DemoScene.NAV -> strings.sceneNav
    DemoScene.DOWNLOAD -> strings.sceneDownload
}

@Composable
private fun ControlCenterApp() {
    val context = LocalContext.current
    val hostView = LocalView.current
    val settings by IslandBus.settings.collectAsState()
    val strings = remember(settings.language) { Strings.of(settings.language) }
    val serviceRunning by IslandBus.serviceRunning.collectAsState()
    val accessibilityActive by IslandBus.accessibilityActive.collectAsState()
    val battery by IslandBus.batteryPercent.collectAsState()
    val isCharging by IslandBus.isCharging.collectAsState()

    var currentTab by remember { mutableStateOf(ControlTab.HOME) }
    var resumeTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        hostView.post {
            runCatching {
                val profile = DeviceCutoutDetector.detect(context, hostView)
                IslandBus.updateDeviceMetrics(profile, fromActivityWindow = true)
                Prefs.saveDeviceMetrics(context, profile)
                val current = IslandBus.settings.value
                if (!current.hasManualPosition) {
                    val aligned = current.copy(
                        topOffsetDp = profile.recommendedTopOffsetDp,
                        horizontalOffsetDp = profile.recommendedHorizontalOffsetDp,
                        alignment = profile.recommendedAlignment,
                        pillHeightDp = profile.recommendedPillHeightDp,
                    )
                    if (aligned != current) {
                        Prefs.save(context, aligned)
                    }
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
                if (IslandBus.settings.value.enabled && IslandBus.serviceRunning.value) {
                    DynamicNotificationListener.syncActiveNotifications()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val overlayGranted = remember(resumeTick) { Settings.canDrawOverlays(context) }
    val notificationGranted = remember(resumeTick) { DynamicNotificationListener.isAccessGranted(context) }
    val accessibilityGranted = remember(resumeTick) { IslandAccessibilityService.isEnabled(context) }
    val batteryIgnored = remember(resumeTick) {
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true
    }
    val postNotifGranted = remember(resumeTick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val btGranted = remember(resumeTick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun updateSettings(transform: (IslandSettings) -> IslandSettings) {
        val next = transform(IslandBus.settings.value)
        Prefs.save(context, next)
        IslandAccessibilityService.syncOverlay()
        if (next.enabled) {
            if (IslandBus.serviceRunning.value || IslandBus.accessibilityActive.value) {
                IslandService.startIfEnabled(context)
                DynamicNotificationListener.syncActiveNotifications()
            }
        } else {
            IslandBus.clearSensitiveOnStop()
            IslandService.stop(context)
        }
    }

    Scaffold(
        containerColor = AetherNavyBg,
        bottomBar = {
            NavigationBar(
                containerColor = AetherNavySurface.copy(alpha = 0.96f),
                tonalElevation = 0.dp,
                modifier = Modifier.navigationBarsPadding(),
            ) {
                ControlTab.entries.forEach { tab ->
                    val tabLabel = tab.label(strings)
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tabLabel) },
                        label = { Text(tabLabel, fontSize = 11.5.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AetherBlue,
                            selectedTextColor = AetherBlue,
                            indicatorColor = AetherBlue.copy(alpha = 0.16f),
                            unselectedIconColor = Color.White.copy(alpha = 0.55f),
                            unselectedTextColor = Color.White.copy(alpha = 0.55f),
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0A0F1D), AetherNavyBg, Color(0xFF040508))
                    )
                )
                .statusBarsPadding()
                .padding(innerPadding),
        ) {
            when (currentTab) {
                ControlTab.HOME -> HomeTab(
                    settings = settings,
                    strings = strings,
                    serviceRunning = serviceRunning,
                    accessibilityActive = accessibilityActive,
                    overlayGranted = overlayGranted,
                    notificationGranted = notificationGranted,
                    accessibilityGranted = accessibilityGranted,
                    batteryIgnored = batteryIgnored,
                    postNotifGranted = postNotifGranted,
                    btGranted = btGranted,
                    batteryPercent = if (battery >= 0) battery else 84,
                    isCharging = isCharging,
                    onUpdateSettings = ::updateSettings,
                    onStart = {
                        val next = IslandBus.settings.value.copy(enabled = true)
                        Prefs.save(context, next)
                        IslandAccessibilityService.syncOverlay()
                        IslandService.startIfEnabled(context)
                        DynamicNotificationListener.syncActiveNotifications()
                    },
                    onStop = {
                        val next = IslandBus.settings.value.copy(enabled = false)
                        Prefs.save(context, next)
                        IslandBus.clearSensitiveOnStop()
                        IslandAccessibilityService.syncOverlay()
                        IslandService.stop(context)
                    },
                )

                ControlTab.APPS -> AppsTab(
                    settings = settings,
                    strings = strings,
                    onUpdateSettings = ::updateSettings,
                )

                ControlTab.APPEARANCE -> AppearanceTab(
                    settings = settings,
                    strings = strings,
                    batteryPercent = if (battery >= 0) battery else 84,
                    isCharging = isCharging,
                    onUpdateSettings = ::updateSettings,
                )

                ControlTab.BEHAVIOR -> BehaviorTab(
                    settings = settings,
                    strings = strings,
                    onUpdateSettings = ::updateSettings,
                )
            }
        }
    }
}

// =========================================================================
// 分頁 1：控制台（主開關 + 即時互動沙盒 + 權限引導 + 快速計時器）
// =========================================================================

@Composable
private fun HomeTab(
    settings: IslandSettings,
    strings: AppStrings,
    serviceRunning: Boolean,
    accessibilityActive: Boolean,
    overlayGranted: Boolean,
    notificationGranted: Boolean,
    accessibilityGranted: Boolean,
    batteryIgnored: Boolean,
    postNotifGranted: Boolean,
    btGranted: Boolean,
    batteryPercent: Int,
    isCharging: Boolean,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val context = LocalContext.current
    val timer by IslandBus.timer.collectAsState()
    val running = settings.enabled && (serviceRunning || accessibilityActive)
    val stopEnabled = running || serviceRunning || accessibilityActive || settings.enabled
    val canStart = overlayGranted || accessibilityGranted

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 頂部標題與狀態膠囊（首屏必現）
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Aether Dynamic",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = strings.headerSubtitle,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 12.sp,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (running) AetherGreen.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (running) AetherGreen else Color.White.copy(alpha = 0.45f))
                )
                Text(
                    text = if (running) strings.statusRunning else strings.statusStandby,
                    color = if (running) AetherGreen else Color.White.copy(alpha = 0.75f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // 主控啟動卡（確保啟動按鈕在首屏無需捲動即完全可見）
        GlassCard {
            Text(
                text = when {
                    running && accessibilityActive -> strings.controlRunningEnhanced
                    running -> strings.controlRunning
                    !canStart -> strings.controlNeedPermission
                    else -> strings.controlReady
                },
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onStart,
                    enabled = canStart && !running,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AetherBlue,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(strings.startButton, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onStop,
                    enabled = stopEnabled,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (stopEnabled) AetherRed.copy(alpha = 0.55f) else OledCardBorder),
                    modifier = Modifier.weight(0.7f),
                ) {
                    Text(strings.stopButton, color = if (stopEnabled) Color.White else Color.White.copy(alpha = 0.38f))
                }
            }
        }

        // 互動式即時動態島沙盒（可在 App 內直接體驗液態展開與特效）
        InteractiveSandboxCard(
            settings = settings,
            strings = strings,
            batteryPercent = batteryPercent,
            isCharging = isCharging,
        )

        // 權限清單
        GlassCard(title = strings.permissionsTitle) {
            PermissionChecklistRow(
                title = strings.permOverlayTitle,
                description = strings.permOverlayDesc,
                granted = overlayGranted,
                strings = strings,
                onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        )
                    )
                },
            )
            PermissionChecklistRow(
                title = strings.permNotifAccessTitle,
                description = strings.permNotifAccessDesc,
                granted = notificationGranted,
                strings = strings,
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
            )
            PermissionChecklistRow(
                title = strings.permAccessibilityTitle,
                description = strings.permAccessibilityDesc,
                granted = accessibilityGranted,
                strings = strings,
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
            )
            PermissionChecklistRow(
                title = strings.permBatteryTitle,
                description = strings.permBatteryDesc,
                granted = batteryIgnored,
                strings = strings,
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:${context.packageName}"),
                            )
                        )
                    }.onFailure {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionChecklistRow(
                    title = strings.permPostNotifTitle,
                    description = strings.permPostNotifDesc,
                    granted = postNotifGranted,
                    strings = strings,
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
                PermissionChecklistRow(
                    title = strings.permBtTitle,
                    description = strings.permBtDesc,
                    granted = btGranted,
                    strings = strings,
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

        // 內建倒數計時器
        GlassCard(title = strings.quickTimerTitle) {
            var remainingText by remember { mutableStateOf("") }
            LaunchedEffect(timer.endAtMillis, timer.isPaused, timer.pausedRemainingMs, strings.isEnglish) {
                while (true) {
                    val rem = timer.remainingAt(System.currentTimeMillis())
                    remainingText = if (rem > 0L) {
                        strings.timerRemainingText(Format.durationWithHours(rem), timer.isPaused)
                    } else ""
                    if (rem <= 0L || timer.isPaused) break
                    delay(400)
                }
            }
            if (remainingText.isNotBlank()) {
                Text(remainingText, color = AetherOrange, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                listOf(1, 5, 10, 15, 30).forEach { mins ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val total = mins * 60_000L
                            IslandBus.setTimer(
                                TimerState(
                                    endAtMillis = System.currentTimeMillis() + total,
                                    totalMs = total,
                                    label = strings.quickTimerLabel(mins),
                                )
                            )
                            if (!settings.enabled) onUpdateSettings { it.copy(enabled = true) }
                            IslandService.startIfEnabled(context)
                        },
                        label = { Text(strings.quickTimerChip(mins)) },
                    )
                }
            }
            if (timer.running) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { IslandBus.pauseOrResumeTimer() }) {
                        Text(if (timer.isPaused) strings.resumeLabel else strings.pauseLabel)
                    }
                    OutlinedButton(onClick = { IslandBus.addOneMinuteToTimer() }) {
                        Text(strings.addMinuteLong)
                    }
                    OutlinedButton(onClick = { IslandBus.setTimer(TimerState()) }) {
                        Text(strings.cancelLabel, color = AetherRed)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun InteractiveSandboxCard(
    settings: IslandSettings,
    strings: AppStrings,
    batteryPercent: Int,
    isCharging: Boolean,
) {
    var scene by remember { mutableStateOf(DemoScene.SPLIT) }
    var demoExpanded by remember { mutableStateOf(false) }
    var demoPlaying by remember { mutableStateOf(true) }
    var demoShuffleOn by remember { mutableStateOf(true) }
    var demoLiked by remember { mutableStateOf(true) }
    var demoRepeatOn by remember { mutableStateOf(false) }
    var demoPosMs by remember { mutableLongStateOf(82_000L) }
    var demoReplyKey by remember { mutableStateOf<String?>(null) }
    var demoFlash by remember { mutableStateOf(false) }
    var demoSelectedId by remember { mutableStateOf<String?>(null) }
    var demoNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var demoStopwatchBase by remember { mutableLongStateOf(System.currentTimeMillis() - 18_420L) }
    var demoTimerEnd by remember { mutableLongStateOf(System.currentTimeMillis() + 158_000L) }

    LaunchedEffect(scene, demoPlaying) {
        if (scene == DemoScene.STOPWATCH) {
            demoStopwatchBase = System.currentTimeMillis() - 18_420L
        } else if (scene == DemoScene.TIMER || scene == DemoScene.SPLIT) {
            demoTimerEnd = System.currentTimeMillis() + 158_000L
        }
        while (true) {
            demoNow = System.currentTimeMillis()
            if (demoPlaying && (scene == DemoScene.MUSIC || scene == DemoScene.SPLIT)) {
                demoPosMs = (demoPosMs + 500L).coerceAtMost(234_000L)
            }
            delay(500)
        }
    }

    val demoState = remember(
        scene,
        demoPlaying,
        demoShuffleOn,
        demoLiked,
        demoRepeatOn,
        demoPosMs,
        demoNow,
        demoSelectedId,
        settings.twoPopupsEnabled,
        strings,
        demoStopwatchBase,
        demoTimerEnd,
    ) {
        buildDemoDisplayState(
            scene = scene,
            playing = demoPlaying,
            shuffleOn = demoShuffleOn,
            liked = demoLiked,
            repeatOn = demoRepeatOn,
            positionMs = demoPosMs,
            nowMillis = demoNow,
            batteryPercent = batteryPercent,
            selectedId = demoSelectedId,
            twoPopups = settings.twoPopupsEnabled,
            strings = strings,
            stopwatchBaseMillis = demoStopwatchBase,
            timerEndMillis = demoTimerEnd,
        )
    }

    GlassCard(title = strings.sandboxTitle) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A2238), Color(0xFF0E1424))
                    )
                )
                .padding(horizontal = 8.dp, vertical = 14.dp),
        ) {
            IslandCapsule(
                displayState = demoState,
                settings = settings,
                expanded = demoExpanded,
                batteryPercent = batteryPercent,
                isCharging = isCharging || scene == DemoScene.CHARGING,
                isLocked = false,
                nowMillis = demoNow,
                quickReplyKey = demoReplyKey,
                flashlightOn = demoFlash,
                onTapPrimary = { demoExpanded = !demoExpanded; if (!demoExpanded) demoReplyKey = null },
                onLongPressPrimary = { demoExpanded = !demoExpanded },
                onTapSecondary = {
                    demoState.secondary?.let {
                        demoSelectedId = it.id
                        demoExpanded = true
                    }
                },
                onSwipeCycle = { delta ->
                    val items = demoState.allItems
                    if (items.size > 1) {
                        val nextIdx = (demoState.selectedIndex + delta).mod(items.size)
                        demoSelectedId = items[nextIdx].id
                    }
                },
                onSwipeDismiss = { scene = DemoScene.IDLE; demoExpanded = false },
                onCollapse = { demoExpanded = false; demoReplyKey = null },
                onOpenApp = {},
                onPlayPause = { demoPlaying = !demoPlaying },
                onNext = { demoPosMs = 0L },
                onPrevious = { demoPosMs = 0L },
                onSeekTo = { demoPosMs = it },
                onMediaCustomAction = { act ->
                    when (act.kind) {
                        MediaCustomActionKind.SHUFFLE -> demoShuffleOn = !demoShuffleOn
                        MediaCustomActionKind.FAVORITE -> demoLiked = !demoLiked
                        MediaCustomActionKind.REPEAT -> demoRepeatOn = !demoRepeatOn
                        MediaCustomActionKind.OTHER -> Unit
                    }
                },
                onToggleFavorite = { demoLiked = !demoLiked },
                onOpenAudioOutput = { scene = DemoScene.BLUETOOTH; demoExpanded = true },
                onPauseResumeTimer = {},
                onAddMinuteTimer = { demoTimerEnd += 60_000L },
                onCancelTimer = { scene = DemoScene.IDLE; demoExpanded = false },
                onTriggerAction = { _, _ -> demoExpanded = false },
                onSendQuickReply = { _, _, _ -> demoReplyKey = null; demoExpanded = false },
                onOpenQuickReply = { key -> demoReplyKey = key; demoExpanded = true },
                onCloseQuickReply = { demoReplyKey = null },
                onLaunchPackage = {},
                onToggleFlashlight = { demoFlash = !demoFlash },
                onQuickStartTimer = { scene = DemoScene.TIMER; demoExpanded = false },
                onOpenSettings = {},
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            DemoScene.entries.forEach { entry ->
                FilterChip(
                    selected = scene == entry,
                    onClick = {
                        scene = entry
                        demoSelectedId = null
                        demoReplyKey = null
                    },
                    label = { Text(entry.label(strings), fontSize = 12.sp) },
                )
            }
        }
    }
}

private fun buildDemoDisplayState(
    scene: DemoScene,
    playing: Boolean,
    shuffleOn: Boolean,
    liked: Boolean,
    repeatOn: Boolean,
    positionMs: Long,
    nowMillis: Long,
    batteryPercent: Int,
    selectedId: String?,
    twoPopups: Boolean,
    strings: AppStrings,
    stopwatchBaseMillis: Long,
    timerEndMillis: Long,
): IslandDisplayState {
    val music = IslandItem.MusicItem(
        MediaState(
            packageName = "com.spotify.music",
            appLabel = "Spotify",
            title = "Blinding Lights",
            artist = "The Weeknd",
            isPlaying = playing,
            positionMs = positionMs,
            durationMs = 234_000L,
            accentColor = 0xFFFF375F.toInt(),
            customActions = listOf(
                MediaCustomActionItem(
                    action = "shuffle",
                    name = strings.cdShuffle,
                    kind = MediaCustomActionKind.SHUFFLE,
                    isActive = shuffleOn,
                ),
                MediaCustomActionItem(
                    action = "favorite",
                    name = strings.cdFavorite,
                    kind = MediaCustomActionKind.FAVORITE,
                    isActive = liked,
                ),
                MediaCustomActionItem(
                    action = "repeat",
                    name = strings.cdRepeat,
                    kind = MediaCustomActionKind.REPEAT,
                    isActive = repeatOn,
                ),
            ),
            supportsRating = true,
            isLiked = liked,
            outputDeviceName = "Aether Buds Pro",
            outputDeviceType = AudioOutputType.BLUETOOTH,
        )
    )
    val timerItem = IslandItem.TimerItem(
        id = "demo:timer",
        label = strings.demoTimerLabel,
        remainingMs = (timerEndMillis - nowMillis).coerceAtLeast(0L),
        totalMs = 240_000L,
        isPaused = false,
        isCountDown = true,
        liveBaseTimeMillis = timerEndMillis,
    )
    val stopwatchItem = IslandItem.TimerItem(
        id = "demo:stopwatch",
        label = strings.demoStopwatchLabel,
        remainingMs = (nowMillis - stopwatchBaseMillis).coerceAtLeast(0L),
        totalMs = 0L,
        isPaused = false,
        isCountDown = false,
        liveBaseTimeMillis = stopwatchBaseMillis,
    )
    val replyNotif = IslandItem.NotificationItem(
        NotificationActivity(
            key = "demo:msg",
            packageName = "jp.naver.line.android",
            appLabel = "LINE",
            kind = ActivityKind.NOTIFICATION,
            title = strings.demoMsgTitle,
            text = strings.demoMsgBody,
            accentColor = 0xFF30D158.toInt(),
            actions = listOf(
                NotificationActionItem(0, strings.demoReplyAction, null, "reply", strings.demoReplyHint, hasRemoteInput = true),
                NotificationActionItem(1, strings.demoMarkReadAction, null),
            ),
            postedAtMillis = nowMillis - 30_000L,
        )
    )
    val callItem = IslandItem.CallItem(
        NotificationActivity(
            key = "demo:call",
            packageName = "com.android.dialer",
            appLabel = strings.demoCallApp,
            kind = ActivityKind.CALL,
            title = strings.demoCallTitle,
            text = strings.demoCallText,
            accentColor = 0xFF30D158.toInt(),
            isOngoing = true,
            usesChronometer = true,
            baseTimeMillis = nowMillis - 76_000L,
            actions = listOf(
                NotificationActionItem(0, strings.demoDecline, null),
                NotificationActionItem(1, strings.demoAnswer, null),
            ),
            postedAtMillis = nowMillis - 76_000L,
        )
    )
    val navItem = IslandItem.NavigationItem(
        NotificationActivity(
            key = "demo:nav",
            packageName = "com.google.android.apps.maps",
            appLabel = strings.demoNavApp,
            kind = ActivityKind.NAVIGATION,
            title = strings.demoNavTitle,
            text = strings.demoNavText,
            accentColor = 0xFF0A84FF.toInt(),
            isOngoing = true,
            postedAtMillis = nowMillis - 120_000L,
        )
    )
    val dlItem = IslandItem.DownloadItem(
        NotificationActivity(
            key = "demo:dl",
            packageName = "com.android.chrome",
            appLabel = "Chrome",
            kind = ActivityKind.DOWNLOAD,
            title = "AetherDynamic-v0.2.8.apk",
            text = strings.demoDlText,
            accentColor = 0xFF22D3EE.toInt(),
            isOngoing = true,
            progress = 68,
            progressMax = 100,
            postedAtMillis = nowMillis - 15_000L,
        )
    )

    val list: List<IslandItem> = when (scene) {
        DemoScene.IDLE -> emptyList()
        DemoScene.MUSIC -> listOf(music)
        DemoScene.SPLIT -> listOf(music, timerItem)
        DemoScene.NOTIFICATION -> listOf(replyNotif)
        DemoScene.CALL -> listOf(callItem)
        DemoScene.CHARGING -> listOf(
            IslandItem.SystemEventItem(
                SystemEvent.Charging(batteryPercent, true, strings.demoChargingLabel, 0xFF30D158.toInt(), nowMillis + 60_000L),
                0xFF30D158.toInt(),
            )
        )
        DemoScene.BLUETOOTH -> listOf(
            IslandItem.SystemEventItem(
                SystemEvent.BluetoothAudio("Aether Buds Pro", true, 92, nowMillis + 60_000L),
                0xFF0A84FF.toInt(),
            )
        )
        DemoScene.TIMER -> listOf(timerItem)
        DemoScene.STOPWATCH -> listOf(stopwatchItem)
        DemoScene.NAV -> listOf(navItem)
        DemoScene.DOWNLOAD -> listOf(dlItem)
    }

    if (list.isEmpty()) {
        return IslandDisplayState(
            visible = true,
            primary = IslandItem.IdleItem,
            secondary = null,
            allItems = emptyList(),
            selectedIndex = 0,
            autoExpanded = false,
            unreadCount = 0,
        )
    }
    val idx = selectedId?.let { id -> list.indexOfFirst { it.id == id }.takeIf { it >= 0 } } ?: 0
    val primary = list[idx]
    val secondary = if (twoPopups && list.size >= 2) list.firstOrNull { it.id != primary.id } else null
    return IslandDisplayState(
        visible = true,
        primary = primary,
        secondary = secondary,
        allItems = list,
        selectedIndex = idx,
        autoExpanded = false,
        unreadCount = if (scene == DemoScene.NOTIFICATION) 1 else 0,
    )
}

// =========================================================================
// 分頁 2：應用與即時動態（全 App 喚醒 + 搜尋式清單 + 快捷最愛）
// =========================================================================

@Composable
private fun AppsTab(
    settings: IslandSettings,
    strings: AppStrings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    var showAppPicker by remember { mutableStateOf(false) }
    var showFavoritesPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(strings.appsTitle, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(strings.appsSubtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 12.5.sp)

        GlassCard(title = strings.allAppsCardTitle) {
            ToggleRow(
                title = strings.allAppsToggleTitle,
                description = if (settings.allAppsEnabled) {
                    strings.allAppsEnabledDesc(settings.blockedPackages.size)
                } else {
                    strings.allAppsDisabledDesc(settings.allowedPackages.size)
                },
                checked = settings.allAppsEnabled,
            ) { onUpdateSettings { s -> s.copy(allAppsEnabled = it) } }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showAppPicker = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (settings.allAppsEnabled) strings.manageBlocklistButton
                    else strings.manageAllowlistButton
                )
            }
        }

        GlassCard(title = strings.liveActivitiesTitle) {
            ToggleRow(strings.liveMusicTitle, strings.liveMusicDesc, settings.musicEnabled) {
                onUpdateSettings { s -> s.copy(musicEnabled = it) }
            }
            ToggleRow(strings.liveNotifTitle, strings.liveNotifDesc, settings.notificationsEnabled) {
                onUpdateSettings { s -> s.copy(notificationsEnabled = it) }
            }
            ToggleRow(strings.liveOngoingTitle, strings.liveOngoingDesc, settings.ongoingLiveActivitiesEnabled) {
                onUpdateSettings { s -> s.copy(ongoingLiveActivitiesEnabled = it) }
            }
            ToggleRow(strings.liveCallTitle, strings.liveCallDesc, settings.callLiveEnabled) {
                onUpdateSettings { s -> s.copy(callLiveEnabled = it) }
            }
            ToggleRow(strings.liveTimerTitle, strings.liveTimerDesc, settings.timerEnabled) {
                onUpdateSettings { s -> s.copy(timerEnabled = it) }
            }
            ToggleRow(strings.liveNavTitle, strings.liveNavDesc, settings.navigationLiveEnabled) {
                onUpdateSettings { s -> s.copy(navigationLiveEnabled = it) }
            }
            ToggleRow(strings.liveDownloadTitle, strings.liveDownloadDesc, settings.downloadLiveEnabled) {
                onUpdateSettings { s -> s.copy(downloadLiveEnabled = it) }
            }
        }

        GlassCard(title = strings.systemEventsTitle) {
            ToggleRow(strings.sysChargingTitle, strings.sysChargingDesc, settings.chargingEnabled) {
                onUpdateSettings { s -> s.copy(chargingEnabled = it) }
            }
            ToggleRow(strings.sysBluetoothTitle, strings.sysBluetoothDesc, settings.bluetoothEventsEnabled) {
                onUpdateSettings { s -> s.copy(bluetoothEventsEnabled = it) }
            }
            ToggleRow(strings.sysRingerTitle, strings.sysRingerDesc, settings.ringerEventsEnabled) {
                onUpdateSettings { s -> s.copy(ringerEventsEnabled = it) }
            }
        }

        GlassCard(title = strings.favoritesCardTitle) {
            Text(
                text = if (settings.favoritePackages.isEmpty()) strings.favoritesEmptyDesc
                else strings.favoritesSelectedDesc(settings.favoritePackages.size),
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.5.sp,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showFavoritesPicker = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(strings.favoritesButton)
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    if (showAppPicker) {
        AppPickerSheet(
            title = if (settings.allAppsEnabled) strings.pickerBlocklistTitle else strings.pickerAllowlistTitle,
            subtitle = if (settings.allAppsEnabled) strings.pickerBlocklistSubtitle else strings.pickerAllowlistSubtitle,
            selectedPackages = if (settings.allAppsEnabled) settings.blockedPackages else settings.allowedPackages,
            strings = strings,
            onSelectionChanged = { next ->
                onUpdateSettings { s ->
                    if (s.allAppsEnabled) s.copy(blockedPackages = next)
                    else s.copy(allowedPackages = next)
                }
            },
            onDismiss = { showAppPicker = false },
        )
    }

    if (showFavoritesPicker) {
        AppPickerSheet(
            title = strings.pickerFavoritesTitle,
            subtitle = strings.pickerFavoritesSubtitle,
            selectedPackages = settings.favoritePackages.toSet(),
            maxSelection = 5,
            strings = strings,
            onSelectionChanged = { next ->
                onUpdateSettings { s -> s.copy(favoritePackages = next.toList()) }
            },
            onDismiss = { showFavoritesPicker = false },
        )
    }
}

// =========================================================================
// 分頁 3：外觀與動態特效
// =========================================================================

@Composable
private fun AppearanceTab(
    settings: IslandSettings,
    strings: AppStrings,
    batteryPercent: Int,
    isCharging: Boolean,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    var detectedProfile by remember { mutableStateOf<DeviceCutoutProfile?>(null) }
    LaunchedEffect(Unit) {
        hostView.post {
            runCatching {
                detectedProfile = DeviceCutoutDetector.detect(context, hostView)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(strings.appearanceTitle, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        // 主題風格
        GlassCard(title = strings.themeCardTitle) {
            IslandThemeStyle.entries.forEach { style ->
                FilterChip(
                    selected = settings.themeStyle == style,
                    onClick = { onUpdateSettings { s -> s.copy(themeStyle = style) } },
                    label = {
                        Text("${strings.themeLabel(style)} · ${strings.themeDesc(style)}", fontSize = 12.sp)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // 動畫曲線
        GlassCard(title = strings.animationCardTitle) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimationStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.animationStyle == style,
                        onClick = { onUpdateSettings { s -> s.copy(animationStyle = style) } },
                        label = { Text(strings.animationLabel(style)) },
                    )
                }
            }
        }

        // 持久顯示模式
        GlassCard(title = strings.persistenceCardTitle) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PersistenceMode.entries.forEach { pm ->
                    FilterChip(
                        selected = settings.persistenceMode == pm,
                        onClick = { onUpdateSettings { s -> s.copy(persistenceMode = pm) } },
                        label = { Text(strings.persistenceLabel(pm), fontSize = 12.sp) },
                    )
                }
            }
            if (settings.persistenceMode == PersistenceMode.ALWAYS_SHOW_PILL) {
                Spacer(Modifier.height(10.dp))
                Text(strings.idleContentLabel, color = Color.White.copy(alpha = 0.72f), fontSize = 12.5.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    IdleStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.idleStyle == style,
                            onClick = { onUpdateSettings { s -> s.copy(idleStyle = style) } },
                            label = { Text(strings.idleStyleLabel(style), fontSize = 12.sp) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A2238))
                    .padding(vertical = 12.dp),
            ) {
                IslandCapsule(
                    displayState = IslandDisplayState(true, IslandItem.IdleItem, null, emptyList(), 0, false, 0),
                    settings = settings,
                    expanded = false,
                    batteryPercent = batteryPercent,
                    isCharging = isCharging,
                    isLocked = false,
                    nowMillis = System.currentTimeMillis(),
                    quickReplyKey = null,
                    flashlightOn = false,
                    onTapPrimary = {},
                    onLongPressPrimary = {},
                    onTapSecondary = {},
                    onSwipeCycle = {},
                    onSwipeDismiss = {},
                    onCollapse = {},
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

        // 尺寸與挖孔對齊
        GlassCard(title = strings.positionCardTitle) {
            ToggleRow(
                title = strings.fillStatusBarTitle,
                description = strings.fillStatusBarDesc,
                checked = settings.fillStatusBarGap,
            ) { onUpdateSettings { s -> s.copy(fillStatusBarGap = it) } }
            Spacer(Modifier.height(8.dp))
            detectedProfile?.let { p ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = strings.deviceModelLine(p.displayName, p.formFactor, p.matchedModelProfile),
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = strings.cutoutDetectLine(
                            statusBarDp = p.statusBarHeightDp,
                            position = p.cutoutPosition,
                            usedHardwareCutout = p.usedHardwareCutout,
                            cutoutWidthDp = p.cutoutWidthDp,
                            cutoutHeightDp = p.cutoutHeightDp,
                        ),
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.5.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            OutlinedButton(
                onClick = {
                    val profile = DeviceCutoutDetector.detect(context, hostView)
                    detectedProfile = profile
                    IslandBus.updateDeviceMetrics(profile, fromActivityWindow = true)
                    Prefs.saveDeviceMetrics(context, profile)
                    onUpdateSettings { s ->
                        s.copy(
                            topOffsetDp = profile.recommendedTopOffsetDp,
                            horizontalOffsetDp = profile.recommendedHorizontalOffsetDp,
                            alignment = profile.recommendedAlignment,
                            pillHeightDp = profile.recommendedPillHeightDp,
                            hasManualPosition = false,
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(strings.detectAlignButton)
            }
            Spacer(Modifier.height(10.dp))
            LabeledSlider(strings.sliderTopOffset, "${settings.topOffsetDp} dp", settings.topOffsetDp.toFloat(), 0f..96f) {
                onUpdateSettings { s -> s.copy(topOffsetDp = it.toInt(), hasManualPosition = true) }
            }
            LabeledSlider(strings.sliderHorizOffset, "${settings.horizontalOffsetDp} dp", settings.horizontalOffsetDp.toFloat(), -120f..120f) {
                onUpdateSettings { s -> s.copy(horizontalOffsetDp = it.toInt(), hasManualPosition = true) }
            }
            LabeledSlider(strings.sliderPillHeight, "${settings.pillHeightDp} dp", settings.pillHeightDp.toFloat(), 28f..48f) {
                onUpdateSettings { s -> s.copy(pillHeightDp = it.toInt(), hasManualPosition = true) }
            }
            LabeledSlider(strings.sliderScale, "${(settings.scale * 100).toInt()}%", settings.scale, 0.85f..1.25f) {
                onUpdateSettings { s -> s.copy(scale = it) }
            }
            Spacer(Modifier.height(6.dp))
            Text(strings.alignmentLabel, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to strings.alignLeft, 1 to strings.alignCenter, 2 to strings.alignRight).forEach { (value, label) ->
                    FilterChip(
                        selected = settings.alignment == value,
                        onClick = { onUpdateSettings { s -> s.copy(alignment = value, hasManualPosition = true) } },
                        label = { Text(label) },
                    )
                }
            }
        }

        // 視覺特效開關
        GlassCard(title = strings.visualEffectsTitle) {
            ToggleRow(strings.fxEdgeGlowTitle, strings.fxEdgeGlowDesc, settings.edgeGlowEnabled) {
                onUpdateSettings { s -> s.copy(edgeGlowEnabled = it) }
            }
            ToggleRow(strings.fxMulticolorTitle, strings.fxMulticolorDesc, settings.multicolorVisualizer) {
                onUpdateSettings { s -> s.copy(multicolorVisualizer = it) }
            }
            ToggleRow(strings.fxRotatingTitle, strings.fxRotatingDesc, settings.rotatingArtwork) {
                onUpdateSettings { s -> s.copy(rotatingArtwork = it) }
            }
            ToggleRow(strings.fxAlbumBlurTitle, strings.fxAlbumBlurDesc, settings.albumArtBlurBg) {
                onUpdateSettings { s -> s.copy(albumArtBlurBg = it) }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

// =========================================================================
// 分頁 4：互動行為與系統更新
// =========================================================================

@Composable
private fun BehaviorTab(
    settings: IslandSettings,
    strings: AppStrings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(strings.behaviorTitle, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        // 語言切換（跟隨系統 / 繁體中文 / English）
        GlassCard(title = strings.languageCardTitle) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = settings.language == lang,
                        onClick = { onUpdateSettings { s -> s.copy(language = lang) } },
                        label = { Text(strings.languageOptionLabel(lang)) },
                    )
                }
            }
        }

        GlassCard(title = strings.gesturesCardTitle) {
            ToggleRow(strings.tapNotifOpenTitle, strings.tapNotifOpenDesc, settings.tapNotificationOpensApp) {
                onUpdateSettings { s -> s.copy(tapNotificationOpensApp = it) }
            }
            ToggleRow(strings.tapToExpandTitle, strings.tapToExpandDesc, settings.tapToExpand) {
                onUpdateSettings { s -> s.copy(tapToExpand = it) }
            }
            ToggleRow(strings.twoPopupsTitle, strings.twoPopupsDesc, settings.twoPopupsEnabled) {
                onUpdateSettings { s -> s.copy(twoPopupsEnabled = it) }
            }
            ToggleRow(strings.swipeDismissTitle, strings.swipeDismissDesc, settings.swipeToDismiss) {
                onUpdateSettings { s -> s.copy(swipeToDismiss = it) }
            }
            ToggleRow(strings.syncClearTitle, strings.syncClearDesc, settings.syncClearSystemNotification) {
                onUpdateSettings { s -> s.copy(syncClearSystemNotification = it) }
            }
            ToggleRow(strings.touchOutsideTitle, strings.touchOutsideDesc, settings.touchOutsideToCollapse) {
                onUpdateSettings { s -> s.copy(touchOutsideToCollapse = it) }
            }
            ToggleRow(strings.hapticTitle, strings.hapticDesc, settings.hapticFeedback) {
                onUpdateSettings { s -> s.copy(hapticFeedback = it) }
            }
        }

        GlassCard(title = strings.persistenceNotifCardTitle) {
            ToggleRow(strings.keepPersistentTitle, strings.keepPersistentDesc, settings.keepNotificationsPersistent) {
                onUpdateSettings { s -> s.copy(keepNotificationsPersistent = it) }
            }
            if (!settings.keepNotificationsPersistent) {
                LabeledSlider(
                    strings.notifDurationLabel,
                    strings.secondsLabel(settings.notificationDurationSec),
                    settings.notificationDurationSec.toFloat(),
                    3f..30f,
                ) { onUpdateSettings { s -> s.copy(notificationDurationSec = it.toInt()) } }
            }
            ToggleRow(strings.autoExpandTitle, strings.autoExpandDesc, settings.autoExpandNotifications) {
                onUpdateSettings { s -> s.copy(autoExpandNotifications = it) }
            }
            if (settings.autoExpandNotifications) {
                LabeledSlider(
                    strings.autoExpandDurationLabel,
                    strings.secondsLabel(settings.autoExpandSeconds),
                    settings.autoExpandSeconds.toFloat(),
                    2f..12f,
                ) { onUpdateSettings { s -> s.copy(autoExpandSeconds = it.toInt()) } }
            }
            LabeledSlider(
                strings.autoCollapseLabel,
                if (settings.autoCollapseSeconds == 0) strings.neverAutoCollapse else strings.secondsLabel(settings.autoCollapseSeconds),
                settings.autoCollapseSeconds.toFloat(),
                0f..30f,
            ) { onUpdateSettings { s -> s.copy(autoCollapseSeconds = it.toInt()) } }
        }

        GlassCard(title = strings.privacyCardTitle) {
            ToggleRow(strings.showOnLockTitle, strings.showOnLockDesc, settings.showOnLockscreen) {
                onUpdateSettings { s -> s.copy(showOnLockscreen = it) }
            }
            ToggleRow(strings.redactLockTitle, strings.redactLockDesc, settings.redactOnLockscreen) {
                onUpdateSettings { s -> s.copy(redactOnLockscreen = it) }
            }
            ToggleRow(strings.hideLandscapeTitle, strings.hideLandscapeDesc, settings.hideInLandscape) {
                onUpdateSettings { s -> s.copy(hideInLandscape = it) }
            }
        }

        UpdateSection(strings = strings)

        GlassCard(title = strings.aboutCardTitle) {
            Text(
                "Aether Dynamic v${BuildConfig.VERSION_NAME}\n${strings.aboutBody}",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

// =========================================================================
// 共用 UI 元件
// =========================================================================

@Composable
private fun GlassCard(
    title: String? = null,
    content: @Composable () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AetherNavyCard.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, OledCardBorder),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    color = AetherCyan,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
    }
}

@Composable
private fun PermissionChecklistRow(
    title: String,
    description: String,
    granted: Boolean,
    strings: AppStrings,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Icon(
            imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (granted) AetherGreen else Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = Color.White.copy(alpha = 0.58f), fontSize = 11.5.sp)
        }
        OutlinedButton(
            onClick = onClick,
            enabled = !granted,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, if (granted) AetherGreen.copy(alpha = 0.3f) else OledCardBorder),
        ) {
            Text(if (granted) strings.permEnabled else strings.permSetup, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(description, color = Color.White.copy(alpha = 0.56f), fontSize = 11.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AetherGreen,
            ),
        )
    }
}

@Composable
private fun LabeledSlider(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text(valueLabel, color = AetherBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = AetherBlue,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
            ),
        )
    }
}

@Composable
private fun UpdateSection(strings: AppStrings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember(strings.isEnglish) { mutableStateOf(strings.currentVersionText(BuildConfig.VERSION_NAME)) }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var busy by remember { mutableStateOf(false) }

    GlassCard(title = strings.updateCardTitle) {
        Text(status, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    busy = true
                    status = strings.checkingUpdate
                    scope.launch {
                        try {
                            val latest = AppUpdater.checkLatest()
                            release = latest
                            status = when {
                                latest == null -> strings.noReleaseFound
                                AppUpdater.isNewer(latest) -> strings.newVersionAvailableText(latest.tagName)
                                else -> strings.upToDateText(latest.tagName)
                            }
                        } catch (e: Exception) {
                            status = strings.checkFailedText(e.message)
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy,
            ) { Text(strings.checkUpdateButton) }

            val currentRelease = release
            if (currentRelease != null && AppUpdater.isNewer(currentRelease)) {
                Button(
                    onClick = {
                        busy = true
                        status = strings.downloadingAndVerifying
                        scope.launch {
                            try {
                                val file = AppUpdater.downloadAndVerify(context, currentRelease) { progress ->
                                    status = strings.downloadingProgressText((progress * 100).toInt())
                                }
                                status = strings.verifiedLaunchingInstaller
                                AppUpdater.launchInstaller(context, file)
                            } catch (e: Exception) {
                                status = strings.updateFailedText(e.message)
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                ) { Text(strings.downloadInstallButton) }
            }
        }
        val notes = release?.notes
        if (!notes.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            MarkdownText(markdown = notes)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            strings.updateSecurityNote,
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp,
        )
    }
}
