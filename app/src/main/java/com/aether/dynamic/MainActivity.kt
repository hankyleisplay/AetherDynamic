package com.aether.dynamic

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.aether.dynamic.island.DevicePerformanceProfile
import com.aether.dynamic.island.IdleStyle
import com.aether.dynamic.island.IslandAccessibilityService
import com.aether.dynamic.island.IslandBus
import com.aether.dynamic.island.IslandCapsule
import com.aether.dynamic.island.IslandDisplayState
import com.aether.dynamic.island.IslandItem
import com.aether.dynamic.island.IslandOverlayController
import com.aether.dynamic.island.IslandPhase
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
import com.aether.dynamic.ui.AetherDynamicTheme
import com.aether.dynamic.ui.AppPickerSheet
import com.aether.dynamic.ui.AppStrings
import com.aether.dynamic.ui.AetherOrange
import com.aether.dynamic.ui.MarkdownText
import com.aether.dynamic.ui.Strings
import com.aether.dynamic.update.AppUpdater
import com.aether.dynamic.update.ReleaseInfo
import com.aether.dynamic.util.Format
import androidx.compose.foundation.layout.BoxWithConstraints
import com.aether.dynamic.ui.BackupCard
import com.aether.dynamic.ui.GameModeCard
import com.aether.dynamic.ui.RenderQualityCard
import com.aether.dynamic.ui.ThemeModeCard
import com.aether.dynamic.ui.AetherGlassTheme
import com.aether.dynamic.ui.LiquidGlassCard
import com.aether.dynamic.ui.LiquidGlassToggleRow
import com.aether.dynamic.ui.LiquidGlassSlider
import com.aether.dynamic.ui.LiquidGlassBackdrop
import com.aether.dynamic.ui.LiquidGlassBottomBar
import com.aether.dynamic.ui.LiquidGlassNavigationSidebar
import com.aether.dynamic.ui.LiquidGlassSidebarExpandHandle
import com.aether.dynamic.ui.LiquidGlassStatusPill
import com.aether.dynamic.island.AppThemeMode
import com.aether.dynamic.ui.AdaptiveLayoutSpec
import com.aether.dynamic.ui.AetherSpacing
import com.aether.dynamic.ui.DashboardMasterHeader
import com.aether.dynamic.ui.DashboardPermissionsSummaryCard
import com.aether.dynamic.ui.DashboardQuickActionsCard
import com.aether.dynamic.ui.DashboardStatusSummaryCard
import com.aether.dynamic.ui.LiquidGlassButton
import com.aether.dynamic.ui.LiquidGlassButtonVariant
import com.aether.dynamic.ui.LocalAdaptiveLayout
import com.aether.dynamic.ui.LiquidGlassTier
import com.aether.dynamic.ui.LiquidGlassBackdropSource
import com.aether.dynamic.ui.LocalGlassBackdropState
import com.aether.dynamic.ui.LocalGlassLightShift
import com.aether.dynamic.ui.LocalLiquidGlassTier
import com.aether.dynamic.ui.rememberLiquidGlassBackdropState
import com.aether.dynamic.ui.NavigationChrome
import com.aether.dynamic.ui.NavigationSidebarMode
import com.aether.dynamic.ui.NavigationSidebarPrefs
import com.aether.dynamic.ui.MaterialDebugLabScreen
import com.aether.dynamic.ui.PermissionsScreen
import com.aether.dynamic.ui.LiquidGlassChip
import com.aether.dynamic.ui.LiquidGlassChipRow
import com.aether.dynamic.ui.NavTabSpec
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Aether Dynamic OLED 控制中心。
 * 首次啟動直接顯示「控制台」分頁，「Aether Dynamic」與「啟動動態島」按鈕位於首屏無需捲動。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        IslandBus.updateSettings(Prefs.load(this))
        setContent {
            val themeSettings by IslandBus.settings.collectAsState()
            val hz by IslandBus.displayRefreshRateHz.collectAsState()
            val powerSave by IslandBus.powerSaveActive.collectAsState()
            var reduceMotion by remember { mutableStateOf(DevicePerformanceProfile.readReduceMotion(this@MainActivity)) }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        reduceMotion = DevicePerformanceProfile.readReduceMotion(this@MainActivity)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }
            val isSoftwareRenderer = remember { DevicePerformanceProfile.isSoftwareRendererDevice() }
            val perfProfile = remember(themeSettings.renderQualityMode, hz, powerSave, reduceMotion, isSoftwareRenderer) {
                DevicePerformanceProfile.resolve(
                    mode = themeSettings.renderQualityMode,
                    refreshRateHz = hz,
                    isLowRamDevice = DevicePerformanceProfile.isLowRam(this@MainActivity),
                    isPowerSaveMode = powerSave,
                    sdkInt = Build.VERSION.SDK_INT,
                    isReduceMotion = reduceMotion,
                    isSoftwareRenderer = isSoftwareRenderer,
                )
            }
            AetherDynamicTheme(
                themeMode = themeSettings.appThemeMode,
                performanceProfile = perfProfile,
            ) {
                val dark = AetherGlassTheme.palette.isDark
                val act = this@MainActivity
                DisposableEffect(dark) {
                    act.enableEdgeToEdge(
                        statusBarStyle = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    )
                    onDispose { }
                }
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
    var showPermissionsScreen by remember { mutableStateOf(false) }
    var showMaterialLab by remember { mutableStateOf(false) }
    var resumeTick by remember { mutableIntStateOf(0) }
    BackHandler(enabled = showPermissionsScreen) { showPermissionsScreen = false }
    BackHandler(enabled = showMaterialLab) { showMaterialLab = false }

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
                IslandBus.setDisplayRefreshRateHz(
                    com.aether.dynamic.island.DevicePerformanceProfile.readRefreshRateHz(context)
                )
                IslandBus.setPowerSaveActive(
                    com.aether.dynamic.island.DevicePerformanceProfile.isPowerSave(context)
                )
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

    val tabSpecs = remember(strings) {
        ControlTab.entries.map { NavTabSpec(it, it.icon, it.label(strings)) }
    }
    val hz by IslandBus.displayRefreshRateHz.collectAsState()
    val powerSave by IslandBus.powerSaveActive.collectAsState()
    val reduceMotion = remember(resumeTick) { DevicePerformanceProfile.readReduceMotion(context) }
    val isSoftwareRenderer = remember { DevicePerformanceProfile.isSoftwareRendererDevice() }
    val perfProfile = remember(settings.renderQualityMode, hz, powerSave, reduceMotion, isSoftwareRenderer) {
        DevicePerformanceProfile.resolve(
            mode = settings.renderQualityMode,
            refreshRateHz = hz,
            isLowRamDevice = DevicePerformanceProfile.isLowRam(context),
            isPowerSaveMode = powerSave,
            sdkInt = Build.VERSION.SDK_INT,
            isReduceMotion = reduceMotion,
            isSoftwareRenderer = isSoftwareRenderer,
        )
    }

    val coroutineScope = rememberCoroutineScope()
    val sidebarMode by remember(context) {
        NavigationSidebarPrefs.observeMode(context)
    }.collectAsState(initial = NavigationSidebarMode.COMPACT)
    var lastOpenSidebarMode by remember { mutableStateOf(NavigationSidebarMode.EXPANDED) }
    LaunchedEffect(sidebarMode) {
        if (sidebarMode != NavigationSidebarMode.COLLAPSED) {
            lastOpenSidebarMode = sidebarMode
        }
    }
    val onSidebarModeChange: (NavigationSidebarMode) -> Unit = { nextMode ->
        if (nextMode != NavigationSidebarMode.COLLAPSED) {
            lastOpenSidebarMode = nextMode
        }
        coroutineScope.launch {
            NavigationSidebarPrefs.saveMode(context, nextMode)
        }
    }

    val tabContent: @Composable () -> Unit = {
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
                perfProfile = perfProfile,
                onUpdateSettings = ::updateSettings,
                onOpenPermissions = { showPermissionsScreen = true },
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
                perfProfile = perfProfile,
                onUpdateSettings = ::updateSettings,
                onOpenMaterialLab = { showMaterialLab = true },
            )

            ControlTab.BEHAVIOR -> BehaviorTab(
                settings = settings,
                strings = strings,
                sidebarMode = sidebarMode,
                onUpdateSettings = ::updateSettings,
                onApplyImported = { imported -> updateSettings { imported.copy(enabled = it.enabled) } },
                onApplySidebarMode = onSidebarModeChange,
            )
        }
    }

    val fontScale = LocalDensity.current.fontScale
    LiquidGlassBackdrop {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val layoutSpec = remember(maxWidth, maxHeight, fontScale, sidebarMode) {
                AdaptiveLayoutSpec.resolve(maxWidth.value, maxHeight.value, fontScale, sidebarMode)
            }
            CompositionLocalProvider(LocalAdaptiveLayout provides layoutSpec) {
                if (showMaterialLab) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        MaterialDebugLabScreen(
                            settings = settings,
                            strings = strings,
                            batteryPercent = if (battery >= 0) battery else 84,
                            isCharging = isCharging,
                            refreshRateHz = hz,
                            isPowerSaveMode = powerSave,
                            isReduceMotion = reduceMotion,
                            isSoftwareRenderer = isSoftwareRenderer,
                            onUpdateSettings = ::updateSettings,
                            onBack = { showMaterialLab = false },
                        )
                    }
                } else if (showPermissionsScreen) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        PermissionsScreen(
                            strings = strings,
                            overlayGranted = overlayGranted,
                            notificationGranted = notificationGranted,
                            accessibilityGranted = accessibilityGranted,
                            batteryIgnored = batteryIgnored,
                            postNotifGranted = postNotifGranted,
                            btGranted = btGranted,
                            onOpenNotificationsSettings = {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            },
                            onOpenAccessibilitySettings = {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            },
                            onBack = { showPermissionsScreen = false },
                        )
                    }
                } else if (layoutSpec.navigationChrome == NavigationChrome.NAV_RAIL) {
                    Row(
                        Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        LiquidGlassNavigationSidebar(
                            items = tabSpecs,
                            selected = currentTab,
                            mode = sidebarMode,
                            strings = strings,
                            onSelect = { currentTab = it },
                            onModeChange = onSidebarModeChange,
                        )
                        Column(Modifier.weight(1f).fillMaxSize()) {
                            AnimatedVisibility(
                                visible = sidebarMode == NavigationSidebarMode.COLLAPSED,
                                enter = fadeIn(animationSpec = AetherGlassTheme.motion.fadeSpec()) +
                                    expandVertically(animationSpec = AetherGlassTheme.motion.layoutSpring()),
                                exit = fadeOut(animationSpec = AetherGlassTheme.motion.fadeSpec()) +
                                    shrinkVertically(animationSpec = AetherGlassTheme.motion.layoutSpring()),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = layoutSpec.horizontalPaddingDp.dp,
                                            top = 8.dp,
                                            bottom = 2.dp,
                                        ),
                                ) {
                                    LiquidGlassSidebarExpandHandle(
                                        strings = strings,
                                        onExpand = { onSidebarModeChange(lastOpenSidebarMode) },
                                    )
                                }
                            }
                            Box(Modifier.weight(1f).fillMaxSize()) { tabContent() }
                        }
                    }
                } else {
                    val glassTier = LocalLiquidGlassTier.current
                    val contentBackdrop = rememberLiquidGlassBackdropState()
                    var backdropScrollSignal by remember { mutableFloatStateOf(0f) }
                    val scrollConnection = remember {
                        object : NestedScrollConnection {
                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource,
                            ): Offset {
                                if (consumed.y != 0f) {
                                    backdropScrollSignal = (backdropScrollSignal + consumed.y * 0.002f) % 100f
                                }
                                return Offset.Zero
                            }
                        }
                    }
                    Box(Modifier.fillMaxSize()) {
                        LiquidGlassBackdropSource(
                            state = contentBackdrop,
                            enabled = glassTier != LiquidGlassTier.FROSTED_STATIC,
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(scrollConnection),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding(),
                            ) { tabContent() }
                        }
                        CompositionLocalProvider(
                            LocalGlassBackdropState provides contentBackdrop,
                            LocalGlassLightShift provides backdropScrollSignal,
                        ) {
                            LiquidGlassBottomBar(
                                items = tabSpecs,
                                selected = currentTab,
                                onSelect = { currentTab = it },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding(),
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 分頁 1：控制台（Dashboard Master Header + 互動預覽 + 快捷 + 摘要 + 權限入口）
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
    perfProfile: DevicePerformanceProfile,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onOpenPermissions: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val layout = AetherGlassTheme.layout
    val timer by IslandBus.timer.collectAsState()
    val media by IslandBus.media.collectAsState()
    val notifications by IslandBus.notifications.collectAsState()
    val manualGameActive by IslandBus.manualGameModeActive.collectAsState()
    val running = settings.enabled && (serviceRunning || accessibilityActive)
    val stopEnabled = running || serviceRunning || accessibilityActive || settings.enabled
    val canStart = overlayGranted || accessibilityGranted

    var timerRemainingMs by remember { mutableLongStateOf(0L) }
    var alignedFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(timer.endAtMillis, timer.isPaused, timer.pausedRemainingMs) {
        while (true) {
            val rem = timer.remainingAt(System.currentTimeMillis())
            timerRemainingMs = rem
            if (rem <= 0L || timer.isPaused) break
            delay(400)
        }
    }

    val permChecks = buildList {
        add(overlayGranted)
        add(notificationGranted)
        add(accessibilityGranted)
        add(batteryIgnored)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(postNotifGranted)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(btGranted)
    }
    val grantedTotal = permChecks.count { it }
    val allTotal = permChecks.size

    val scrollState = rememberScrollState()
    val lightShift by remember(scrollState) { derivedStateOf { (scrollState.value / 420f).coerceIn(0f, 3f) } }

    val quickTimerCard: @Composable () -> Unit = {
        GlassCard(title = strings.quickTimerTitle) {
            if (timerRemainingMs > 0L) {
                Text(
                    text = strings.timerRemainingText(Format.durationWithHours(timerRemainingMs), timer.isPaused),
                    color = AetherOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                listOf(1, 5, 10, 15, 30).forEach { mins ->
                    LiquidGlassChip(
                        label = strings.quickTimerChip(mins),
                        selected = false,
                        onClick = {
                            val total = mins * 60_000L
                            IslandBus.setTimer(
                                TimerState(
                                    endAtMillis = System.currentTimeMillis() + total,
                                    totalMs = total,
                                    label = strings.quickTimerLabel(mins),
                                    endAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime() + total,
                                )
                            )
                            if (!settings.enabled) onUpdateSettings { it.copy(enabled = true) }
                            IslandService.startIfEnabled(context)
                        },
                    )
                }
            }
            if (timer.running) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassButton(
                        text = if (timer.isPaused) strings.resumeLabel else strings.pauseLabel,
                        compact = true,
                        onClick = { IslandBus.pauseOrResumeTimer() },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassButton(
                        text = strings.addMinuteLong,
                        compact = true,
                        onClick = { IslandBus.addOneMinuteToTimer() },
                        modifier = Modifier.weight(1f),
                    )
                    LiquidGlassButton(
                        text = strings.cancelLabel,
                        variant = LiquidGlassButtonVariant.DESTRUCTIVE,
                        compact = true,
                        onClick = { IslandBus.setTimer(TimerState()) },
                        modifier = Modifier.weight(0.9f),
                    )
                }
            }
        }
    }

    val summaryCard: @Composable () -> Unit = {
        DashboardStatusSummaryCard(
            strings = strings,
            accessibilityActive = accessibilityActive,
            performanceProfile = perfProfile,
            mediaPlaying = media?.isPlaying == true,
            activeCount = notifications.size + (if (timer.running) 1 else 0),
        )
    }

    val quickActionsCard: @Composable () -> Unit = {
        DashboardQuickActionsCard(
            strings = strings,
            manualGameActive = manualGameActive,
            timerRemainingMs = timerRemainingMs,
            currentThemeMode = settings.appThemeMode,
            alignedFeedback = alignedFeedback,
            onToggleGameMode = { IslandBus.setManualGameModeActive(!manualGameActive) },
            onToggleQuickTimer = {
                if (timer.running) {
                    IslandBus.setTimer(TimerState())
                } else {
                    val total = 5 * 60_000L
                    IslandBus.setTimer(
                        TimerState(
                            endAtMillis = System.currentTimeMillis() + total,
                            totalMs = total,
                            label = strings.quickTimerLabel(5),
                            endAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime() + total,
                        )
                    )
                    if (!settings.enabled) onUpdateSettings { it.copy(enabled = true) }
                    IslandService.startIfEnabled(context)
                }
            },
            onCycleTheme = {
                val nextMode = when (settings.appThemeMode) {
                    AppThemeMode.SYSTEM -> AppThemeMode.DARK
                    AppThemeMode.DARK -> AppThemeMode.LIGHT
                    AppThemeMode.LIGHT -> AppThemeMode.SYSTEM
                }
                onUpdateSettings { it.copy(appThemeMode = nextMode) }
            },
            onAutoAlign = {
                val profile = DeviceCutoutDetector.detect(context, hostView)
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
                alignedFeedback = strings.alignedToastMsg(profile.recommendedTopOffsetDp)
            },
        )
    }

    val permSummaryCard: @Composable () -> Unit = {
        DashboardPermissionsSummaryCard(
            strings = strings,
            overlayGranted = overlayGranted,
            notificationGranted = notificationGranted,
            accessibilityGranted = accessibilityGranted,
            batteryIgnored = batteryIgnored,
            grantedTotal = grantedTotal,
            allTotal = allTotal,
            onOpenPermissions = onOpenPermissions,
        )
    }

    CompositionLocalProvider(LocalGlassLightShift provides lightShift) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (layout.useTwoColumns) layout.maxTwoColumnWidthDp.dp else layout.maxSingleColumnWidthDp.dp)
                    .verticalScroll(scrollState)
                    .padding(
                        start = layout.horizontalPaddingDp.dp,
                        end = layout.horizontalPaddingDp.dp,
                        top = 14.dp,
                        bottom = if (layout.navigationChrome == NavigationChrome.BOTTOM_BAR) 96.dp else 20.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(AetherSpacing.cardGap),
            ) {
                DashboardMasterHeader(
                    strings = strings,
                    running = running,
                    accessibilityActive = accessibilityActive,
                    canStart = canStart,
                    stopEnabled = stopEnabled,
                    onStart = onStart,
                    onStop = onStop,
                    showBrandIcon = layout.navigationChrome == NavigationChrome.BOTTOM_BAR ||
                        layout.sidebarMode == NavigationSidebarMode.COLLAPSED,
                )

                if (layout.useTwoColumns) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(AetherSpacing.cardGap),
                            modifier = Modifier.weight(1.08f),
                        ) {
                            InteractiveSandboxCard(
                                settings = settings,
                                strings = strings,
                                batteryPercent = batteryPercent,
                                isCharging = isCharging,
                                perfProfile = perfProfile,
                            )
                            quickTimerCard()
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(AetherSpacing.cardGap),
                            modifier = Modifier.weight(0.92f),
                        ) {
                            summaryCard()
                            quickActionsCard()
                            permSummaryCard()
                        }
                    }
                } else {
                    InteractiveSandboxCard(
                        settings = settings,
                        strings = strings,
                        batteryPercent = batteryPercent,
                        isCharging = isCharging,
                        perfProfile = perfProfile,
                    )
                    summaryCard()
                    quickActionsCard()
                    permSummaryCard()
                    quickTimerCard()
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveSandboxCard(
    settings: IslandSettings,
    strings: AppStrings,
    batteryPercent: Int,
    isCharging: Boolean,
    perfProfile: DevicePerformanceProfile,
) {
    var scene by remember { mutableStateOf(DemoScene.SPLIT) }
    var demoExpanded by remember { mutableStateOf(false) }
    var demoSelectedId by remember { mutableStateOf<String?>(null) }
    var demoReplyKey by remember { mutableStateOf<String?>(null) }
    val palette = AetherGlassTheme.palette

    val previewPhase = when {
        demoExpanded -> IslandPhase.EXPANDED
        scene == DemoScene.IDLE -> IslandPhase.IDLE
        scene == DemoScene.SPLIT && settings.twoPopupsEnabled -> IslandPhase.DUAL_ACTIVITY
        else -> IslandPhase.COMPACT
    }

    LiquidGlassCard(
        title = strings.dashboardPreviewTitle,
        trailingBadge = {
            LiquidGlassStatusPill(
                text = strings.phaseLabel(previewPhase),
                active = demoExpanded || previewPhase != IslandPhase.IDLE,
            )
        },
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 148.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(palette.previewStageTop, palette.previewStageBottom)
                    )
                )
                .border(0.9.dp, palette.previewStageBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 10.dp, vertical = 20.dp),
        ) {
            val stageWidthDp = maxWidth.value.toInt().coerceAtLeast(320)
            InteractiveSandboxStage(
                scene = scene,
                demoExpanded = demoExpanded,
                demoSelectedId = demoSelectedId,
                demoReplyKey = demoReplyKey,
                stageWidthDp = stageWidthDp,
                settings = settings,
                strings = strings,
                batteryPercent = batteryPercent,
                isCharging = isCharging,
                perfProfile = perfProfile,
                onSceneChange = { scene = it },
                onExpandedChange = { demoExpanded = it },
                onSelectedIdChange = { demoSelectedId = it },
                onReplyKeyChange = { demoReplyKey = it },
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings.sandboxTapHint,
            color = palette.textTertiary,
            fontSize = 11.5.sp,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            DemoScene.entries.forEach { entry ->
                LiquidGlassChip(
                    label = entry.label(strings),
                    selected = scene == entry,
                    onClick = {
                        scene = entry
                        demoExpanded = false
                        demoSelectedId = null
                        demoReplyKey = null
                    },
                )
            }
        }
    }
}

@Composable
private fun InteractiveSandboxStage(
    scene: DemoScene,
    demoExpanded: Boolean,
    demoSelectedId: String?,
    demoReplyKey: String?,
    stageWidthDp: Int,
    settings: IslandSettings,
    strings: AppStrings,
    batteryPercent: Int,
    isCharging: Boolean,
    perfProfile: DevicePerformanceProfile,
    onSceneChange: (DemoScene) -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onSelectedIdChange: (String?) -> Unit,
    onReplyKeyChange: (String?) -> Unit,
) {
    var demoPlaying by remember { mutableStateOf(true) }
    var demoShuffleOn by remember { mutableStateOf(true) }
    var demoLiked by remember { mutableStateOf(true) }
    var demoRepeatOn by remember { mutableStateOf(false) }
    var demoPosMs by remember { mutableLongStateOf(82_000L) }
    var demoFlash by remember { mutableStateOf(false) }
    var demoNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var demoStopwatchBase by remember { mutableLongStateOf(System.currentTimeMillis() - 18_420L) }
    var demoTimerEnd by remember { mutableLongStateOf(System.currentTimeMillis() + 158_000L) }

    LaunchedEffect(scene, demoPlaying, demoExpanded) {
        if (scene == DemoScene.STOPWATCH) {
            demoStopwatchBase = System.currentTimeMillis() - 18_420L
        } else if (scene == DemoScene.TIMER || scene == DemoScene.SPLIT) {
            demoTimerEnd = System.currentTimeMillis() + 158_000L
        }
        val isTimeVarying = scene == DemoScene.MUSIC ||
            scene == DemoScene.SPLIT ||
            scene == DemoScene.TIMER ||
            scene == DemoScene.STOPWATCH
        if (!isTimeVarying) {
            demoNow = System.currentTimeMillis()
            return@LaunchedEffect
        }
        val intervalMs = if (demoExpanded || scene == DemoScene.STOPWATCH) 500L else 1000L
        while (true) {
            demoNow = System.currentTimeMillis()
            if (demoPlaying && (scene == DemoScene.MUSIC || scene == DemoScene.SPLIT)) {
                demoPosMs = (demoPosMs + intervalMs).coerceAtMost(234_000L)
            }
            delay(intervalMs)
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

    val previewSettings = remember(settings, demoExpanded) {
        if (demoExpanded) settings else settings.copy(scale = maxOf(settings.scale, 1.15f))
    }

    IslandCapsule(
        displayState = demoState,
        settings = previewSettings,
        expanded = demoExpanded,
        batteryPercent = batteryPercent,
        isCharging = isCharging || scene == DemoScene.CHARGING,
        isLocked = false,
        nowMillis = demoNow,
        quickReplyKey = demoReplyKey,
        flashlightOn = demoFlash,
        windowWidthDp = stageWidthDp,
        windowHeightDp = 420,
        isLandscape = false,
        performanceProfile = perfProfile,
        onTapPrimary = {
            val next = !demoExpanded
            onExpandedChange(next)
            if (!next) onReplyKeyChange(null)
        },
        onLongPressPrimary = { onExpandedChange(!demoExpanded) },
        onTapSecondary = {
            demoState.secondary?.let {
                onSelectedIdChange(it.id)
                onExpandedChange(true)
            }
        },
        onSwipeCycle = { delta ->
            val items = demoState.allItems
            if (items.size > 1) {
                val nextIdx = (demoState.selectedIndex + delta).mod(items.size)
                onSelectedIdChange(items[nextIdx].id)
            }
        },
        onSwipeDismiss = {
            onSceneChange(DemoScene.IDLE)
            onExpandedChange(false)
        },
        onCollapse = {
            onExpandedChange(false)
            onReplyKeyChange(null)
        },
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
        onOpenAudioOutput = {
            onSceneChange(DemoScene.BLUETOOTH)
            onExpandedChange(true)
        },
        onPauseResumeTimer = {},
        onAddMinuteTimer = { demoTimerEnd += 60_000L },
        onCancelTimer = {
            onSceneChange(DemoScene.IDLE)
            onExpandedChange(false)
        },
        onTriggerAction = { _, _ -> onExpandedChange(false) },
        onSendQuickReply = { _, _, _ ->
            onReplyKeyChange(null)
            onExpandedChange(false)
        },
        onOpenQuickReply = { key ->
            onReplyKeyChange(key)
            onExpandedChange(true)
        },
        onCloseQuickReply = { onReplyKeyChange(null) },
        onLaunchPackage = {},
        onToggleFlashlight = { demoFlash = !demoFlash },
        onQuickStartTimer = {
            onSceneChange(DemoScene.TIMER)
            onExpandedChange(false)
        },
        onOpenSettings = {},
    )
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
            title = "AetherDynamic-v0.2.9.apk",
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

    val layout = AetherGlassTheme.layout
    val scrollState = rememberScrollState()
    val lightShift by remember(scrollState) { derivedStateOf { (scrollState.value / 420f).coerceIn(0f, 3f) } }
    CompositionLocalProvider(LocalGlassLightShift provides lightShift) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = if (layout.useTwoColumns) layout.maxTwoColumnWidthDp.dp else layout.maxSingleColumnWidthDp.dp)
            .verticalScroll(scrollState)
            .padding(
                start = layout.horizontalPaddingDp.dp,
                end = layout.horizontalPaddingDp.dp,
                top = 14.dp,
                bottom = if (layout.navigationChrome == NavigationChrome.BOTTOM_BAR) 96.dp else 20.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(AetherSpacing.cardGap),
    ) {
        Text(strings.appsTitle, color = AetherGlassTheme.palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(strings.appsSubtitle, color = AetherGlassTheme.palette.textSecondary, fontSize = 12.5.sp)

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
            LiquidGlassButton(
                text = if (settings.allAppsEnabled) strings.manageBlocklistButton else strings.manageAllowlistButton,
                onClick = { showAppPicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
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
                color = AetherGlassTheme.palette.textSecondary,
                fontSize = 12.5.sp,
            )
            Spacer(Modifier.height(8.dp))
            LiquidGlassButton(
                text = strings.favoritesButton,
                onClick = { showFavoritesPicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        GameModeCard(settings = settings, strings = strings, onUpdateSettings = onUpdateSettings)

        Spacer(Modifier.height(12.dp))
    }
    }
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
    perfProfile: DevicePerformanceProfile,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onOpenMaterialLab: () -> Unit = {},
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val palette = AetherGlassTheme.palette
    val layout = AetherGlassTheme.layout
    val scrollState = rememberScrollState()
    val lightShift by remember(scrollState) { derivedStateOf { (scrollState.value / 420f).coerceIn(0f, 3f) } }
    var detectedProfile by remember { mutableStateOf<DeviceCutoutProfile?>(null) }
    LaunchedEffect(Unit) {
        hostView.post {
            runCatching {
                detectedProfile = DeviceCutoutDetector.detect(context, hostView)
            }
        }
    }

    CompositionLocalProvider(LocalGlassLightShift provides lightShift) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = if (layout.useTwoColumns) layout.maxTwoColumnWidthDp.dp else layout.maxSingleColumnWidthDp.dp)
            .verticalScroll(scrollState)
            .padding(
                start = layout.horizontalPaddingDp.dp,
                end = layout.horizontalPaddingDp.dp,
                top = 14.dp,
                bottom = if (layout.navigationChrome == NavigationChrome.BOTTOM_BAR) 96.dp else 20.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(AetherSpacing.cardGap),
    ) {
        Text(strings.appearanceTitle, color = AetherGlassTheme.palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        ThemeModeCard(settings = settings, strings = strings, onUpdateSettings = onUpdateSettings)
        RenderQualityCard(settings = settings, strings = strings, onUpdateSettings = onUpdateSettings)

        LiquidGlassCard(title = strings.materialLabEntryTitle, subtitle = strings.materialLabEntryDesc) {
            LiquidGlassButton(
                text = strings.materialLabOpenButton,
                onClick = onOpenMaterialLab,
                variant = LiquidGlassButtonVariant.PRIMARY,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // 主題風格
        GlassCard(title = strings.themeCardTitle) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IslandThemeStyle.entries.forEach { style ->
                    LiquidGlassChip(
                        label = strings.themeLabel(style),
                        subtitle = strings.themeDesc(style),
                        selected = settings.themeStyle == style,
                        fullWidth = true,
                        onClick = { onUpdateSettings { s -> s.copy(themeStyle = style) } },
                    )
                }
            }
        }

        // 動畫曲線
        GlassCard(title = strings.animationCardTitle) {
            LiquidGlassChipRow(
                items = AnimationStyle.entries,
                selected = settings.animationStyle,
                labelOf = strings::animationLabel,
                onSelect = { style -> onUpdateSettings { s -> s.copy(animationStyle = style) } },
            )
        }

        // 持久顯示模式
        GlassCard(title = strings.persistenceCardTitle) {
            LiquidGlassChipRow(
                items = PersistenceMode.entries,
                selected = settings.persistenceMode,
                labelOf = strings::persistenceLabel,
                onSelect = { pm -> onUpdateSettings { s -> s.copy(persistenceMode = pm) } },
            )
            if (settings.persistenceMode == PersistenceMode.ALWAYS_SHOW_PILL) {
                Spacer(Modifier.height(10.dp))
                Text(strings.idleContentLabel, color = palette.textSecondary, fontSize = 12.5.sp)
                Spacer(Modifier.height(6.dp))
                LiquidGlassChipRow(
                    items = IdleStyle.entries,
                    selected = settings.idleStyle,
                    labelOf = strings::idleStyleLabel,
                    onSelect = { style -> onUpdateSettings { s -> s.copy(idleStyle = style) } },
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.previewStageTop, palette.previewStageBottom)
                        )
                    )
                    .border(1.dp, palette.previewStageBorder, RoundedCornerShape(16.dp))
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
                    performanceProfile = perfProfile,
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
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.idlePreviewHint,
                color = palette.textTertiary,
                fontSize = 11.5.sp,
            )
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
                        .background(palette.glassSubtleFill)
                        .border(1.dp, palette.divider, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = strings.deviceModelLine(p.displayName, p.formFactor, p.matchedModelProfile),
                        color = AetherGlassTheme.palette.textPrimary,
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
                        color = AetherGlassTheme.palette.textSecondary,
                        fontSize = 11.5.sp,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            LiquidGlassButton(
                text = strings.detectAlignButton,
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
                modifier = Modifier.fillMaxWidth(),
            )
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
            Text(strings.alignmentLabel, color = AetherGlassTheme.palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Spacer(Modifier.height(6.dp))
            val alignOptions = listOf(0 to strings.alignLeft, 1 to strings.alignCenter, 2 to strings.alignRight)
            LiquidGlassChipRow(
                items = alignOptions.map { it.first },
                selected = settings.alignment,
                labelOf = { value -> alignOptions.first { it.first == value }.second },
                onSelect = { value -> onUpdateSettings { s -> s.copy(alignment = value, hasManualPosition = true) } },
            )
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
    }
}

// =========================================================================
// 分頁 4：互動行為與系統更新
// =========================================================================

@Composable
private fun BehaviorTab(
    settings: IslandSettings,
    strings: AppStrings,
    sidebarMode: NavigationSidebarMode,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onApplyImported: (IslandSettings) -> Unit,
    onApplySidebarMode: (NavigationSidebarMode) -> Unit,
) {
    val layout = AetherGlassTheme.layout
    val scrollState = rememberScrollState()
    val lightShift by remember(scrollState) { derivedStateOf { (scrollState.value / 420f).coerceIn(0f, 3f) } }
    CompositionLocalProvider(LocalGlassLightShift provides lightShift) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = if (layout.useTwoColumns) layout.maxTwoColumnWidthDp.dp else layout.maxSingleColumnWidthDp.dp)
            .verticalScroll(scrollState)
            .padding(
                start = layout.horizontalPaddingDp.dp,
                end = layout.horizontalPaddingDp.dp,
                top = 14.dp,
                bottom = if (layout.navigationChrome == NavigationChrome.BOTTOM_BAR) 96.dp else 20.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(AetherSpacing.cardGap),
    ) {
        Text(strings.behaviorTitle, color = AetherGlassTheme.palette.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        // 語言切換（跟隨系統 / 繁體中文 / English）
        GlassCard(title = strings.languageCardTitle) {
            LiquidGlassChipRow(
                items = AppLanguage.entries,
                selected = settings.language,
                labelOf = strings::languageOptionLabel,
                onSelect = { lang -> onUpdateSettings { s -> s.copy(language = lang) } },
            )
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

        BackupCard(
            strings = strings,
            sidebarMode = sidebarMode,
            onApplyImported = onApplyImported,
            onApplySidebarMode = onApplySidebarMode,
        )

        UpdateSection(strings = strings)

        GlassCard(title = strings.aboutCardTitle) {
            Text(
                "Aether Dynamic v${BuildConfig.VERSION_NAME}\n${strings.aboutBody}",
                color = AetherGlassTheme.palette.textSecondary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            )
        }

        Spacer(Modifier.height(12.dp))
    }
    }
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
    LiquidGlassCard(title = title) { content() }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    LiquidGlassToggleRow(title, description, checked, onCheckedChange = onCheckedChange)
}

@Composable
private fun LabeledSlider(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    LiquidGlassSlider(title, valueLabel, value, range, onValueChange)
}

@Composable
private fun UpdateSection(strings: AppStrings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember(strings.isEnglish) { mutableStateOf(strings.currentVersionText(BuildConfig.VERSION_NAME)) }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var busy by remember { mutableStateOf(false) }

    GlassCard(title = strings.updateCardTitle) {
        Text(status, color = AetherGlassTheme.palette.textSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiquidGlassButton(
                text = strings.checkUpdateButton,
                variant = LiquidGlassButtonVariant.PRIMARY,
                enabled = !busy,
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
            )

            val currentRelease = release
            if (currentRelease != null && AppUpdater.isNewer(currentRelease)) {
                LiquidGlassButton(
                    text = strings.downloadInstallButton,
                    variant = LiquidGlassButtonVariant.SECONDARY,
                    enabled = !busy,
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
                )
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
            color = AetherGlassTheme.palette.textSecondary,
            fontSize = 11.sp,
        )
    }
}
