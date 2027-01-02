package com.aether.dynamic.ui

import com.aether.dynamic.island.AnimationStyle
import com.aether.dynamic.island.AppLanguage
import com.aether.dynamic.island.AppThemeMode
import com.aether.dynamic.island.CutoutPosition
import com.aether.dynamic.island.DeviceFormFactor
import com.aether.dynamic.island.GameModeAction
import com.aether.dynamic.island.IdleStyle
import com.aether.dynamic.island.IslandPhase
import com.aether.dynamic.island.IslandThemeStyle
import com.aether.dynamic.island.PersistenceMode
import com.aether.dynamic.island.RenderQualityMode
import com.aether.dynamic.island.RenderTier
import java.util.Locale

/** Returns true when English UI should be active for the given preference and locale. */
fun isEnglishActive(language: AppLanguage, locale: Locale = Locale.getDefault()): Boolean = when (language) {
    AppLanguage.EN -> true
    AppLanguage.ZH_TW -> false
    AppLanguage.SYSTEM -> !locale.language.equals("zh", ignoreCase = true)
}

/**
 * Centralized bilingual strings (Traditional Chinese & English) for UI,
 * Dynamic Island capsule, foreground service notification, and system events.
 */
data class AppStrings(
    val isEnglish: Boolean,

    // Navigation tabs
    val tabHome: String,
    val tabApps: String,
    val tabAppearance: String,
    val tabBehavior: String,

    // Header & main control
    val headerSubtitle: String,
    val statusRunning: String,
    val statusStandby: String,
    val controlRunningEnhanced: String,
    val controlRunning: String,
    val controlNeedPermission: String,
    val controlReady: String,
    val startButton: String,
    val stopButton: String,

    // Sandbox / Demo scenes
    val sandboxTitle: String,
    val sceneIdle: String,
    val sceneMusic: String,
    val sceneSplit: String,
    val sceneNotification: String,
    val sceneCall: String,
    val sceneCharging: String,
    val sceneBluetooth: String,
    val sceneTimer: String,
    val sceneStopwatch: String,
    val sceneNav: String,
    val sceneDownload: String,
    val demoTimerLabel: String,
    val demoStopwatchLabel: String,
    val demoMsgTitle: String,
    val demoMsgBody: String,
    val demoReplyAction: String,
    val demoReplyHint: String,
    val demoMarkReadAction: String,
    val demoCallApp: String,
    val demoCallTitle: String,
    val demoCallText: String,
    val demoDecline: String,
    val demoAnswer: String,
    val demoNavApp: String,
    val demoNavTitle: String,
    val demoNavText: String,
    val demoDlText: String,
    val demoChargingLabel: String,

    // Permissions
    val permissionsTitle: String,
    val permEnabled: String,
    val permSetup: String,
    val permOverlayTitle: String,
    val permOverlayDesc: String,
    val permNotifAccessTitle: String,
    val permNotifAccessDesc: String,
    val permAccessibilityTitle: String,
    val permAccessibilityDesc: String,
    val permBatteryTitle: String,
    val permBatteryDesc: String,
    val permPostNotifTitle: String,
    val permPostNotifDesc: String,
    val permBtTitle: String,
    val permBtDesc: String,

    // Quick countdown timer card
    val quickTimerTitle: String,
    val timerPausedSuffix: String,
    val resumeLabel: String,
    val pauseLabel: String,
    val addMinuteLong: String,
    val addMinuteShort: String,
    val cancelLabel: String,

    // Apps tab
    val appsTitle: String,
    val appsSubtitle: String,
    val allAppsCardTitle: String,
    val allAppsToggleTitle: String,
    val manageBlocklistButton: String,
    val manageAllowlistButton: String,
    val liveActivitiesTitle: String,
    val liveMusicTitle: String,
    val liveMusicDesc: String,
    val liveNotifTitle: String,
    val liveNotifDesc: String,
    val liveOngoingTitle: String,
    val liveOngoingDesc: String,
    val liveCallTitle: String,
    val liveCallDesc: String,
    val liveTimerTitle: String,
    val liveTimerDesc: String,
    val liveNavTitle: String,
    val liveNavDesc: String,
    val liveDownloadTitle: String,
    val liveDownloadDesc: String,
    val systemEventsTitle: String,
    val sysChargingTitle: String,
    val sysChargingDesc: String,
    val sysBluetoothTitle: String,
    val sysBluetoothDesc: String,
    val sysRingerTitle: String,
    val sysRingerDesc: String,
    val favoritesCardTitle: String,
    val favoritesEmptyDesc: String,
    val favoritesButton: String,
    val pickerBlocklistTitle: String,
    val pickerBlocklistSubtitle: String,
    val pickerAllowlistTitle: String,
    val pickerAllowlistSubtitle: String,
    val pickerFavoritesTitle: String,
    val pickerFavoritesSubtitle: String,

    // AppPickerSheet
    val pickerCloseDesc: String,
    val pickerSearchHint: String,
    val pickerShowSystem: String,
    val pickerSelectAll: String,
    val pickerClear: String,

    // Appearance tab
    val appearanceTitle: String,
    val themeCardTitle: String,
    val animationCardTitle: String,
    val persistenceCardTitle: String,
    val idleContentLabel: String,
    val positionCardTitle: String,
    val fillStatusBarTitle: String,
    val fillStatusBarDesc: String,
    val sourceHwCutoutCoords: String,
    val sourceModelEstimate: String,
    val detectAlignButton: String,
    val sliderTopOffset: String,
    val sliderHorizOffset: String,
    val sliderPillHeight: String,
    val sliderScale: String,
    val alignmentLabel: String,
    val alignLeft: String,
    val alignCenter: String,
    val alignRight: String,
    val visualEffectsTitle: String,
    val fxEdgeGlowTitle: String,
    val fxEdgeGlowDesc: String,
    val fxMulticolorTitle: String,
    val fxMulticolorDesc: String,
    val fxRotatingTitle: String,
    val fxRotatingDesc: String,
    val fxAlbumBlurTitle: String,
    val fxAlbumBlurDesc: String,

    // Behavior & System tab
    val behaviorTitle: String,
    val languageCardTitle: String,
    val langFollowSystem: String,
    val langZhTw: String,
    val langEn: String,
    val gesturesCardTitle: String,
    val tapNotifOpenTitle: String,
    val tapNotifOpenDesc: String,
    val tapToExpandTitle: String,
    val tapToExpandDesc: String,
    val twoPopupsTitle: String,
    val twoPopupsDesc: String,
    val swipeDismissTitle: String,
    val swipeDismissDesc: String,
    val syncClearTitle: String,
    val syncClearDesc: String,
    val touchOutsideTitle: String,
    val touchOutsideDesc: String,
    val hapticTitle: String,
    val hapticDesc: String,
    val persistenceNotifCardTitle: String,
    val keepPersistentTitle: String,
    val keepPersistentDesc: String,
    val notifDurationLabel: String,
    val autoExpandTitle: String,
    val autoExpandDesc: String,
    val autoExpandDurationLabel: String,
    val autoCollapseLabel: String,
    val neverAutoCollapse: String,
    val privacyCardTitle: String,
    val showOnLockTitle: String,
    val showOnLockDesc: String,
    val redactLockTitle: String,
    val redactLockDesc: String,
    val hideLandscapeTitle: String,
    val hideLandscapeDesc: String,

    // Update & About
    val updateCardTitle: String,
    val checkUpdateButton: String,
    val checkingUpdate: String,
    val noReleaseFound: String,
    val downloadInstallButton: String,
    val downloadingAndVerifying: String,
    val verifiedLaunchingInstaller: String,
    val updateSecurityNote: String,
    val aboutCardTitle: String,
    val aboutBody: String,

    // Island capsule content
    val cdCall: String,
    val cdNavigation: String,
    val cdBluetoothAudio: String,
    val cdTimerDone: String,
    val cdPrevious: String,
    val cdPause: String,
    val cdPlay: String,
    val cdNext: String,
    val cdClear: String,
    val cdNotifImage: String,
    val cdSendReply: String,
    val cdOpenCall: String,
    val cdRecording: String,
    val cdArtwork: String,
    val cdMusic: String,
    val unknownTrack: String,
    val redactedText: String,
    val tapToOpenApp: String,
    val replyPlaceholder: String,
    val ongoingCallDefault: String,
    val timerDefault: String,
    val stopwatchDefault: String,
    val timerStatusPaused: String,
    val timerStatusCountdown: String,
    val timerStatusStopwatch: String,
    val navLabel: String,
    val recordingDefault: String,
    val recordingStatus: String,
    val downloadDefault: String,
    val openButton: String,
    val chargingPluggedDesc: String,
    val chargingBatteryDesc: String,
    val btConnectedTitle: String,
    val btDisconnectedTitle: String,
    val btConnectedShort: String,
    val btDisconnectedShort: String,
    val ringerSilentShort: String,
    val ringerVibrateShort: String,
    val ringerNormalShort: String,
    val ringerSilentTitle: String,
    val ringerSilentDesc: String,
    val ringerVibrateTitle: String,
    val ringerVibrateDesc: String,
    val ringerNormalTitle: String,
    val ringerNormalDesc: String,
    val timerDoneSub: String,
    val gotItButton: String,
    val flashlightOnButton: String,
    val flashlightOffButton: String,
    val quickTimer5MinButton: String,
    val settingsButton: String,
    val datePattern: String,

    // Foreground service & system event labels
    val serviceChannelName: String,
    val serviceChannelDesc: String,
    val serviceNotifTitle: String,
    val serviceNotifText: String,
    val serviceNotifStopAction: String,
    val chargingUnplugged: String,
    val chargingWireless: String,
    val chargingFast: String,
    val chargingStandard: String,
    val batteryFull: String,
    val batteryLow: String,
    val btDeviceFallback: String,
) {
    val audioOutputPhone: String get() = if (isEnglish) "This Phone" else "此手機"
    val audioOutputCast: String get() = if (isEnglish) "Cast Device" else "外部裝置"
    val audioOutputUsb: String get() = if (isEnglish) "USB Audio" else "USB 音訊"
    val audioOutputWired: String get() = if (isEnglish) "Wired Audio" else "有線耳機"
    val cdShuffle: String get() = if (isEnglish) "Shuffle" else "隨機播放"
    val cdFavorite: String get() = if (isEnglish) "Favorite" else "加入最愛"
    val cdRepeat: String get() = if (isEnglish) "Repeat" else "重複播放"
    val cdAudioOutput: String get() = if (isEnglish) "Audio Output Device" else "切換音訊輸出裝置"

    // App appearance (Liquid Glass Light / Dark / System)
    val appThemeCardTitle: String get() = if (isEnglish) "App Appearance" else "介面外觀"
    val appThemeCardSubtitle: String get() = if (isEnglish) "Choose light, dark, or system Liquid Glass" else "選擇淺色、深色或跟隨系統的液態玻璃介面"
    fun appThemeLabel(mode: AppThemeMode): String = when (mode) {
        AppThemeMode.SYSTEM -> if (isEnglish) "System" else "跟隨系統"
        AppThemeMode.DARK -> if (isEnglish) "Dark Glass" else "深色玻璃"
        AppThemeMode.LIGHT -> if (isEnglish) "Light Glass" else "淺色玻璃"
    }

    // Performance & display refresh rate
    val performanceCardTitle: String get() = if (isEnglish) "Display & Render Quality" else "顯示與渲染品質"
    val performanceCardSubtitle: String get() = if (isEnglish) "Adapts spring physics, blur, and motion to your panel" else "自動依更新率與裝置效能調整彈簧曲線、模糊與動態光效"
    fun renderQualityLabel(mode: RenderQualityMode): String = when (mode) {
        RenderQualityMode.AUTO -> if (isEnglish) "Auto" else "自動"
        RenderQualityMode.HIGH -> if (isEnglish) "High" else "高畫質"
        RenderQualityMode.BALANCED -> if (isEnglish) "Balanced" else "平衡"
        RenderQualityMode.ECO -> if (isEnglish) "Eco" else "省電"
    }
    fun renderQualityDesc(mode: RenderQualityMode): String = when (mode) {
        RenderQualityMode.AUTO -> if (isEnglish) "Follows battery saver and memory tier automatically" else "自動偵測省電模式與裝置記憶體並最佳化渲染"
        RenderQualityMode.HIGH -> if (isEnglish) "Full optical blur, ambient glow, and waveform motion" else "啟用完整光學柔焦、動態彩光與波形動畫"
        RenderQualityMode.BALANCED -> if (isEnglish) "Crisp motion with blur and glow pulse trimmed" else "保留流暢動畫，停用耗能柔焦與呼吸微光"
        RenderQualityMode.ECO -> if (isEnglish) "Static optics with minimal GPU and battery use" else "靜態光學樣式，最大化省電與穩定度"
    }
    fun displayRefreshBadge(hz: Int): String = "${hz} Hz"
    fun renderTierLabel(tier: RenderTier): String = when (tier) {
        RenderTier.HIGH -> if (isEnglish) "High" else "高畫質"
        RenderTier.BALANCED -> if (isEnglish) "Balanced" else "平衡"
        RenderTier.ECO -> if (isEnglish) "Eco" else "省電"
    }
    fun renderTierStatusLine(tier: RenderTier, powerSave: Boolean, lowRam: Boolean): String = when {
        isEnglish -> {
            val reason = when {
                powerSave -> " · Battery saver active"
                lowRam -> " · Low-RAM device"
                else -> ""
            }
            "Active tier: ${renderTierLabel(tier)}$reason"
        }
        else -> {
            val reason = when {
                powerSave -> " · 省電模式運作中"
                lowRam -> " · 低記憶體裝置"
                else -> ""
            }
            "目前渲染層級：${renderTierLabel(tier)}$reason"
        }
    }

    // Game mode
    val gameModeCardTitle: String get() = if (isEnglish) "Game Mode" else "遊戲模式"
    val gameModeCardSubtitle: String get() = if (isEnglish) "Keep full-screen gameplay distraction-free" else "遊玩期間避免動態島干擾視野與觸控"
    val gameModeToggleTitle: String get() = if (isEnglish) "Enable Game Mode" else "啟用遊戲模式"
    val gameModeToggleDesc: String get() = if (isEnglish) "Applies rule to detected games or selected apps" else "對偵測到的遊戲或自訂清單中的 App 套用規則"
    val gameModeActionHeader: String get() = if (isEnglish) "Behavior while gaming" else "遊戲中行為"
    fun gameModeActionLabel(action: GameModeAction): String = when (action) {
        GameModeAction.HIDE -> if (isEnglish) "Auto-Hide Island" else "完全隱藏膠囊"
        GameModeAction.MINIMAL_COMPACT -> if (isEnglish) "Minimal Pill" else "極簡收合模式"
    }
    val gameModeManualTitle: String get() = if (isEnglish) "Manual Game Mode" else "手動開啟遊戲模式"
    val gameModeManualDesc: String get() = if (isEnglish) "Instant override even without Accessibility enabled" else "未啟用無障礙服務時也能一鍵切換"
    val gameModeActiveBadge: String get() = if (isEnglish) "Active" else "生效中"
    val gameModeInactiveBadge: String get() = if (isEnglish) "Idle" else "未觸發"
    fun gameModePackagesButton(count: Int): String = if (isEnglish) {
        if (count == 0) "Select Custom Game Apps" else "Custom Game Apps ($count)"
    } else {
        if (count == 0) "選擇自訂遊戲 App" else "已選自訂遊戲 App（$count）"
    }
    val gameModePickerTitle: String get() = if (isEnglish) "Game Mode Apps" else "遊戲模式清單"
    val gameModePickerSubtitle: String get() = if (isEnglish) "Select games or immersive apps to trigger Game Mode" else "勾選要觸發遊戲模式的遊戲或全螢幕 App"
    val gameModeLimitationNote: String get() = if (isEnglish) {
        "Android restricts background foreground-app inspection. Automatic detection reads only the window package name when the optional Accessibility service is enabled (no screen content is read). Without it, use Manual Game Mode or Auto-hide in landscape."
    } else {
        "Android 系統限制背景讀取前景 App。開啟選配無障礙服務後，僅讀取視窗套件名稱以判斷遊戲（絕不讀取螢幕文字）。若未開啟，可使用手動切換或橫向自動隱藏。"
    }

    // Settings backup (JSON import / export)
    val backupCardTitle: String get() = if (isEnglish) "Settings Backup" else "設定備份與還原"
    val backupCardSubtitle: String get() = if (isEnglish) "Export or import preferences as a local JSON file" else "將個人設定匯出或匯入為本機 JSON 檔案"
    val backupCardDesc: String get() = if (isEnglish) {
        "Includes theme, layout, app lists, game mode, and gesture rules. Notifications and media are never included."
    } else {
        "包含介面主題、膠囊位置、App 清單、遊戲模式與互動偏好，不含任何通知或媒體內容。"
    }
    val exportSettingsButton: String get() = if (isEnglish) "Export JSON" else "匯出 JSON"
    val importSettingsButton: String get() = if (isEnglish) "Import JSON" else "匯入 JSON"
    val exportSuccessMsg: String get() = if (isEnglish) "Settings exported successfully." else "設定已成功匯出。"
    val exportFailedMsg: String get() = if (isEnglish) "Could not export settings." else "設定匯出失敗。"
    val importSuccessMsg: String get() = if (isEnglish) "Settings imported and applied." else "設定已匯入並套用。"
    fun importSuccessWithWarningsMsg(count: Int): String = if (isEnglish) {
        "Imported with $count minor warning(s)."
    } else {
        "已匯入設定（有 $count 項略過或自動修正）。"
    }
    fun importFailedMsg(reason: String): String = if (isEnglish) {
        "Import failed: $reason"
    } else {
        "匯入失敗：$reason"
    }

    // Engine phase badge & privacy banner
    fun phaseLabel(phase: IslandPhase): String = when (phase) {
        IslandPhase.HIDDEN -> if (isEnglish) "Hidden" else "隱藏"
        IslandPhase.IDLE -> if (isEnglish) "Idle Pill" else "待機膠囊"
        IslandPhase.COMPACT -> if (isEnglish) "Compact" else "收合"
        IslandPhase.DUAL_ACTIVITY -> if (isEnglish) "Dual Split" else "雙活動分裂"
        IslandPhase.EXPANDED -> if (isEnglish) "Expanded" else "已展開"
        IslandPhase.TRANSITIONING -> if (isEnglish) "Transitioning" else "轉場中"
    }
    val accessibilityPrivacyBanner: String get() = if (isEnglish) {
        "Privacy guarantee: Optional Accessibility is used solely for status-bar overlay depth and reading the foreground app package name for Game Mode. Screen text is never read or uploaded."
    } else {
        "隱私承諾：選配無障礙服務僅用於狀態列上方顯示層級，以及判斷前景套件名稱以啟用遊戲模式。絕不讀取螢幕文字，所有資料 100% 留在本機。"
    }
    val sandboxTapHint: String get() = if (isEnglish) "Tap the capsule to expand or collapse" else "點擊上方膠囊即可切換展開與收合"
    val idlePreviewHint: String get() = if (isEnglish) "Live idle capsule preview" else "即時待機膠囊預覽"
    val liveAudioLabel: String get() = if (isEnglish) "Live Stream" else "即時串流"
    val ongoingBadgeLabel: String get() = if (isEnglish) "Live" else "進行中"
    val stopwatchRunningBadge: String get() = if (isEnglish) "Running" else "計時中"
    val navActiveBadge: String get() = if (isEnglish) "Turn-by-turn" else "即時導航"

    // Dashboard & dedicated Permissions Screen (Next-Gen UI Refinement)
    val dashboardPreviewTitle: String get() = if (isEnglish) "Live Preview" else "互動預覽"
    val quickActionsTitle: String get() = if (isEnglish) "Quick Actions" else "常用快捷"
    val quickActionGameMode: String get() = if (isEnglish) "Game Mode" else "遊戲模式"
    val quickActionTimer5m: String get() = if (isEnglish) "5m Timer" else "5 分計時"
    val quickActionTheme: String get() = if (isEnglish) "Theme" else "外觀主題"
    val quickActionAlign: String get() = if (isEnglish) "Auto-Align" else "挖孔對齊"
    val statusSummaryTitle: String get() = if (isEnglish) "Service Summary" else "服務摘要"
    val metricOverlayLabel: String get() = if (isEnglish) "Overlay" else "顯示層級"
    val metricOverlayEnhanced: String get() = if (isEnglish) "Enhanced" else "無障礙置頂"
    val metricOverlayStandard: String get() = if (isEnglish) "Floating" else "懸浮視窗"
    val metricDisplayLabel: String get() = if (isEnglish) "Display" else "螢幕渲染"
    val metricActivityLabel: String get() = if (isEnglish) "Activity" else "目前活動"
    val metricActivityPlaying: String get() = if (isEnglish) "Media Live" else "媒體播放中"
    val metricActivityIdle: String get() = if (isEnglish) "Standby" else "待機中"
    fun metricActivityCount(count: Int): String = if (isEnglish) "$count active" else "$count 項活動"
    val permSummaryTitle: String get() = if (isEnglish) "Permissions" else "權限狀態"
    fun permSummaryReady(granted: Int, total: Int): String = if (isEnglish) "$granted / $total Ready" else "$granted / $total 已就緒"
    val permSummaryMissingCore: String get() = if (isEnglish) "Setup Needed" else "待開啟必要權限"
    val permSummaryManageButton: String get() = if (isEnglish) "Manage Permissions" else "管理完整權限"
    val permScreenTitle: String get() = if (isEnglish) "Permissions & Privacy" else "權限與隱私管理"
    val permScreenBackDesc: String get() = if (isEnglish) "Back" else "返回"
    val permCoreGroupTitle: String get() = if (isEnglish) "Core Permissions" else "必要權限"
    val permOptionalGroupTitle: String get() = if (isEnglish) "Optional Enhancements" else "選用增強功能"
    val permChipOverlay: String get() = if (isEnglish) "Overlay" else "懸浮"
    val permChipNotif: String get() = if (isEnglish) "Notify" else "通知"
    val permChipAccess: String get() = if (isEnglish) "Access" else "無障礙"

    // Material Debug Lab (v0.5.0)
    val materialLabEntryTitle: String get() = if (isEnglish) "Material Debug Lab" else "材質實驗室"
    val materialLabEntryDesc: String get() = if (isEnglish) {
        "Test real GPU backdrop refraction, optical sliders, spring physics, and rendering diagnostics."
    } else {
        "即時測試真實 GPU 背景折射、光學參數、物理彈簧與渲染降級診斷。"
    }
    val materialLabOpenButton: String get() = if (isEnglish) "Open Lab" else "進入實驗室"
    val materialLabResetButton: String get() = if (isEnglish) "Reset" else "重設預設值"
    val materialLabDiagnosticsTitle: String get() = if (isEnglish) "Pipeline Diagnostics" else "渲染管線與降級診斷"
    val materialLabRealNote: String get() = if (isEnglish) {
        "In-app glass samples real GPU GraphicsLayer pixels. Cross-app overlay uses analytical AGSL + own album art lensing (never captures other apps)."
    } else {
        "App 內玻璃取樣真實 GPU GraphicsLayer 背景；跨 App 動態島採原生 AGSL 光學解析與自身封面透鏡（絕不擷取其他 App 畫面）。"
    }
    val materialLabBgChecker: String get() = if (isEnglish) "Checkerboard" else "彩色棋盤格"
    val materialLabBgGradient: String get() = if (isEnglish) "Gradient" else "光譜漸層"
    val materialLabBgScroll: String get() = if (isEnglish) "Scrollable" else "可捲動內容"
    val materialLabModeReal: String get() = if (isEnglish) "v0.5 Real Refraction" else "v0.5 真實折射"
    val materialLabModeLegacy: String get() = if (isEnglish) "v0.4 Simulated" else "v0.4 原始模擬"
    val materialLabIslandPreviewTitle: String get() = if (isEnglish) "Dynamic Island State Preview" else "動態島狀態預覽"
    val materialLabSlidersTitle: String get() = if (isEnglish) "Optical & Physics Controls" else "光學與物理即時參數"
    val materialLabRefraction: String get() = if (isEnglish) "Refraction Strength" else "折射強度 (Refraction)"
    val materialLabThickness: String get() = if (isEnglish) "Optical Thickness" else "光學厚度 (Thickness)"
    val materialLabBlur: String get() = if (isEnglish) "Blur Radius" else "柔焦半徑 (Blur)"
    val materialLabFresnel: String get() = if (isEnglish) "Fresnel Intensity" else "菲涅耳邊緣 (Fresnel)"
    val materialLabSpecular: String get() = if (isEnglish) "Specular Intensity" else "鏡面高光 (Specular)"
    val materialLabDispersion: String get() = if (isEnglish) "Chromatic Dispersion" else "色散偏移 (Dispersion)"
    val materialLabTint: String get() = if (isEnglish) "Tint Opacity" else "霧面濃度 (Tint)"
    val materialLabEdgeSoftness: String get() = if (isEnglish) "Edge Softness" else "邊緣柔化 (Edge Softness)"
    val materialLabDamping: String get() = if (isEnglish) "Spring Damping" else "彈簧阻尼 (Damping)"
    val materialLabStiffness: String get() = if (isEnglish) "Spring Stiffness" else "彈簧剛性 (Stiffness)"
    val permChipBattery: String get() = if (isEnglish) "Battery" else "電池"
    fun alignedToastMsg(offsetDp: Int): String = if (isEnglish) "Aligned (top ${offsetDp}dp)" else "已自動對齊（頂距 ${offsetDp}dp）"
    val sidebarExpandDesc: String get() = if (isEnglish) "Expand navigation sidebar" else "展開側邊導覽列"
    val sidebarCompactDesc: String get() = if (isEnglish) "Switch to compact sidebar" else "切換精簡導覽列"
    val sidebarCollapseDesc: String get() = if (isEnglish) "Collapse navigation sidebar" else "收合側邊導覽列"
    val sidebarOpenDesc: String get() = if (isEnglish) "Open navigation menu" else "開啟導覽選單"

    fun timerRemainingText(formatted: String, paused: Boolean): String =
        if (isEnglish) {
            "$formatted left" + if (paused) timerPausedSuffix else ""
        } else {
            "剩餘 $formatted" + if (paused) timerPausedSuffix else ""
        }

    fun quickTimerChip(mins: Int): String = if (isEnglish) "${mins}m" else "$mins 分"

    fun quickTimerLabel(mins: Int): String =
        if (isEnglish) "$mins min timer" else "$mins 分鐘倒數"

    fun allAppsEnabledDesc(blockedCount: Int): String =
        if (isEnglish) "Enabled ($blockedCount apps excluded)"
        else "已開啟（僅排除黑名單中的 $blockedCount 個 App）"

    fun allAppsDisabledDesc(allowedCount: Int): String =
        if (isEnglish) "Allowlist mode ($allowedCount apps allowed)"
        else "白名單模式（僅允許 $allowedCount 個 App）"

    fun favoritesSelectedDesc(count: Int): String =
        if (isEnglish) "$count favorite apps selected"
        else "已選擇 $count 個快捷 App"

    fun deviceModelLine(displayName: String, formFactor: DeviceFormFactor, matchedProfile: String?): String {
        val modelSuffix = matchedProfile?.let { if (isEnglish) " ($it)" else "（$it）" }.orEmpty()
        return if (isEnglish) {
            "Device: $displayName · ${formFactorLabel(formFactor)}$modelSuffix"
        } else {
            "裝置型號：$displayName · ${formFactorLabel(formFactor)}$modelSuffix"
        }
    }

    fun cutoutDetectLine(
        statusBarDp: Int,
        position: CutoutPosition,
        usedHardwareCutout: Boolean,
        cutoutWidthDp: Int,
        cutoutHeightDp: Int,
    ): String {
        val source = if (usedHardwareCutout) {
            if (cutoutWidthDp > 0 && cutoutHeightDp > 0) {
                if (isEnglish) "HW cutout ${cutoutWidthDp}×${cutoutHeightDp} dp"
                else "硬體挖孔 ${cutoutWidthDp}×${cutoutHeightDp} dp"
            } else {
                sourceHwCutoutCoords
            }
        } else {
            sourceModelEstimate
        }
        return if (isEnglish) {
            "Detected: Status bar $statusBarDp dp · ${cutoutPositionLabel(position)} ($source)"
        } else {
            "偵測結果：通知列 $statusBarDp dp · ${cutoutPositionLabel(position)}（$source）"
        }
    }

    fun secondsLabel(sec: Int): String = if (isEnglish) "${sec}s" else "$sec 秒"

    fun currentVersionText(version: String): String =
        if (isEnglish) "Current version $version" else "目前版本 $version"

    fun newVersionAvailableText(tag: String): String =
        if (isEnglish) "Update available: $tag" else "有新版本 $tag 可更新"

    fun upToDateText(tag: String): String =
        if (isEnglish) "Up to date ($tag)" else "已是最新版本（$tag）"

    fun checkFailedText(msg: String?): String =
        if (isEnglish) "Check failed: $msg" else "檢查失敗：$msg"

    fun downloadingProgressText(pct: Int): String =
        if (isEnglish) "Downloading $pct%" else "下載中 $pct%"

    fun updateFailedText(msg: String?): String =
        if (isEnglish) "Update failed: $msg" else "更新失敗：$msg"

    fun timerDoneTitle(label: String): String {
        val clean = localizeTimerLabel(label, isCountDown = true)
        return if (isEnglish) "$clean done" else "${clean}時間到"
    }

    fun timerDoneExpandedTitle(label: String): String {
        val clean = localizeTimerLabel(label, isCountDown = true)
        return if (isEnglish) "$clean is done!" else "${clean}時間到！"
    }

    fun localizeTimerLabel(raw: String, isCountDown: Boolean): String = when {
        raw.isBlank() -> if (isCountDown) timerDefault else stopwatchDefault
        raw == "計時器" || raw.equals("Timer", ignoreCase = true) -> timerDefault
        raw == "碼錶" || raw == "碼表" || raw.equals("Stopwatch", ignoreCase = true) -> stopwatchDefault
        else -> raw
    }

    fun localizeChargingLabel(raw: String, plugged: Boolean): String = when (raw) {
        "充電中", "Charging" -> chargingStandard
        "快速充電中", "Fast Charging" -> chargingFast
        "無線充電中", "Wireless Charging" -> chargingWireless
        "已拔除充電", "Unplugged" -> chargingUnplugged
        "電量已充飽", "Fully Charged" -> batteryFull
        "電量偏低", "Low Battery" -> batteryLow
        "無線閃充中", "Turbo Wireless Charging" -> demoChargingLabel
        else -> raw.ifBlank { if (plugged) chargingStandard else chargingUnplugged }
    }

    fun themeLabel(style: IslandThemeStyle): String = when (style) {
        IslandThemeStyle.OBSIDIAN_OLED -> if (isEnglish) "Obsidian OLED Black" else style.label
        IslandThemeStyle.DYNAMIC_GLOW -> if (isEnglish) "Dynamic Glow" else style.label
        IslandThemeStyle.AETHER_GLASS -> if (isEnglish) "Aether Glass" else style.label
    }

    fun themeDesc(style: IslandThemeStyle): String = when (style) {
        IslandThemeStyle.OBSIDIAN_OLED -> if (isEnglish) "Pure black liquid capsule with hairline specular rim" else style.description
        IslandThemeStyle.DYNAMIC_GLOW -> if (isEnglish) "Ambient breathing aura synced to album & app colors" else style.description
        IslandThemeStyle.AETHER_GLASS -> if (isEnglish) "Translucent deep cyan glass with cool rim lighting" else style.description
    }

    fun animationLabel(style: AnimationStyle): String = when (style) {
        AnimationStyle.FLUID_SPRING -> if (isEnglish) "Fluid Spring" else style.label
        AnimationStyle.ELASTIC_JELLY -> if (isEnglish) "Fluid Jelly" else style.label
        AnimationStyle.SNAPPY -> if (isEnglish) "Snappy" else style.label
    }

    fun persistenceLabel(mode: PersistenceMode): String = when (mode) {
        PersistenceMode.ALWAYS_SHOW_PILL -> if (isEnglish) "Always-on Pill" else mode.label
        PersistenceMode.AUTO_HIDE_IDLE -> if (isEnglish) "Active Only" else mode.label
    }

    fun idleStyleLabel(style: IdleStyle): String = when (style) {
        IdleStyle.MINIMAL_PILL -> if (isEnglish) "Minimal Indicator Dot" else style.label
        IdleStyle.CLOCK_BATTERY -> if (isEnglish) "Time & Battery" else style.label
        IdleStyle.SHORTCUTS_DOT -> if (isEnglish) "Minimal Black" else style.label
    }

    fun formFactorLabel(formFactor: DeviceFormFactor): String = when (formFactor) {
        DeviceFormFactor.PHONE -> if (isEnglish) "Phone" else formFactor.label
        DeviceFormFactor.FOLDABLE -> if (isEnglish) "Foldable" else formFactor.label
        DeviceFormFactor.TABLET -> if (isEnglish) "Tablet" else formFactor.label
    }

    fun cutoutPositionLabel(pos: CutoutPosition): String = when (pos) {
        CutoutPosition.CENTER_PUNCH -> if (isEnglish) "Center punch-hole" else pos.label
        CutoutPosition.LEFT_PUNCH -> if (isEnglish) "Top-left punch-hole" else pos.label
        CutoutPosition.RIGHT_PUNCH -> if (isEnglish) "Top-right punch-hole" else pos.label
        CutoutPosition.CENTER_PILL -> if (isEnglish) "Center pill cutout" else pos.label
        CutoutPosition.TOP_NOTCH -> if (isEnglish) "Notch / teardrop" else pos.label
        CutoutPosition.BEZEL_NO_CUTOUT -> if (isEnglish) "Bezel / no cutout" else pos.label
    }

    fun languageOptionLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.SYSTEM -> langFollowSystem
        AppLanguage.ZH_TW -> langZhTw
        AppLanguage.EN -> langEn
    }
}

object Strings {
    val zhTw = AppStrings(
        isEnglish = false,
        tabHome = "控制台",
        tabApps = "應用",
        tabAppearance = "外觀",
        tabBehavior = "互動",
        headerSubtitle = "全 App 喚醒 · 液態黑曜石動態島 · 專業功能全開",
        statusRunning = "運作中",
        statusStandby = "待命",
        controlRunningEnhanced = "動態島運作中（鎖屏與狀態列增強模式）",
        controlRunning = "動態島運作中",
        controlNeedPermission = "請先授權下方「懸浮窗權限」即可啟動",
        controlReady = "準備就緒，點擊啟動頂部膠囊",
        startButton = "啟動動態島",
        stopButton = "停止",
        sandboxTitle = "即時互動預覽（可點擊 / 長按 / 滑動）",
        sceneIdle = "待機",
        sceneMusic = "音樂",
        sceneSplit = "雙活動",
        sceneNotification = "通知回覆",
        sceneCall = "來電",
        sceneCharging = "充電",
        sceneBluetooth = "藍牙耳機",
        sceneTimer = "計時器",
        sceneStopwatch = "碼錶",
        sceneNav = "導航",
        sceneDownload = "下載",
        demoTimerLabel = "手沖咖啡",
        demoStopwatchLabel = "碼錶",
        demoMsgTitle = "林小宇",
        demoMsgBody = "晚上 7 點老地方見！順便幫我帶杯拿鐵 ☕",
        demoReplyAction = "回覆",
        demoReplyHint = "輸入訊息…",
        demoMarkReadAction = "已讀",
        demoCallApp = "電話",
        demoCallTitle = "陳建宏",
        demoCallText = "行動電話",
        demoDecline = "掛斷",
        demoAnswer = "接聽",
        demoNavApp = "Google 地圖",
        demoNavTitle = "300 公尺後右轉",
        demoNavText = "信義路五段 · 預計 12 分鐘抵達",
        demoDlText = "正在下載 · 剩餘 8 秒",
        demoChargingLabel = "無線閃充中",
        permissionsTitle = "權限與增強設定",
        permEnabled = "已啟用",
        permSetup = "設定",
        permOverlayTitle = "懸浮窗權限（必備）",
        permOverlayDesc = "讓動態島浮在所有 App 上方",
        permNotifAccessTitle = "通知存取權（必備）",
        permNotifAccessDesc = "讓所有 App 通知、音樂、導航、計時器都能喚醒動態島",
        permAccessibilityTitle = "進階鎖屏覆蓋（選配 · 無障礙）",
        permAccessibilityDesc = "蓋過系統狀態列與鎖定畫面；僅繪製懸浮層，不讀取螢幕內容",
        permBatteryTitle = "電池最佳化白名單（建議）",
        permBatteryDesc = "避免系統在背景殺掉動態島服務",
        permPostNotifTitle = "通知顯示權限",
        permPostNotifDesc = "顯示前景服務運作中常駐通知",
        permBtTitle = "藍牙耳機權限（選配）",
        permBtDesc = "連線藍牙耳機時顯示專屬連線彈窗與電量",
        quickTimerTitle = "快速倒數計時器",
        timerPausedSuffix = "（已暫停）",
        resumeLabel = "繼續",
        pauseLabel = "暫停",
        addMinuteLong = "+1 分鐘",
        addMinuteShort = "+1 分",
        cancelLabel = "取消",
        appsTitle = "應用與即時動態",
        appsSubtitle = "預設支援手機上所有 App 喚醒動態島，也能自行設定黑名單 / 白名單",
        allAppsCardTitle = "全 App 喚醒設定",
        allAppsToggleTitle = "所有 App 都能喚醒動態島",
        manageBlocklistButton = "管理黑名單（排除特定 App）",
        manageAllowlistButton = "選擇允許喚醒的 App 白名單",
        liveActivitiesTitle = "即時動態（Live Activities）",
        liveMusicTitle = "音樂與媒體",
        liveMusicDesc = "彩色動態波形進度條、隨機/最愛按鈕與音訊輸出裝置",
        liveNotifTitle = "所有通知彈出",
        liveNotifDesc = "支援 MessagingStyle、大圖與快捷回覆",
        liveOngoingTitle = "持續性即時動態",
        liveOngoingDesc = "外送進度、錄音/錄影、常駐工具等",
        liveCallTitle = "來電與通話計時",
        liveCallDesc = "來電接聽/掛斷按鈕與即時通話秒數",
        liveTimerTitle = "計時器 / 碼錶",
        liveTimerDesc = "支援內建與系統時鐘 App 倒數與毫秒碼錶",
        liveNavTitle = "地圖導航",
        liveNavDesc = "Google 地圖 / Waze 轉彎指示與預計抵達",
        liveDownloadTitle = "下載與上傳進度",
        liveDownloadDesc = "動態顯示百分比與進度環",
        systemEventsTitle = "系統事件彈窗",
        sysChargingTitle = "充電 / 快充 / 低電量 / 充飽",
        sysChargingDesc = "發光綠色充電環與電量狀態提示",
        sysBluetoothTitle = "藍牙耳機連線",
        sysBluetoothDesc = "無線耳機連線彈窗與電量進度環",
        sysRingerTitle = "靜音 / 震動 / 響鈴切換",
        sysRingerDesc = "切換系統鈴聲模式時顯示即時動畫提示",
        favoritesCardTitle = "待機快捷最愛 App（最多 5 個）",
        favoritesEmptyDesc = "展開待機膠囊時可一鍵啟動最愛 App",
        favoritesButton = "設定快捷啟動 App",
        pickerBlocklistTitle = "管理黑名單",
        pickerBlocklistSubtitle = "勾選的 App 將不會喚醒動態島",
        pickerAllowlistTitle = "選擇白名單",
        pickerAllowlistSubtitle = "只有勾選的 App 可以喚醒動態島",
        pickerFavoritesTitle = "待機快捷 App",
        pickerFavoritesSubtitle = "展開待機膠囊時直接點擊啟動（最多 5 個）",
        pickerCloseDesc = "關閉",
        pickerSearchHint = "搜尋 App 名稱或套件名稱",
        pickerShowSystem = "顯示系統 App",
        pickerSelectAll = "全選",
        pickerClear = "清除",
        appearanceTitle = "外觀與特效",
        themeCardTitle = "膠囊主題",
        animationCardTitle = "流體動畫物理",
        persistenceCardTitle = "持久顯示（常駐膠囊）",
        idleContentLabel = "待機膠囊內容",
        positionCardTitle = "位置與尺寸（型號偵測與挖孔對齊）",
        fillStatusBarTitle = "偵測通知列並填滿上方空缺",
        fillStatusBarDesc = "自動偵測通知列高度，讓動態島進入狀態列並於展開時填滿螢幕頂部空缺",
        sourceHwCutoutCoords = "硬體挖孔座標",
        sourceModelEstimate = "機型資料庫估算",
        detectAlignButton = "自動偵測機型與挖孔並對齊",
        sliderTopOffset = "垂直位置（距頂端）",
        sliderHorizOffset = "水平微調",
        sliderPillHeight = "膠囊基準高度",
        sliderScale = "整體縮放",
        alignmentLabel = "水平對齊",
        alignLeft = "靠左",
        alignCenter = "置中",
        alignRight = "靠右",
        visualEffectsTitle = "視覺特效",
        fxEdgeGlowTitle = "邊緣流光 LED 脈衝",
        fxEdgeGlowDesc = "膠囊外緣隨活動主色柔和流動",
        fxMulticolorTitle = "彩色 6 柱音樂波形",
        fxMulticolorDesc = "依據專輯封面萃取漸層色",
        fxRotatingTitle = "專輯封面旋轉動畫",
        fxRotatingDesc = "播放音樂時封面緩慢旋轉",
        fxAlbumBlurTitle = "展開音樂模糊氛圍底圖",
        fxAlbumBlurDesc = "使用專輯封面做柔焦玻璃背景",
        behaviorTitle = "互動與系統",
        languageCardTitle = "語言 / Language",
        langFollowSystem = "跟隨系統",
        langZhTw = "繁體中文",
        langEn = "English",
        gesturesCardTitle = "手勢與互動",
        tapNotifOpenTitle = "點擊通知直接開啟 App",
        tapNotifOpenDesc = "開啟時輕點通知膠囊立即跳轉來源 App，長按展開預覽",
        tapToExpandTitle = "點擊展開 / 長按開啟 App",
        tapToExpandDesc = "控制音樂、計時器等其他活動的點擊行為",
        twoPopupsTitle = "雙活動分裂氣泡（Two Popups）",
        twoPopupsDesc = "同時有多個活動時在右側分裂出衛星圓球",
        swipeDismissTitle = "左右滑動清除通知",
        swipeDismissDesc = "當僅有一則通知時滑動即可移除",
        syncClearTitle = "同步清除系統通知列",
        syncClearDesc = "在動態島滑掉通知時一併從通知列清除",
        touchOutsideTitle = "點擊空白處自動收合",
        touchOutsideDesc = "點展開卡片外部自動縮回膠囊",
        hapticTitle = "觸覺震動回饋",
        hapticDesc = "點擊、長按、滑動與插電時提供細膩震動",
        persistenceNotifCardTitle = "持久通知與自動展開",
        keepPersistentTitle = "通知常駐保留（直到手動清除）",
        keepPersistentDesc = "通知常駐於頂部膠囊，直到手動滑掉清除",
        notifDurationLabel = "通知停留時間",
        autoExpandTitle = "新通知自動展開彈出",
        autoExpandDesc = "收到訊息時自動展開預覽與回覆按鈕",
        autoExpandDurationLabel = "自動展開停留時間",
        autoCollapseLabel = "手動展開後自動收合",
        neverAutoCollapse = "不自動收合",
        privacyCardTitle = "隱私與螢幕模式",
        showOnLockTitle = "鎖定畫面顯示動態島",
        showOnLockDesc = "搭配「無障礙覆蓋」可在鎖屏直接顯示",
        redactLockTitle = "鎖定畫面隱藏通知內文",
        redactLockDesc = "只顯示 App 名稱，解鎖後顯示完整訊息",
        hideLandscapeTitle = "橫向時隱藏動態島",
        hideLandscapeDesc = "預設關閉；開啟後在橫向畫面自動隱藏，返回直向時自動恢復",
        updateCardTitle = "應用程式更新",
        checkUpdateButton = "檢查更新",
        checkingUpdate = "檢查更新中…",
        noReleaseFound = "查不到 Release 資訊",
        downloadInstallButton = "下載並安裝",
        downloadingAndVerifying = "下載並驗證中…",
        verifiedLaunchingInstaller = "驗證通過（SHA-256 + 簽章），開啟系統安裝器",
        updateSecurityNote = "更新會驗證 SHA-256、套件名稱、版本與簽章指紋，絕不靜默安裝。",
        aboutCardTitle = "關於",
        aboutBody = "Kotlin + Jetpack Compose · Aether Liquid OLED\n" +
            "通知、媒體與即時動態皆只在本機即時渲染，絕不上傳伺服器；" +
            "網路權限僅用於檢查 GitHub Releases 更新。",
        cdCall = "通話",
        cdNavigation = "導航",
        cdBluetoothAudio = "藍牙音訊",
        cdTimerDone = "計時結束",
        cdPrevious = "上一首",
        cdPause = "暫停",
        cdPlay = "播放",
        cdNext = "下一首",
        cdClear = "清除",
        cdNotifImage = "通知圖片",
        cdSendReply = "送出回覆",
        cdOpenCall = "開啟通話",
        cdRecording = "錄製中",
        cdArtwork = "封面",
        cdMusic = "音樂",
        unknownTrack = "未知歌曲",
        redactedText = "鎖定畫面已隱藏通知內容",
        tapToOpenApp = "點擊開啟應用程式",
        replyPlaceholder = "輸入回覆訊息…",
        ongoingCallDefault = "通話中",
        timerDefault = "計時器",
        stopwatchDefault = "碼錶",
        timerStatusPaused = "已暫停",
        timerStatusCountdown = "倒數計時中",
        timerStatusStopwatch = "正計時中",
        navLabel = "導航中",
        recordingDefault = "錄製中",
        recordingStatus = "錄製進行中",
        downloadDefault = "下載中",
        openButton = "開啟",
        chargingPluggedDesc = "電源已連接",
        chargingBatteryDesc = "使用電池中",
        btConnectedTitle = "已連線藍牙音訊",
        btDisconnectedTitle = "藍牙音訊已中斷",
        btConnectedShort = "已連線",
        btDisconnectedShort = "已中斷",
        ringerSilentShort = "靜音",
        ringerVibrateShort = "震動",
        ringerNormalShort = "響鈴",
        ringerSilentTitle = "靜音模式",
        ringerSilentDesc = "來電與通知已靜音",
        ringerVibrateTitle = "震動模式",
        ringerVibrateDesc = "收到提醒時僅震動",
        ringerNormalTitle = "響鈴模式",
        ringerNormalDesc = "已恢復系統鈴聲",
        timerDoneSub = "點擊收合提示",
        gotItButton = "知道了",
        flashlightOnButton = "關閉燈",
        flashlightOffButton = "手電筒",
        quickTimer5MinButton = "5 分計時",
        settingsButton = "設定",
        datePattern = "M月d日 EEEE",
        serviceChannelName = "動態島膠囊",
        serviceChannelDesc = "Aether Dynamic 膠囊常駐服務通知",
        serviceNotifTitle = "Aether Dynamic 運作中",
        serviceNotifText = "點擊開啟動態島控制台",
        serviceNotifStopAction = "停止動態島",
        chargingUnplugged = "已拔除充電",
        chargingWireless = "無線充電中",
        chargingFast = "快速充電中",
        chargingStandard = "充電中",
        batteryFull = "電量已充飽",
        batteryLow = "電量偏低",
        btDeviceFallback = "藍牙裝置",
    )

    val en = AppStrings(
        isEnglish = true,
        tabHome = "Home",
        tabApps = "Apps",
        tabAppearance = "Style",
        tabBehavior = "System",
        headerSubtitle = "All-App Wake · Liquid Obsidian Island · Full Features",
        statusRunning = "Active",
        statusStandby = "Standby",
        controlRunningEnhanced = "Dynamic Island running (lock screen & status bar enhanced)",
        controlRunning = "Dynamic Island running",
        controlNeedPermission = "Grant Overlay permission below to get started",
        controlReady = "Ready — tap to launch the top capsule",
        startButton = "Start Dynamic Island",
        stopButton = "Stop",
        sandboxTitle = "Live Interactive Preview (tap / hold / swipe)",
        sceneIdle = "Idle",
        sceneMusic = "Music",
        sceneSplit = "Split",
        sceneNotification = "Reply",
        sceneCall = "Call",
        sceneCharging = "Charge",
        sceneBluetooth = "Bluetooth",
        sceneTimer = "Timer",
        sceneStopwatch = "Stopwatch",
        sceneNav = "Nav",
        sceneDownload = "Download",
        demoTimerLabel = "Pour-over Coffee",
        demoStopwatchLabel = "Stopwatch",
        demoMsgTitle = "Alex Lin",
        demoMsgBody = "See you at 7 PM! Mind grabbing a latte on the way?",
        demoReplyAction = "Reply",
        demoReplyHint = "Type a message…",
        demoMarkReadAction = "Mark read",
        demoCallApp = "Phone",
        demoCallTitle = "Jordan Chen",
        demoCallText = "Mobile",
        demoDecline = "Decline",
        demoAnswer = "Answer",
        demoNavApp = "Google Maps",
        demoNavTitle = "Turn right in 300 m",
        demoNavText = "Xinyi Rd Sec 5 · ETA 12 min",
        demoDlText = "Downloading · 8s left",
        demoChargingLabel = "Turbo Wireless Charging",
        permissionsTitle = "Permissions & Enhancements",
        permEnabled = "Enabled",
        permSetup = "Allow",
        permOverlayTitle = "Display Over Other Apps (Required)",
        permOverlayDesc = "Float the Dynamic Island capsule above all apps",
        permNotifAccessTitle = "Notification Access (Required)",
        permNotifAccessDesc = "Let notifications, media, navigation, and timers wake the island",
        permAccessibilityTitle = "Enhanced Lock Screen Overlay (Optional)",
        permAccessibilityDesc = "Draw over status bar and lock screen without reading screen content",
        permBatteryTitle = "Battery Optimization Exemption (Recommended)",
        permBatteryDesc = "Prevent the OS from killing the island service in the background",
        permPostNotifTitle = "Show Notifications",
        permPostNotifDesc = "Display the foreground service status notification",
        permBtTitle = "Bluetooth Headset Access (Optional)",
        permBtDesc = "Show wireless headset connection popups and battery rings",
        quickTimerTitle = "Quick Countdown Timer",
        timerPausedSuffix = " (Paused)",
        resumeLabel = "Resume",
        pauseLabel = "Pause",
        addMinuteLong = "+1 min",
        addMinuteShort = "+1m",
        cancelLabel = "Cancel",
        appsTitle = "Apps & Live Activities",
        appsSubtitle = "All installed apps wake the island by default, with optional blocklist / allowlist",
        allAppsCardTitle = "All-App Wake",
        allAppsToggleTitle = "Allow all apps to wake Dynamic Island",
        manageBlocklistButton = "Manage blocklist (exclude apps)",
        manageAllowlistButton = "Manage allowlist (selected apps only)",
        liveActivitiesTitle = "Live Activities",
        liveMusicTitle = "Music & Media",
        liveMusicDesc = "Animated multicolor waveform seek bar, shuffle/favorite controls & output device",
        liveNotifTitle = "All Notification Popups",
        liveNotifDesc = "Supports MessagingStyle, big images, and Quick Reply",
        liveOngoingTitle = "Ongoing Live Activities",
        liveOngoingDesc = "Delivery tracking, recording, persistent tools, and more",
        liveCallTitle = "Calls & Duration",
        liveCallDesc = "Answer/decline controls and live call timer",
        liveTimerTitle = "Timers & Stopwatch",
        liveTimerDesc = "Built-in & system clock countdowns plus millisecond stopwatch",
        liveNavTitle = "Navigation",
        liveNavDesc = "Google Maps / Waze turn guidance and ETA",
        liveDownloadTitle = "Downloads & Uploads",
        liveDownloadDesc = "Live progress ring and percentage readout",
        systemEventsTitle = "System Event Popups",
        sysChargingTitle = "Charging / Fast / Low / Full",
        sysChargingDesc = "Luminous green charge ring and battery alerts",
        sysBluetoothTitle = "Bluetooth Audio",
        sysBluetoothDesc = "Wireless headset connection popup and battery ring",
        sysRingerTitle = "Silent / Vibrate / Ring",
        sysRingerDesc = "Animated banner when switching ringer modes",
        favoritesCardTitle = "Idle Quick Launch Favorites (Up to 5)",
        favoritesEmptyDesc = "Launch favorite apps from the expanded idle capsule",
        favoritesButton = "Choose Favorite Apps",
        pickerBlocklistTitle = "Manage Blocklist",
        pickerBlocklistSubtitle = "Checked apps will not wake Dynamic Island",
        pickerAllowlistTitle = "Choose Allowlist",
        pickerAllowlistSubtitle = "Only checked apps can wake Dynamic Island",
        pickerFavoritesTitle = "Favorite Quick Apps",
        pickerFavoritesSubtitle = "Tap to launch from expanded idle hub (max 5)",
        pickerCloseDesc = "Close",
        pickerSearchHint = "Search app name or package",
        pickerShowSystem = "Show system apps",
        pickerSelectAll = "Select all",
        pickerClear = "Clear",
        appearanceTitle = "Style & Effects",
        themeCardTitle = "Capsule Theme",
        animationCardTitle = "Motion Physics",
        persistenceCardTitle = "Persistence (Always-on Pill)",
        idleContentLabel = "Idle Pill Style",
        positionCardTitle = "Position & Cutout Alignment",
        fillStatusBarTitle = "Detect status bar & fill top gap",
        fillStatusBarDesc = "Extend into status bar and fill the top edge seamlessly when expanded",
        sourceHwCutoutCoords = "HW cutout bounds",
        sourceModelEstimate = "model profile estimate",
        detectAlignButton = "Auto-Detect Device & Align Cutout",
        sliderTopOffset = "Vertical offset (from top)",
        sliderHorizOffset = "Horizontal offset",
        sliderPillHeight = "Base pill height",
        sliderScale = "Overall scale",
        alignmentLabel = "Horizontal alignment",
        alignLeft = "Left",
        alignCenter = "Center",
        alignRight = "Right",
        visualEffectsTitle = "Visual Effects",
        fxEdgeGlowTitle = "Edge Glow LED Pulse",
        fxEdgeGlowDesc = "Subtle flowing glow tinted to the active item",
        fxMulticolorTitle = "6-Bar Multicolor Waveform",
        fxMulticolorDesc = "Extract vibrant gradient colors from album art",
        fxRotatingTitle = "Rotating Album Art",
        fxRotatingDesc = "Slowly spin album artwork while playing",
        fxAlbumBlurTitle = "Blurred Music Background",
        fxAlbumBlurDesc = "Use soft-blurred album art behind expanded player",
        behaviorTitle = "Behavior & System",
        languageCardTitle = "Language / 語言",
        langFollowSystem = "Follow System",
        langZhTw = "繁體中文",
        langEn = "English",
        gesturesCardTitle = "Gestures & Interaction",
        tapNotifOpenTitle = "Tap notification to open app",
        tapNotifOpenDesc = "Tap opens source app directly; long-press expands preview",
        tapToExpandTitle = "Tap to expand / hold to open",
        tapToExpandDesc = "Applies to music, timer, and other live activities",
        twoPopupsTitle = "Split Dual Popups",
        twoPopupsDesc = "Detach a satellite bubble when two activities run together",
        swipeDismissTitle = "Swipe to dismiss notification",
        swipeDismissDesc = "Swipe left or right to dismiss when only one item is shown",
        syncClearTitle = "Clear system notification too",
        syncClearDesc = "Also remove the notification from the Android shade",
        touchOutsideTitle = "Tap outside to collapse",
        touchOutsideDesc = "Collapse expanded cards when touching outside",
        hapticTitle = "Haptic feedback",
        hapticDesc = "Tactile feedback on tap, hold, swipe, and charging",
        persistenceNotifCardTitle = "Persistent Notifications & Auto-Expand",
        keepPersistentTitle = "Keep notifications until dismissed",
        keepPersistentDesc = "Keep notifications pinned in the capsule until cleared",
        notifDurationLabel = "Notification timeout",
        autoExpandTitle = "Auto-expand incoming notifications",
        autoExpandDesc = "Briefly expand messages with preview and reply buttons",
        autoExpandDurationLabel = "Auto-expand duration",
        autoCollapseLabel = "Auto-collapse after manual expand",
        neverAutoCollapse = "Never",
        privacyCardTitle = "Privacy & Display",
        showOnLockTitle = "Show on lock screen",
        showOnLockDesc = "Works with Accessibility overlay on supported devices",
        redactLockTitle = "Hide message content on lock screen",
        redactLockDesc = "Show app name only until unlocked",
        hideLandscapeTitle = "Hide Dynamic Island in landscape",
        hideLandscapeDesc = "Off by default; hides in landscape and restores automatically in portrait",
        updateCardTitle = "App Updates",
        checkUpdateButton = "Check for Updates",
        checkingUpdate = "Checking for updates…",
        noReleaseFound = "No release information found",
        downloadInstallButton = "Download & Install",
        downloadingAndVerifying = "Downloading & verifying…",
        verifiedLaunchingInstaller = "Verified (SHA-256 + signature). Opening installer…",
        updateSecurityNote = "Updates verify SHA-256, package name, version, and signing cert; never silent.",
        aboutCardTitle = "About",
        aboutBody = "Kotlin + Jetpack Compose · Aether Liquid OLED\n" +
            "Notifications, media, and live activities render locally on-device and are never uploaded. " +
            "Internet access is used solely to check GitHub Releases for updates.",
        cdCall = "Call",
        cdNavigation = "Navigation",
        cdBluetoothAudio = "Bluetooth Audio",
        cdTimerDone = "Timer Done",
        cdPrevious = "Previous",
        cdPause = "Pause",
        cdPlay = "Play",
        cdNext = "Next",
        cdClear = "Dismiss",
        cdNotifImage = "Notification image",
        cdSendReply = "Send reply",
        cdOpenCall = "Open call",
        cdRecording = "Recording",
        cdArtwork = "Album artwork",
        cdMusic = "Music",
        unknownTrack = "Unknown Track",
        redactedText = "Content hidden on lock screen",
        tapToOpenApp = "Tap to open app",
        replyPlaceholder = "Type a reply…",
        ongoingCallDefault = "Ongoing Call",
        timerDefault = "Timer",
        stopwatchDefault = "Stopwatch",
        timerStatusPaused = "Paused",
        timerStatusCountdown = "Counting down",
        timerStatusStopwatch = "Elapsed",
        navLabel = "Navigation",
        recordingDefault = "Recording",
        recordingStatus = "Recording in progress",
        downloadDefault = "Downloading",
        openButton = "Open",
        chargingPluggedDesc = "Power connected",
        chargingBatteryDesc = "Running on battery",
        btConnectedTitle = "Bluetooth audio connected",
        btDisconnectedTitle = "Bluetooth audio disconnected",
        btConnectedShort = "Connected",
        btDisconnectedShort = "Disconnected",
        ringerSilentShort = "Silent",
        ringerVibrateShort = "Vibrate",
        ringerNormalShort = "Ring",
        ringerSilentTitle = "Silent Mode",
        ringerSilentDesc = "Calls & notifications muted",
        ringerVibrateTitle = "Vibrate Mode",
        ringerVibrateDesc = "Vibrate for incoming alerts",
        ringerNormalTitle = "Ring Mode",
        ringerNormalDesc = "System ringtone restored",
        timerDoneSub = "Tap to dismiss",
        gotItButton = "Done",
        flashlightOnButton = "Turn Off",
        flashlightOffButton = "Torch",
        quickTimer5MinButton = "5m Timer",
        settingsButton = "Settings",
        datePattern = "EEE, MMM d",
        serviceChannelName = "Dynamic Island",
        serviceChannelDesc = "Aether Dynamic persistent overlay service",
        serviceNotifTitle = "Aether Dynamic Active",
        serviceNotifText = "Tap to open control center",
        serviceNotifStopAction = "Stop Island",
        chargingUnplugged = "Unplugged",
        chargingWireless = "Wireless Charging",
        chargingFast = "Fast Charging",
        chargingStandard = "Charging",
        batteryFull = "Fully Charged",
        batteryLow = "Low Battery",
        btDeviceFallback = "Bluetooth Device",
    )

    fun of(language: AppLanguage, locale: Locale = Locale.getDefault()): AppStrings =
        if (isEnglishActive(language, locale)) en else zhTw
}
