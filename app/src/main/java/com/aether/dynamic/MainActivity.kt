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
import com.aether.dynamic.ui.AppleBlue
import com.aether.dynamic.ui.AppleGreen
import com.aether.dynamic.ui.AppleOrange
import com.aether.dynamic.ui.AppleRed
import com.aether.dynamic.ui.MarkdownText
import com.aether.dynamic.ui.OledCardBorder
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

private enum class ControlTab(val label: String, val icon: ImageVector) {
    HOME("控制台", Icons.Filled.Dashboard),
    APPS("應用", Icons.Filled.Apps),
    APPEARANCE("外觀", Icons.Filled.AutoAwesome),
    BEHAVIOR("互動", Icons.Filled.TouchApp),
}

private enum class DemoScene(val label: String) {
    IDLE("待機"),
    MUSIC("音樂"),
    SPLIT("雙活動"),
    NOTIFICATION("通知回覆"),
    CALL("來電"),
    CHARGING("充電"),
    BLUETOOTH("藍牙耳機"),
    TIMER("計時器"),
    NAV("導航"),
    DOWNLOAD("下載"),
}

@Composable
private fun ControlCenterApp() {
    val context = LocalContext.current
    val hostView = LocalView.current
    val settings by IslandBus.settings.collectAsState()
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
                IslandBus.setStatusBarHeightDp(profile.statusBarHeightDp)
                IslandBus.setCutoutBottomDp(profile.cutoutBottomDp)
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
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.5.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AppleBlue,
                            selectedTextColor = AppleBlue,
                            indicatorColor = AppleBlue.copy(alpha = 0.16f),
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
                    onUpdateSettings = ::updateSettings,
                )

                ControlTab.APPEARANCE -> AppearanceTab(
                    settings = settings,
                    batteryPercent = if (battery >= 0) battery else 84,
                    isCharging = isCharging,
                    onUpdateSettings = ::updateSettings,
                )

                ControlTab.BEHAVIOR -> BehaviorTab(
                    settings = settings,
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
                    text = "全 App 喚醒 · Apple 液態動態島 · Pro 功能全開",
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 12.sp,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (running) AppleGreen.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (running) AppleGreen else Color.White.copy(alpha = 0.45f))
                )
                Text(
                    text = if (running) "運作中" else "待命",
                    color = if (running) AppleGreen else Color.White.copy(alpha = 0.75f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // 主控啟動卡（確保「啟動動態島」在首屏無需捲動即完全可見）
        GlassCard {
            Text(
                text = when {
                    running && accessibilityActive -> "動態島運作中（鎖屏與狀態列增強模式）"
                    running -> "動態島運作中"
                    !canStart -> "請先授權下方「懸浮窗權限」即可啟動"
                    else -> "準備就緒，點擊啟動頂部膠囊"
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
                        containerColor = AppleBlue,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("啟動動態島", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onStop,
                    enabled = stopEnabled,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (stopEnabled) AppleRed.copy(alpha = 0.55f) else OledCardBorder),
                    modifier = Modifier.weight(0.7f),
                ) {
                    Text("停止", color = if (stopEnabled) Color.White else Color.White.copy(alpha = 0.38f))
                }
            }
        }

        // 互動式即時動態島沙盒（可在 App 內直接體驗 Apple 液態展開與特效）
        InteractiveSandboxCard(
            settings = settings,
            batteryPercent = batteryPercent,
            isCharging = isCharging,
        )

        // 權限清單
        GlassCard(title = "權限與增強設定") {
            PermissionChecklistRow(
                title = "懸浮窗權限（必備）",
                description = "讓動態島浮在所有 App 上方",
                granted = overlayGranted,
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
                title = "通知存取權（必備）",
                description = "讓所有 App 通知、音樂、導航、計時器都能喚醒動態島",
                granted = notificationGranted,
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
            )
            PermissionChecklistRow(
                title = "進階鎖屏覆蓋（選配 · 無障礙）",
                description = "蓋過系統狀態列與鎖定畫面；僅繪製懸浮層，不讀取螢幕內容",
                granted = accessibilityGranted,
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
            )
            PermissionChecklistRow(
                title = "電池最佳化白名單（建議）",
                description = "避免系統在背景殺掉動態島服務",
                granted = batteryIgnored,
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
                    title = "通知顯示權限",
                    description = "顯示前景服務運作中常駐通知",
                    granted = postNotifGranted,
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
                    title = "藍牙耳機權限（選配）",
                    description = "連線藍牙耳機時顯示 AirPods 風格彈窗與電量",
                    granted = btGranted,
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
        GlassCard(title = "快速倒數計時器") {
            var remainingText by remember { mutableStateOf("") }
            LaunchedEffect(timer.endAtMillis, timer.isPaused, timer.pausedRemainingMs) {
                while (true) {
                    val rem = timer.remainingAt(System.currentTimeMillis())
                    remainingText = if (rem > 0L) {
                        val suffix = if (timer.isPaused) "（已暫停）" else ""
                        "剩餘 ${Format.durationWithHours(rem)}$suffix"
                    } else ""
                    if (rem <= 0L || timer.isPaused) break
                    delay(400)
                }
            }
            if (remainingText.isNotBlank()) {
                Text(remainingText, color = AppleOrange, fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                                    label = "$mins 分鐘倒數",
                                )
                            )
                            if (!settings.enabled) onUpdateSettings { it.copy(enabled = true) }
                            IslandService.startIfEnabled(context)
                        },
                        label = { Text("$mins 分") },
                    )
                }
            }
            if (timer.running) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { IslandBus.pauseOrResumeTimer() }) {
                        Text(if (timer.isPaused) "繼續" else "暫停")
                    }
                    OutlinedButton(onClick = { IslandBus.addOneMinuteToTimer() }) {
                        Text("+1 分鐘")
                    }
                    OutlinedButton(onClick = { IslandBus.setTimer(TimerState()) }) {
                        Text("取消", color = AppleRed)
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
    batteryPercent: Int,
    isCharging: Boolean,
) {
    var scene by remember { mutableStateOf(DemoScene.SPLIT) }
    var demoExpanded by remember { mutableStateOf(false) }
    var demoPlaying by remember { mutableStateOf(true) }
    var demoPosMs by remember { mutableLongStateOf(82_000L) }
    var demoReplyKey by remember { mutableStateOf<String?>(null) }
    var demoFlash by remember { mutableStateOf(false) }
    var demoSelectedId by remember { mutableStateOf<String?>(null) }
    var demoNow by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(scene, demoPlaying) {
        while (true) {
            demoNow = System.currentTimeMillis()
            if (demoPlaying && (scene == DemoScene.MUSIC || scene == DemoScene.SPLIT)) {
                demoPosMs = (demoPosMs + 500L).coerceAtMost(234_000L)
            }
            delay(500)
        }
    }

    val demoState = remember(scene, demoPlaying, demoPosMs, demoNow, demoSelectedId, settings.twoPopupsEnabled) {
        buildDemoDisplayState(
            scene = scene,
            playing = demoPlaying,
            positionMs = demoPosMs,
            nowMillis = demoNow,
            batteryPercent = batteryPercent,
            selectedId = demoSelectedId,
            twoPopups = settings.twoPopupsEnabled,
        )
    }

    GlassCard(title = "即時互動預覽（可點擊 / 長按 / 滑動）") {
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
                onPauseResumeTimer = {},
                onAddMinuteTimer = {},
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
                    label = { Text(entry.label, fontSize = 12.sp) },
                )
            }
        }
    }
}

private fun buildDemoDisplayState(
    scene: DemoScene,
    playing: Boolean,
    positionMs: Long,
    nowMillis: Long,
    batteryPercent: Int,
    selectedId: String?,
    twoPopups: Boolean,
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
        )
    )
    val timerItem = IslandItem.TimerItem(
        id = "demo:timer",
        label = "手沖咖啡",
        remainingMs = 158_000L,
        totalMs = 240_000L,
        isPaused = false,
        isCountDown = true,
    )
    val replyNotif = IslandItem.NotificationItem(
        NotificationActivity(
            key = "demo:msg",
            packageName = "jp.naver.line.android",
            appLabel = "LINE",
            kind = ActivityKind.NOTIFICATION,
            title = "林小宇",
            text = "晚上 7 點老地方見！順便幫我帶杯拿鐵 ☕",
            accentColor = 0xFF30D158.toInt(),
            actions = listOf(
                NotificationActionItem(0, "回覆", null, "reply", "輸入訊息…", hasRemoteInput = true),
                NotificationActionItem(1, "已讀", null),
            ),
            postedAtMillis = nowMillis - 30_000L,
        )
    )
    val callItem = IslandItem.CallItem(
        NotificationActivity(
            key = "demo:call",
            packageName = "com.android.dialer",
            appLabel = "電話",
            kind = ActivityKind.CALL,
            title = "陳建宏",
            text = "行動電話",
            accentColor = 0xFF30D158.toInt(),
            isOngoing = true,
            usesChronometer = true,
            baseTimeMillis = nowMillis - 76_000L,
            actions = listOf(
                NotificationActionItem(0, "掛斷", null),
                NotificationActionItem(1, "接聽", null),
            ),
            postedAtMillis = nowMillis - 76_000L,
        )
    )
    val navItem = IslandItem.NavigationItem(
        NotificationActivity(
            key = "demo:nav",
            packageName = "com.google.android.apps.maps",
            appLabel = "Google 地圖",
            kind = ActivityKind.NAVIGATION,
            title = "300 公尺後右轉",
            text = "信義路五段 · 預計 12 分鐘抵達",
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
            title = "AetherDynamic-v0.2.apk",
            text = "正在下載 · 剩餘 8 秒",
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
                SystemEvent.Charging(batteryPercent, true, "MagSafe 快速充電", 0xFF30D158.toInt(), nowMillis + 60_000L),
                0xFF30D158.toInt(),
            )
        )
        DemoScene.BLUETOOTH -> listOf(
            IslandItem.SystemEventItem(
                SystemEvent.BluetoothAudio("AirPods Pro", true, 92, nowMillis + 60_000L),
                0xFF0A84FF.toInt(),
            )
        )
        DemoScene.TIMER -> listOf(timerItem)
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
        Text("應用與即時動態", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("預設支援手機上所有 App 喚醒動態島，也能自行設定黑名單 / 白名單", color = Color.White.copy(alpha = 0.6f), fontSize = 12.5.sp)

        GlassCard(title = "全 App 喚醒設定") {
            ToggleRow(
                title = "所有 App 都能喚醒動態島",
                description = if (settings.allAppsEnabled) {
                    "已開啟（僅排除黑名單中的 ${settings.blockedPackages.size} 個 App）"
                } else {
                    "白名單模式（僅允許 ${settings.allowedPackages.size} 個 App）"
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
                    if (settings.allAppsEnabled) "管理黑名單（排除特定 App）"
                    else "選擇允許喚醒的 App 白名單"
                )
            }
        }

        GlassCard(title = "即時動態（Live Activities）") {
            ToggleRow("音樂與媒體", "封面、歌名、6 柱彩色波形與可拖曳進度條", settings.musicEnabled) {
                onUpdateSettings { s -> s.copy(musicEnabled = it) }
            }
            ToggleRow("所有通知彈出", "支援 MessagingStyle、大圖與快捷回覆", settings.notificationsEnabled) {
                onUpdateSettings { s -> s.copy(notificationsEnabled = it) }
            }
            ToggleRow("持續性即時動態", "外送進度、錄音/錄影、常駐工具等", settings.ongoingLiveActivitiesEnabled) {
                onUpdateSettings { s -> s.copy(ongoingLiveActivitiesEnabled = it) }
            }
            ToggleRow("來電與通話計時", "來電接聽/掛斷按鈕與即時通話秒數", settings.callLiveEnabled) {
                onUpdateSettings { s -> s.copy(callLiveEnabled = it) }
            }
            ToggleRow("計時器 / 碼錶", "支援內建與系統時鐘 App 倒數", settings.timerEnabled) {
                onUpdateSettings { s -> s.copy(timerEnabled = it) }
            }
            ToggleRow("地圖導航", "Google 地圖 / Waze 轉彎指示與預計抵達", settings.navigationLiveEnabled) {
                onUpdateSettings { s -> s.copy(navigationLiveEnabled = it) }
            }
            ToggleRow("下載與上傳進度", "動態顯示百分比與進度環", settings.downloadLiveEnabled) {
                onUpdateSettings { s -> s.copy(downloadLiveEnabled = it) }
            }
        }

        GlassCard(title = "系統事件彈窗") {
            ToggleRow("充電 / 快充 / 低電量 / 充飽", "MagSafe 風格綠色充電環與電量提示", settings.chargingEnabled) {
                onUpdateSettings { s -> s.copy(chargingEnabled = it) }
            }
            ToggleRow("藍牙耳機連線", "AirPods 風格彈窗與耳機電量環", settings.bluetoothEventsEnabled) {
                onUpdateSettings { s -> s.copy(bluetoothEventsEnabled = it) }
            }
            ToggleRow("靜音 / 震動 / 響鈴切換", "比照 iPhone 靜音鍵動畫提示", settings.ringerEventsEnabled) {
                onUpdateSettings { s -> s.copy(ringerEventsEnabled = it) }
            }
        }

        GlassCard(title = "待機快捷最愛 App（最多 5 個）") {
            Text(
                text = if (settings.favoritePackages.isEmpty()) "展開待機膠囊時可一鍵啟動最愛 App"
                else "已選擇 ${settings.favoritePackages.size} 個快捷 App",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.5.sp,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showFavoritesPicker = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("設定快捷啟動 App")
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    if (showAppPicker) {
        AppPickerSheet(
            title = if (settings.allAppsEnabled) "管理黑名單" else "選擇白名單",
            subtitle = if (settings.allAppsEnabled) "勾選的 App 將不會喚醒動態島" else "只有勾選的 App 可以喚醒動態島",
            selectedPackages = if (settings.allAppsEnabled) settings.blockedPackages else settings.allowedPackages,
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
            title = "待機快捷 App",
            subtitle = "展開待機膠囊時直接點擊啟動（最多 5 個）",
            selectedPackages = settings.favoritePackages.toSet(),
            maxSelection = 5,
            onSelectionChanged = { next ->
                onUpdateSettings { s -> s.copy(favoritePackages = next.toList()) }
            },
            onDismiss = { showFavoritesPicker = false },
        )
    }
}

// =========================================================================
// 分頁 3：外觀與 Apple 特效
// =========================================================================

@Composable
private fun AppearanceTab(
    settings: IslandSettings,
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
        Text("外觀與特效", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        // 主題風格
        GlassCard(title = "膠囊主題") {
            IslandThemeStyle.entries.forEach { style ->
                FilterChip(
                    selected = settings.themeStyle == style,
                    onClick = { onUpdateSettings { s -> s.copy(themeStyle = style) } },
                    label = {
                        Text("${style.label} · ${style.description}", fontSize = 12.sp)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // 動畫曲線
        GlassCard(title = "Apple 動畫物理") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimationStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.animationStyle == style,
                        onClick = { onUpdateSettings { s -> s.copy(animationStyle = style) } },
                        label = { Text(style.label) },
                    )
                }
            }
        }

        // 持久顯示模式
        GlassCard(title = "持久顯示（Apple 膠囊）") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PersistenceMode.entries.forEach { pm ->
                    FilterChip(
                        selected = settings.persistenceMode == pm,
                        onClick = { onUpdateSettings { s -> s.copy(persistenceMode = pm) } },
                        label = { Text(pm.label, fontSize = 12.sp) },
                    )
                }
            }
            if (settings.persistenceMode == PersistenceMode.ALWAYS_SHOW_PILL) {
                Spacer(Modifier.height(10.dp))
                Text("待機膠囊內容", color = Color.White.copy(alpha = 0.72f), fontSize = 12.5.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    IdleStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.idleStyle == style,
                            onClick = { onUpdateSettings { s -> s.copy(idleStyle = style) } },
                            label = { Text(style.label, fontSize = 12.sp) },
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
        GlassCard(title = "位置與尺寸（型號偵測與挖孔對齊）") {
            ToggleRow(
                title = "偵測通知列並填滿上方空缺",
                description = "自動偵測通知列高度，讓動態島進入狀態列並於展開時填滿螢幕頂部空缺",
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
                    val modelSuffix = p.matchedModelProfile?.let { "（$it）" }.orEmpty()
                    Text(
                        text = "裝置型號：${p.displayName} · ${p.formFactor.label}$modelSuffix",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val sourceLabel = if (p.usedHardwareCutout) {
                        if (p.cutoutWidthDp > 0 && p.cutoutHeightDp > 0) {
                            "硬體挖孔 ${p.cutoutWidthDp}×${p.cutoutHeightDp} dp"
                        } else {
                            "硬體挖孔座標"
                        }
                    } else {
                        "機型資料庫估算"
                    }
                    Text(
                        text = "偵測結果：通知列 ${p.statusBarHeightDp} dp · ${p.cutoutPosition.label}（$sourceLabel）",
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
                    IslandBus.setStatusBarHeightDp(profile.statusBarHeightDp)
                    IslandBus.setCutoutBottomDp(profile.cutoutBottomDp)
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
                Text("自動偵測機型與挖孔並對齊")
            }
            Spacer(Modifier.height(10.dp))
            LabeledSlider("垂直位置（距頂端）", "${settings.topOffsetDp} dp", settings.topOffsetDp.toFloat(), 0f..96f) {
                onUpdateSettings { s -> s.copy(topOffsetDp = it.toInt(), hasManualPosition = true) }
            }
            LabeledSlider("水平微調", "${settings.horizontalOffsetDp} dp", settings.horizontalOffsetDp.toFloat(), -120f..120f) {
                onUpdateSettings { s -> s.copy(horizontalOffsetDp = it.toInt(), hasManualPosition = true) }
            }
            LabeledSlider("膠囊基準高度", "${settings.pillHeightDp} dp", settings.pillHeightDp.toFloat(), 28f..48f) {
                onUpdateSettings { s -> s.copy(pillHeightDp = it.toInt(), hasManualPosition = true) }
            }
            LabeledSlider("整體縮放", "${(settings.scale * 100).toInt()}%", settings.scale, 0.85f..1.25f) {
                onUpdateSettings { s -> s.copy(scale = it) }
            }
            Spacer(Modifier.height(6.dp))
            Text("水平對齊", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "靠左", 1 to "置中", 2 to "靠右").forEach { (value, label) ->
                    FilterChip(
                        selected = settings.alignment == value,
                        onClick = { onUpdateSettings { s -> s.copy(alignment = value, hasManualPosition = true) } },
                        label = { Text(label) },
                    )
                }
            }
        }

        // 視覺特效開關
        GlassCard(title = "視覺特效") {
            ToggleRow("邊緣流光 LED 脈衝", "膠囊外緣隨活動主色柔和流動", settings.edgeGlowEnabled) {
                onUpdateSettings { s -> s.copy(edgeGlowEnabled = it) }
            }
            ToggleRow("彩色 6 柱音樂波形", "依據專輯封面萃取漸層色", settings.multicolorVisualizer) {
                onUpdateSettings { s -> s.copy(multicolorVisualizer = it) }
            }
            ToggleRow("專輯封面旋轉動畫", "播放音樂時封面緩慢旋轉", settings.rotatingArtwork) {
                onUpdateSettings { s -> s.copy(rotatingArtwork = it) }
            }
            ToggleRow("展開音樂模糊氛圍底圖", "使用專輯封面做柔焦玻璃背景", settings.albumArtBlurBg) {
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
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("互動與系統", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        GlassCard(title = "手勢與互動（dynamicSpot Pro）") {
            ToggleRow("點擊通知直接開啟 App", "開啟時輕點通知膠囊立即跳轉來源 App，長按展開預覽", settings.tapNotificationOpensApp) {
                onUpdateSettings { s -> s.copy(tapNotificationOpensApp = it) }
            }
            ToggleRow("點擊展開 / 長按開啟 App", "控制音樂、計時器等其他活動的點擊行為", settings.tapToExpand) {
                onUpdateSettings { s -> s.copy(tapToExpand = it) }
            }
            ToggleRow("雙活動分裂氣泡（Two Popups）", "同時有多個活動時在右側分裂出衛星圓球", settings.twoPopupsEnabled) {
                onUpdateSettings { s -> s.copy(twoPopupsEnabled = it) }
            }
            ToggleRow("左右滑動清除通知", "當僅有一則通知時滑動即可移除", settings.swipeToDismiss) {
                onUpdateSettings { s -> s.copy(swipeToDismiss = it) }
            }
            ToggleRow("同步清除系統通知列", "在動態島滑掉通知時一併從通知列清除", settings.syncClearSystemNotification) {
                onUpdateSettings { s -> s.copy(syncClearSystemNotification = it) }
            }
            ToggleRow("點擊空白處自動收合", "點展開卡片外部自動縮回膠囊", settings.touchOutsideToCollapse) {
                onUpdateSettings { s -> s.copy(touchOutsideToCollapse = it) }
            }
            ToggleRow("觸覺震動回饋", "點擊、長按、滑動與插電時提供細膩震動", settings.hapticFeedback) {
                onUpdateSettings { s -> s.copy(hapticFeedback = it) }
            }
        }

        GlassCard(title = "持久通知與自動展開") {
            ToggleRow("通知常駐保留（直到手動清除）", "類似 Apple 膠囊，不自動消失", settings.keepNotificationsPersistent) {
                onUpdateSettings { s -> s.copy(keepNotificationsPersistent = it) }
            }
            if (!settings.keepNotificationsPersistent) {
                LabeledSlider(
                    "通知停留時間",
                    "${settings.notificationDurationSec} 秒",
                    settings.notificationDurationSec.toFloat(),
                    3f..30f,
                ) { onUpdateSettings { s -> s.copy(notificationDurationSec = it.toInt()) } }
            }
            ToggleRow("新通知自動展開彈出", "收到訊息時自動展開預覽與回覆按鈕", settings.autoExpandNotifications) {
                onUpdateSettings { s -> s.copy(autoExpandNotifications = it) }
            }
            if (settings.autoExpandNotifications) {
                LabeledSlider(
                    "自動展開停留時間",
                    "${settings.autoExpandSeconds} 秒",
                    settings.autoExpandSeconds.toFloat(),
                    2f..12f,
                ) { onUpdateSettings { s -> s.copy(autoExpandSeconds = it.toInt()) } }
            }
            LabeledSlider(
                "手動展開後自動收合",
                if (settings.autoCollapseSeconds == 0) "不自動收合" else "${settings.autoCollapseSeconds} 秒",
                settings.autoCollapseSeconds.toFloat(),
                0f..30f,
            ) { onUpdateSettings { s -> s.copy(autoCollapseSeconds = it.toInt()) } }
        }

        GlassCard(title = "隱私與螢幕模式") {
            ToggleRow("鎖定畫面顯示動態島", "搭配「無障礙覆蓋」可在鎖屏直接顯示", settings.showOnLockscreen) {
                onUpdateSettings { s -> s.copy(showOnLockscreen = it) }
            }
            ToggleRow("鎖定畫面隱藏通知內文", "只顯示 App 名稱，解鎖後顯示完整訊息", settings.redactOnLockscreen) {
                onUpdateSettings { s -> s.copy(redactOnLockscreen = it) }
            }
            ToggleRow("橫向全螢幕自動隱藏", "看影片或玩遊戲時不擋畫面", settings.hideInLandscape) {
                onUpdateSettings { s -> s.copy(hideInLandscape = it) }
            }
        }

        UpdateSection()

        GlassCard(title = "關於") {
            Text(
                "Aether Dynamic v${BuildConfig.VERSION_NAME}\n" +
                    "Kotlin + Jetpack Compose · Apple OLED / Liquid Island\n" +
                    "通知、媒體與即時動態皆只在本機即時渲染，絕不上傳伺服器；" +
                    "網路權限僅用於檢查 GitHub Releases 更新。",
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
            tint = if (granted) AppleGreen else Color.White.copy(alpha = 0.35f),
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
            border = BorderStroke(1.dp, if (granted) AppleGreen.copy(alpha = 0.3f) else OledCardBorder),
        ) {
            Text(if (granted) "已啟用" else "設定", fontSize = 12.sp)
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
                checkedTrackColor = AppleGreen,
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
            Text(valueLabel, color = AppleBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = AppleBlue,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
            ),
        )
    }
}

@Composable
private fun UpdateSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("目前版本 ${BuildConfig.VERSION_NAME}") }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var busy by remember { mutableStateOf(false) }

    GlassCard(title = "應用程式更新") {
        Text(status, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    busy = true
                    status = "檢查更新中…"
                    scope.launch {
                        try {
                            val latest = AppUpdater.checkLatest()
                            release = latest
                            status = when {
                                latest == null -> "查不到 Release 資訊"
                                AppUpdater.isNewer(latest) -> "有新版本 ${latest.tagName} 可更新"
                                else -> "已是最新版本（${latest.tagName}）"
                            }
                        } catch (e: Exception) {
                            status = "檢查失敗：${e.message}"
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy,
            ) { Text("檢查更新") }

            val currentRelease = release
            if (currentRelease != null && AppUpdater.isNewer(currentRelease)) {
                Button(
                    onClick = {
                        busy = true
                        status = "下載並驗證中…"
                        scope.launch {
                            try {
                                val file = AppUpdater.downloadAndVerify(context, currentRelease) { progress ->
                                    status = "下載中 ${(progress * 100).toInt()}%"
                                }
                                status = "驗證通過（SHA-256 + 簽章），開啟系統安裝器"
                                AppUpdater.launchInstaller(context, file)
                            } catch (e: Exception) {
                                status = "更新失敗：${e.message}"
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                ) { Text("下載並安裝") }
            }
        }
        val notes = release?.notes
        if (!notes.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            MarkdownText(markdown = notes)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "更新會驗證 SHA-256、套件名稱、版本與簽章指紋，絕不靜默安裝。",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp,
        )
    }
}
