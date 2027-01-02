package com.aether.dynamic.island

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** 膠囊視覺主題風格 */
enum class IslandThemeStyle(val label: String, val description: String) {
    OBSIDIAN_OLED("極致純黑 OLED", "純黑液態膠囊與極細鏡面光邊"),
    DYNAMIC_GLOW("動態彩光", "依封面與 App 主色呼吸發光"),
    AETHER_GLASS("Aether 玻璃", "深藍青半透明玻璃與冷光邊框"),
}

/** 展開 / 收合動畫物理曲線 */
enum class AnimationStyle(val label: String) {
    FLUID_SPRING("流體彈簧"),
    ELASTIC_JELLY("流體果凍"),
    SNAPPY("俐落"),
}

/** 待機顯示模式 */
enum class PersistenceMode(val label: String) {
    ALWAYS_SHOW_PILL("常駐動態膠囊"),
    AUTO_HIDE_IDLE("僅有活動時顯示"),
}

/** 常駐待機膠囊樣式 */
enum class IdleStyle(val label: String) {
    MINIMAL_PILL("極簡指示燈"),
    CLOCK_BATTERY("時間與電量"),
    SHORTCUTS_DOT("純黑極簡"),
}

/** 動態活動分類（決定優先順序與視覺樣式） */
enum class ActivityKind {
    CALL,
    TIMER,
    NAVIGATION,
    RECORDING,
    DOWNLOAD,
    MEDIA,
    NOTIFICATION,
    LIVE_ONGOING,
    SYSTEM_EVENT,
}

/** 系統鈴聲模式 */
enum class RingerModeType {
    SILENT,
    VIBRATE,
    NORMAL,
}

/** 應用程式語言偏好 */
enum class AppLanguage {
    SYSTEM,
    ZH_TW,
    EN,
}

/** 應用程式主題模式 */
enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT,
}

/** 遊戲模式觸發時的動態島行為 */
enum class GameModeAction {
    HIDE,
    MINIMAL_COMPACT,
}

/** 使用者設定（SharedPreferences 持久化，服務與設定頁共用） */
@Immutable
data class IslandSettings(
    // 核心與即時動態開關
    val enabled: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val renderQualityMode: RenderQualityMode = RenderQualityMode.AUTO,
    val musicEnabled: Boolean = true,
    val chargingEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val timerEnabled: Boolean = true,
    val ongoingLiveActivitiesEnabled: Boolean = true,
    val callLiveEnabled: Boolean = true,
    val navigationLiveEnabled: Boolean = true,
    val downloadLiveEnabled: Boolean = true,
    val bluetoothEventsEnabled: Boolean = true,
    val ringerEventsEnabled: Boolean = true,

    // 全 App 喚醒與清單
    val allAppsEnabled: Boolean = true,
    val allowedPackages: Set<String> = emptySet(),
    val blockedPackages: Set<String> = emptySet(),
    val favoritePackages: List<String> = emptyList(),

    // 遊戲模式
    val gameModeEnabled: Boolean = false,
    val gameModeAction: GameModeAction = GameModeAction.HIDE,
    val gamePackages: Set<String> = emptySet(),

    // 持久顯示與互動行為
    val persistenceMode: PersistenceMode = PersistenceMode.ALWAYS_SHOW_PILL,
    val idleStyle: IdleStyle = IdleStyle.MINIMAL_PILL,
    val keepNotificationsPersistent: Boolean = true,
    val twoPopupsEnabled: Boolean = true,
    val autoExpandNotifications: Boolean = true,
    val autoExpandSeconds: Int = 4,
    val notificationDurationSec: Int = 6,
    val autoCollapseSeconds: Int = 8,
    val tapToExpand: Boolean = true,
    val tapNotificationOpensApp: Boolean = true,
    val swipeToDismiss: Boolean = true,
    val syncClearSystemNotification: Boolean = true,
    val touchOutsideToCollapse: Boolean = true,
    val showOnLockscreen: Boolean = true,
    val redactOnLockscreen: Boolean = false,
    val hideInLandscape: Boolean = false,
    val hapticFeedback: Boolean = true,

    // 外觀、特效與尺寸
    val themeStyle: IslandThemeStyle = IslandThemeStyle.OBSIDIAN_OLED,
    val animationStyle: AnimationStyle = AnimationStyle.FLUID_SPRING,
    /** 膠囊大小倍率 0.85..1.25 */
    val scale: Float = 1.0f,
    /** 收合膠囊基準高度 dp */
    val pillHeightDp: Int = 36,
    /** 距螢幕頂端距離 dp */
    val topOffsetDp: Int = 10,
    /** 水平偏移 dp（正值向右） */
    val horizontalOffsetDp: Int = 0,
    /** 對齊：0 左 / 1 中 / 2 右 */
    val alignment: Int = 1,
    val edgeGlowEnabled: Boolean = true,
    val multicolorVisualizer: Boolean = true,
    val rotatingArtwork: Boolean = false,
    val albumArtBlurBg: Boolean = true,
    val fillStatusBarGap: Boolean = true,
    val hasManualPosition: Boolean = false,
)

object Prefs {
    private const val NAME = "aether_dynamic_prefs"

    private const val KEY_PREF_SCHEMA_VERSION = "prefSchemaVersion"

    fun load(context: Context): IslandSettings {
        val p = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        val storedSchema = p.getInt(KEY_PREF_SCHEMA_VERSION, 1)
        val migratedHideInLandscape = OverlayRotationCoordinator.migrateHideInLandscape(
            storedSchemaVersion = storedSchema,
            storedHideInLandscape = p.getBoolean("hideInLandscape", false),
        )
        if (storedSchema < OverlayRotationCoordinator.PREF_SCHEMA_VERSION_LANDSCAPE_OPT_IN) {
            p.edit {
                putInt(KEY_PREF_SCHEMA_VERSION, OverlayRotationCoordinator.PREF_SCHEMA_VERSION_LANDSCAPE_OPT_IN)
                putBoolean("hideInLandscape", migratedHideInLandscape)
            }
        }
        val rawTheme = p.getString("themeStyle", IslandThemeStyle.OBSIDIAN_OLED.name)
        val rawAnim = p.getString("animationStyle", AnimationStyle.FLUID_SPRING.name)
        val migratedTheme = if (rawTheme == "APPLE_OLED") IslandThemeStyle.OBSIDIAN_OLED.name else rawTheme
        val migratedAnim = if (rawAnim == "IOS_SPRING") AnimationStyle.FLUID_SPRING.name else rawAnim
        val persistName = p.getString("persistenceMode", PersistenceMode.ALWAYS_SHOW_PILL.name)
        val idleName = p.getString("idleStyle", IdleStyle.MINIMAL_PILL.name)
        val langName = p.getString("appLanguage", AppLanguage.SYSTEM.name)
        val appThemeName = p.getString("appThemeMode", AppThemeMode.SYSTEM.name)
        val renderQualityName = p.getString("renderQualityMode", RenderQualityMode.AUTO.name)
        val gameActionName = p.getString("gameModeAction", GameModeAction.HIDE.name)
        val favoritesRaw = p.getString("favoritePackages", "").orEmpty()
        val favorites = favoritesRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return IslandSettings(
            enabled = p.getBoolean("enabled", false),
            language = enumValueOrDefault(langName, AppLanguage.SYSTEM),
            appThemeMode = enumValueOrDefault(appThemeName, AppThemeMode.SYSTEM),
            renderQualityMode = enumValueOrDefault(renderQualityName, RenderQualityMode.AUTO),
            musicEnabled = p.getBoolean("music", true),
            chargingEnabled = p.getBoolean("charging", true),
            notificationsEnabled = p.getBoolean("notifications", true),
            timerEnabled = p.getBoolean("timer", true),
            ongoingLiveActivitiesEnabled = p.getBoolean("ongoingLive", true),
            callLiveEnabled = p.getBoolean("callLive", true),
            navigationLiveEnabled = p.getBoolean("navigationLive", true),
            downloadLiveEnabled = p.getBoolean("downloadLive", true),
            bluetoothEventsEnabled = p.getBoolean("bluetoothEvents", true),
            ringerEventsEnabled = p.getBoolean("ringerEvents", true),
            allAppsEnabled = p.getBoolean("allAppsEnabled", true),
            allowedPackages = p.getStringSet("allowedPackages", emptySet())?.toSet() ?: emptySet(),
            blockedPackages = p.getStringSet("blockedPackages", emptySet())?.toSet() ?: emptySet(),
            favoritePackages = favorites,
            gameModeEnabled = p.getBoolean("gameModeEnabled", false),
            gameModeAction = enumValueOrDefault(gameActionName, GameModeAction.HIDE),
            gamePackages = p.getStringSet("gamePackages", emptySet())?.toSet() ?: emptySet(),
            persistenceMode = enumValueOrDefault(persistName, PersistenceMode.ALWAYS_SHOW_PILL),
            idleStyle = enumValueOrDefault(idleName, IdleStyle.MINIMAL_PILL),
            keepNotificationsPersistent = p.getBoolean("keepNotificationsPersistent", true),
            twoPopupsEnabled = p.getBoolean("twoPopupsEnabled", true),
            autoExpandNotifications = p.getBoolean("autoExpandNotifications", true),
            autoExpandSeconds = p.getInt("autoExpandSeconds", 4).coerceIn(2, 12),
            notificationDurationSec = p.getInt("notificationDurationSec", 6).coerceIn(3, 30),
            autoCollapseSeconds = p.getInt("autoCollapseSeconds", 8).coerceIn(0, 30),
            tapToExpand = p.getBoolean("tapToExpand", true),
            tapNotificationOpensApp = p.getBoolean("tapNotificationOpensApp", true),
            swipeToDismiss = p.getBoolean("swipeToDismiss", true),
            syncClearSystemNotification = p.getBoolean("syncClearSystemNotification", true),
            touchOutsideToCollapse = p.getBoolean("touchOutsideToCollapse", true),
            showOnLockscreen = p.getBoolean("showOnLockscreen", true),
            redactOnLockscreen = p.getBoolean("redactOnLockscreen", false),
            hideInLandscape = migratedHideInLandscape,
            hapticFeedback = p.getBoolean("hapticFeedback", true),
            themeStyle = enumValueOrDefault(migratedTheme, IslandThemeStyle.OBSIDIAN_OLED),
            animationStyle = enumValueOrDefault(migratedAnim, AnimationStyle.FLUID_SPRING),
            scale = p.getFloat("scale", 1.0f).coerceIn(0.8f, 1.3f),
            pillHeightDp = p.getInt("pillHeightDp", 36).coerceIn(28, 48),
            topOffsetDp = p.getInt("topOffsetDp", 10).coerceIn(0, 96),
            horizontalOffsetDp = p.getInt("horizontalOffsetDp", 0).coerceIn(-120, 120),
            alignment = p.getInt("alignment", 1).coerceIn(0, 2),
            edgeGlowEnabled = p.getBoolean("edgeGlowEnabled", true),
            multicolorVisualizer = p.getBoolean("multicolorVisualizer", true),
            rotatingArtwork = p.getBoolean("rotatingArtwork", false),
            albumArtBlurBg = p.getBoolean("albumArtBlurBg", true),
            fillStatusBarGap = p.getBoolean("fillStatusBarGap", true),
            hasManualPosition = p.getBoolean("hasManualPosition", false),
        )
    }

    fun save(context: Context, s: IslandSettings) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit {
            putInt(KEY_PREF_SCHEMA_VERSION, OverlayRotationCoordinator.PREF_SCHEMA_VERSION_LANDSCAPE_OPT_IN)
            putBoolean("enabled", s.enabled)
            putString("appLanguage", s.language.name)
            putString("appThemeMode", s.appThemeMode.name)
            putString("renderQualityMode", s.renderQualityMode.name)
            putBoolean("music", s.musicEnabled)
            putBoolean("charging", s.chargingEnabled)
            putBoolean("notifications", s.notificationsEnabled)
            putBoolean("timer", s.timerEnabled)
            putBoolean("ongoingLive", s.ongoingLiveActivitiesEnabled)
            putBoolean("callLive", s.callLiveEnabled)
            putBoolean("navigationLive", s.navigationLiveEnabled)
            putBoolean("downloadLive", s.downloadLiveEnabled)
            putBoolean("bluetoothEvents", s.bluetoothEventsEnabled)
            putBoolean("ringerEvents", s.ringerEventsEnabled)
            putBoolean("allAppsEnabled", s.allAppsEnabled)
            putStringSet("allowedPackages", s.allowedPackages.toSet())
            putStringSet("blockedPackages", s.blockedPackages.toSet())
            putString("favoritePackages", s.favoritePackages.distinct().joinToString(","))
            putBoolean("gameModeEnabled", s.gameModeEnabled)
            putString("gameModeAction", s.gameModeAction.name)
            putStringSet("gamePackages", s.gamePackages.toSet())
            putString("persistenceMode", s.persistenceMode.name)
            putString("idleStyle", s.idleStyle.name)
            putBoolean("keepNotificationsPersistent", s.keepNotificationsPersistent)
            putBoolean("twoPopupsEnabled", s.twoPopupsEnabled)
            putBoolean("autoExpandNotifications", s.autoExpandNotifications)
            putInt("autoExpandSeconds", s.autoExpandSeconds)
            putInt("notificationDurationSec", s.notificationDurationSec)
            putInt("autoCollapseSeconds", s.autoCollapseSeconds)
            putBoolean("tapToExpand", s.tapToExpand)
            putBoolean("tapNotificationOpensApp", s.tapNotificationOpensApp)
            putBoolean("swipeToDismiss", s.swipeToDismiss)
            putBoolean("syncClearSystemNotification", s.syncClearSystemNotification)
            putBoolean("touchOutsideToCollapse", s.touchOutsideToCollapse)
            putBoolean("showOnLockscreen", s.showOnLockscreen)
            putBoolean("redactOnLockscreen", s.redactOnLockscreen)
            putBoolean("hideInLandscape", s.hideInLandscape)
            putBoolean("hapticFeedback", s.hapticFeedback)
            putString("themeStyle", s.themeStyle.name)
            putString("animationStyle", s.animationStyle.name)
            putFloat("scale", s.scale)
            putInt("pillHeightDp", s.pillHeightDp)
            putInt("topOffsetDp", s.topOffsetDp)
            putInt("horizontalOffsetDp", s.horizontalOffsetDp)
            putInt("alignment", s.alignment)
            putBoolean("edgeGlowEnabled", s.edgeGlowEnabled)
            putBoolean("multicolorVisualizer", s.multicolorVisualizer)
            putBoolean("rotatingArtwork", s.rotatingArtwork)
            putBoolean("albumArtBlurBg", s.albumArtBlurBg)
            putBoolean("fillStatusBarGap", s.fillStatusBarGap)
            putBoolean("hasManualPosition", s.hasManualPosition)
        }
        IslandBus.updateSettings(s)
    }

    fun saveDeviceMetrics(context: Context, profile: DeviceCutoutProfile) {
        val prefs = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putInt("detectedStatusBarDp", profile.statusBarHeightDp.coerceAtLeast(0))
            putInt("detectedCutoutBottomDp", profile.cutoutBottomDp.coerceAtLeast(0))
            putInt("detectedCutoutWidthDp", profile.cutoutWidthDp.coerceAtLeast(0))
            putString("detectedCutoutPosition", profile.cutoutPosition.name)
        }
    }

    fun restoreDeviceMetrics(context: Context) {
        val p = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        val statusBar = p.getInt("detectedStatusBarDp", 0)
        val cutoutBottom = p.getInt("detectedCutoutBottomDp", 0)
        val cutoutWidth = p.getInt("detectedCutoutWidthDp", 0)
        val posName = p.getString("detectedCutoutPosition", null)
        val pos = enumValueOrDefault(posName, CutoutPosition.BEZEL_NO_CUTOUT)
        if (statusBar > 0 && IslandBus.statusBarHeightDp.value == 0) {
            IslandBus.setStatusBarHeightDp(statusBar)
        }
        if (IslandBus.cutoutBottomDp.value == 0 && (cutoutBottom > 0 || cutoutWidth > 0)) {
            IslandBus.setCutoutBottomDp(cutoutBottom)
            IslandBus.setCutoutWidthDp(cutoutWidth)
            IslandBus.setCutoutPosition(pos)
        }
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}

/** Active audio output device category for the music player pill */
enum class AudioOutputType {
    PHONE,
    BLUETOOTH,
    WIRED,
    USB,
    SPEAKER_CAST,
}

/** Semantic category for PlaybackState.CustomAction buttons */
enum class MediaCustomActionKind {
    SHUFFLE,
    FAVORITE,
    REPEAT,
    OTHER,
}

/** Custom action exposed by a MediaSession (e.g., Shuffle, Favorite, Repeat) */
@Stable
data class MediaCustomActionItem(
    val action: String,
    val name: String,
    val icon: Bitmap? = null,
    val kind: MediaCustomActionKind = MediaCustomActionKind.OTHER,
    val isActive: Boolean = false,
    val rawAction: android.media.session.PlaybackState.CustomAction? = null,
    val iconResId: Int = 0,
    val iconIsColorized: Boolean = false,
)

/** 播放中媒體狀態（由 MediaWatcher 更新） */
@Stable
data class MediaState(
    val packageName: String = "",
    val appLabel: String = "",
    val title: String = "",
    val artist: String = "",
    val art: Bitmap? = null,
    val appIcon: Bitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val accentColor: Int = 0xFF22D3EE.toInt(),
    val customActions: List<MediaCustomActionItem> = emptyList(),
    val supportsRating: Boolean = false,
    val isLiked: Boolean = false,
    val outputDeviceName: String = "",
    val outputDeviceType: AudioOutputType = AudioOutputType.PHONE,
    val lastUpdatedElapsedMs: Long = 0L,
)

/** 通知快捷動作按鈕（支援 Direct Reply） */
@Stable
data class NotificationActionItem(
    val index: Int,
    val title: String,
    val pendingIntent: PendingIntent?,
    val remoteInputKey: String? = null,
    val remoteInputLabel: String? = null,
    val hasRemoteInput: Boolean = false,
    val rawAction: Notification.Action? = null,
)

/** 通知與持續性 Live Activity 模型（所有圖示皆為縮小後的 Bitmap，避免 Drawable 卡頓） */
@Stable
data class NotificationActivity(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val kind: ActivityKind,
    val title: String,
    val text: String,
    val subText: String = "",
    val appIcon: Bitmap? = null,
    val largeIcon: Bitmap? = null,
    val bigPicture: Bitmap? = null,
    val accentColor: Int = 0xFF0A84FF.toInt(),
    val contentIntent: PendingIntent? = null,
    val actions: List<NotificationActionItem> = emptyList(),
    val isOngoing: Boolean = false,
    val usesChronometer: Boolean = false,
    val chronometerCountDown: Boolean = false,
    val baseTimeMillis: Long = 0L,
    val progress: Int = 0,
    val progressMax: Int = 0,
    val progressIndeterminate: Boolean = false,
    val postedAtMillis: Long = 0L,
    val expiresAtMillis: Long = Long.MAX_VALUE,
    val autoExpandUntilMillis: Long = 0L,
    val isPaused: Boolean = false,
    val pausedDurationMs: Long = 0L,
    val displayTimeFallback: String = "",
)

/** 系統短暫事件（充電 / 藍牙音訊 / 靜音響鈴 / 計時結束） */
sealed interface SystemEvent {
    val expiresAtMillis: Long

    data class Charging(
        val percent: Int,
        val plugged: Boolean,
        val label: String = if (plugged) "充電中" else "已拔除充電",
        val accentArgb: Int = if (plugged) 0xFF30D158.toInt() else 0xFFA5B8C9.toInt(),
        override val expiresAtMillis: Long,
    ) : SystemEvent

    data class BluetoothAudio(
        val deviceName: String,
        val connected: Boolean,
        val batteryPercent: Int = -1,
        override val expiresAtMillis: Long,
    ) : SystemEvent

    data class RingerMode(
        val mode: RingerModeType,
        override val expiresAtMillis: Long,
    ) : SystemEvent

    data class TimerDone(
        val label: String = "計時器",
        override val expiresAtMillis: Long,
    ) : SystemEvent
}

/** 內建倒數計時器狀態（支援暫停與 +1 分鐘） */
@Immutable
data class TimerState(
    val endAtMillis: Long = 0,
    val totalMs: Long = 0,
    val label: String = "計時器",
    val isPaused: Boolean = false,
    val pausedRemainingMs: Long = 0L,
    val endAtElapsedRealtimeMs: Long = 0L,
) {
    val running: Boolean
        get() = isPaused && pausedRemainingMs > 0L || endAtMillis > System.currentTimeMillis()

    fun remainingAt(nowMillis: Long): Long = when {
        isPaused -> pausedRemainingMs.coerceAtLeast(0L)
        endAtMillis > nowMillis -> (endAtMillis - nowMillis).coerceAtLeast(0L)
        else -> 0L
    }

    fun remainingAt(nowWallMs: Long, nowElapsedMs: Long): Long = when {
        isPaused -> pausedRemainingMs.coerceAtLeast(0L)
        endAtElapsedRealtimeMs > 0L && nowElapsedMs >= 0L ->
            (endAtElapsedRealtimeMs - nowElapsedMs).coerceAtLeast(0L)
        endAtMillis > nowWallMs -> (endAtMillis - nowWallMs).coerceAtLeast(0L)
        else -> 0L
    }
}

/**
 * 全 App 共用的狀態匯流排：服務、無障礙服務、通知監聽器與設定頁都透過這裡溝通，
 * 避免互相持有 Context 參照。
 */
object IslandBus {
    private const val MAX_NOTIFICATIONS = 24

    private val _settings = MutableStateFlow(IslandSettings())
    val settings: StateFlow<IslandSettings> = _settings.asStateFlow()

    private val _serviceRunning = MutableStateFlow(false)
    val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

    private val _accessibilityActive = MutableStateFlow(false)
    val accessibilityActive: StateFlow<Boolean> = _accessibilityActive.asStateFlow()

    private val _media = MutableStateFlow<MediaState?>(null)
    val media: StateFlow<MediaState?> = _media.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationActivity>>(emptyList())
    val notifications: StateFlow<List<NotificationActivity>> = _notifications.asStateFlow()

    private val _systemEvent = MutableStateFlow<SystemEvent?>(null)
    val systemEvent: StateFlow<SystemEvent?> = _systemEvent.asStateFlow()

    private val _timer = MutableStateFlow(TimerState())
    val timer: StateFlow<TimerState> = _timer.asStateFlow()

    private val _batteryPercent = MutableStateFlow(-1)
    val batteryPercent: StateFlow<Int> = _batteryPercent.asStateFlow()

    private val _isCharging = MutableStateFlow(false)
    val isCharging: StateFlow<Boolean> = _isCharging.asStateFlow()

    private val _expanded = MutableStateFlow(false)
    val expanded: StateFlow<Boolean> = _expanded.asStateFlow()

    private val _selectedActivityId = MutableStateFlow<String?>(null)
    val selectedActivityId: StateFlow<String?> = _selectedActivityId.asStateFlow()

    private val _quickReplyKey = MutableStateFlow<String?>(null)
    val quickReplyKey: StateFlow<String?> = _quickReplyKey.asStateFlow()

    private val _isKeyguardLocked = MutableStateFlow(false)
    val isKeyguardLocked: StateFlow<Boolean> = _isKeyguardLocked.asStateFlow()

    private val _isLandscape = MutableStateFlow(false)
    val isLandscape: StateFlow<Boolean> = _isLandscape.asStateFlow()

    private val _displayGeometry = MutableStateFlow(OverlayDisplayGeometry())
    val displayGeometry: StateFlow<OverlayDisplayGeometry> = _displayGeometry.asStateFlow()

    private val _manualCollapsedAutoKey = MutableStateFlow<String?>(null)
    val manualCollapsedAutoKey: StateFlow<String?> = _manualCollapsedAutoKey.asStateFlow()

    private val _isScreenInteractive = MutableStateFlow(true)
    val isScreenInteractive: StateFlow<Boolean> = _isScreenInteractive.asStateFlow()

    private val _statusBarHeightDp = MutableStateFlow(0)
    val statusBarHeightDp: StateFlow<Int> = _statusBarHeightDp.asStateFlow()

    private val _cutoutBottomDp = MutableStateFlow(0)
    val cutoutBottomDp: StateFlow<Int> = _cutoutBottomDp.asStateFlow()

    private val _cutoutWidthDp = MutableStateFlow(0)
    val cutoutWidthDp: StateFlow<Int> = _cutoutWidthDp.asStateFlow()

    private val _cutoutPosition = MutableStateFlow(CutoutPosition.BEZEL_NO_CUTOUT)
    val cutoutPosition: StateFlow<CutoutPosition> = _cutoutPosition.asStateFlow()

    private val _foregroundPackage = MutableStateFlow("")
    val foregroundPackage: StateFlow<String> = _foregroundPackage.asStateFlow()

    private val _foregroundGameActive = MutableStateFlow(false)
    val foregroundGameActive: StateFlow<Boolean> = _foregroundGameActive.asStateFlow()

    private val _manualGameModeActive = MutableStateFlow(false)
    val manualGameModeActive: StateFlow<Boolean> = _manualGameModeActive.asStateFlow()

    private val _powerSaveActive = MutableStateFlow(false)
    val powerSaveActive: StateFlow<Boolean> = _powerSaveActive.asStateFlow()

    private val _displayRefreshRateHz = MutableStateFlow(60f)
    val displayRefreshRateHz: StateFlow<Float> = _displayRefreshRateHz.asStateFlow()

    private val _deadlineEpoch = MutableStateFlow(0L)
    val deadlineEpoch: StateFlow<Long> = _deadlineEpoch.asStateFlow()

    private val _observedPhase = MutableStateFlow(IslandPhase.IDLE)
    val observedPhase: StateFlow<IslandPhase> = _observedPhase.asStateFlow()

    fun bumpDeadlineEpoch() {
        _deadlineEpoch.update { it + 1L }
    }

    fun setObservedPhase(phase: IslandPhase) {
        _observedPhase.value = phase
    }

    fun updateSettings(s: IslandSettings) {
        _settings.value = s
    }

    fun setServiceRunning(running: Boolean) {
        _serviceRunning.value = running
    }

    fun setAccessibilityActive(active: Boolean) {
        _accessibilityActive.value = active
    }

    fun setMedia(state: MediaState?) {
        _media.value = state
    }

    /**
     * Retains ongoing/live notifications ahead of high-volume regular alerts so persistent
     * services (e.g., equalizer, timer, download) are not evicted by incoming chat messages.
     */
    fun trimNotifications(
        items: List<NotificationActivity>,
        maxTotal: Int = MAX_NOTIFICATIONS,
        reservedOngoing: Int = 12,
    ): List<NotificationActivity> {
        if (items.size <= maxTotal) {
            return items.sortedByDescending { it.postedAtMillis }
        }
        val (ongoingAll, regularAll) = items.partition {
            it.isOngoing || it.kind != ActivityKind.NOTIFICATION
        }
        val ongoingSorted = ongoingAll.sortedByDescending { it.postedAtMillis }
        val regularSorted = regularAll.sortedByDescending { it.postedAtMillis }

        val keptOngoing = ongoingSorted.take(reservedOngoing.coerceIn(0, maxTotal))
        val remainingSlots = (maxTotal - keptOngoing.size).coerceAtLeast(0)
        val keptRegular = regularSorted.take(remainingSlots)
        val leftoverSlots = (remainingSlots - keptRegular.size).coerceAtLeast(0)
        val extraOngoing = if (leftoverSlots > 0) {
            ongoingSorted.drop(keptOngoing.size).take(leftoverSlots)
        } else {
            emptyList()
        }
        return (keptOngoing + keptRegular + extraOngoing).sortedByDescending { it.postedAtMillis }
    }

    fun upsertNotification(activity: NotificationActivity) {
        val now = System.currentTimeMillis()
        _notifications.update { current ->
            val existing = current.firstOrNull { it.key == activity.key }
            val stabilized = com.aether.dynamic.notify.TimerClockStabilizer.stabilize(existing, activity, now)
            val filtered = current.filterNot { it.key == activity.key }
            trimNotifications(listOf(stabilized) + filtered)
        }
        // 新通知到達時若原本手動收合過同一 key，允許再次彈出
        if (_manualCollapsedAutoKey.value == activity.key && activity.autoExpandUntilMillis > now) {
            _manualCollapsedAutoKey.value = null
        }
    }

    fun removeNotification(key: String) {
        _notifications.update { list -> list.filterNot { it.key == key } }
        if (_selectedActivityId.value == "notif:$key") {
            _selectedActivityId.value = null
        }
        if (_quickReplyKey.value == key) {
            _quickReplyKey.value = null
        }
    }

    fun replaceAllNotifications(activities: List<NotificationActivity>) {
        val now = System.currentTimeMillis()
        _notifications.update { current ->
            val existingByKey = current.associateBy { it.key }
            val stabilized = activities.map { incoming ->
                com.aether.dynamic.notify.TimerClockStabilizer.stabilize(
                    existingByKey[incoming.key],
                    incoming,
                    now,
                )
            }
            trimNotifications(stabilized)
        }
    }

    fun dismissNotification(key: String) {
        removeNotification(key)
    }

    fun postSystemEvent(event: SystemEvent) {
        _systemEvent.value = event
    }

    fun clearSystemEvent() {
        _systemEvent.value = null
    }

    fun setTimer(state: TimerState) {
        _timer.value = state
    }

    fun pauseOrResumeTimer(
        nowMillis: Long = System.currentTimeMillis(),
        nowElapsedMs: Long = SystemClock.elapsedRealtime(),
    ) {
        val current = _timer.value
        if (!current.running) return
        _timer.value = if (current.isPaused) {
            current.copy(
                endAtMillis = nowMillis + current.pausedRemainingMs,
                endAtElapsedRealtimeMs = nowElapsedMs + current.pausedRemainingMs,
                isPaused = false,
                pausedRemainingMs = 0L,
            )
        } else {
            val left = current.remainingAt(nowMillis, nowElapsedMs).coerceAtLeast(1_000L)
            current.copy(
                endAtMillis = 0L,
                endAtElapsedRealtimeMs = 0L,
                isPaused = true,
                pausedRemainingMs = left,
            )
        }
    }

    fun addOneMinuteToTimer(
        nowMillis: Long = System.currentTimeMillis(),
        nowElapsedMs: Long = SystemClock.elapsedRealtime(),
    ) {
        val current = _timer.value
        if (!current.running) return
        val extra = 60_000L
        _timer.value = if (current.isPaused) {
            current.copy(
                pausedRemainingMs = current.pausedRemainingMs + extra,
                totalMs = current.totalMs + extra,
            )
        } else {
            val newEndWall = maxOf(current.endAtMillis, nowMillis) + extra
            val newEndElapsed = if (current.endAtElapsedRealtimeMs > 0L) {
                maxOf(current.endAtElapsedRealtimeMs, nowElapsedMs) + extra
            } else {
                nowElapsedMs + (newEndWall - nowMillis).coerceAtLeast(extra)
            }
            current.copy(
                endAtMillis = newEndWall,
                endAtElapsedRealtimeMs = newEndElapsed,
                totalMs = current.totalMs + extra,
            )
        }
    }

    fun setBatteryPercent(percent: Int) {
        _batteryPercent.value = percent
    }

    fun setCharging(charging: Boolean) {
        _isCharging.value = charging
    }

    fun setExpanded(expanded: Boolean) {
        _expanded.value = expanded
        if (!expanded) {
            _quickReplyKey.value = null
        }
    }

    fun setSelectedActivityId(id: String?) {
        _selectedActivityId.value = id
    }

    fun openQuickReply(notificationKey: String) {
        _quickReplyKey.value = notificationKey
        _expanded.value = true
    }

    fun closeQuickReply() {
        _quickReplyKey.value = null
    }

    fun setKeyguardLocked(locked: Boolean) {
        _isKeyguardLocked.value = locked
    }

    fun setLandscape(landscape: Boolean) {
        _isLandscape.value = landscape
    }

    fun setScreenInteractive(interactive: Boolean) {
        _isScreenInteractive.value = interactive
    }

    fun setStatusBarHeightDp(heightDp: Int) {
        _statusBarHeightDp.value = heightDp.coerceAtLeast(0)
    }

    fun setCutoutBottomDp(bottomDp: Int) {
        _cutoutBottomDp.value = bottomDp.coerceAtLeast(0)
    }

    fun setCutoutWidthDp(widthDp: Int) {
        _cutoutWidthDp.value = widthDp.coerceAtLeast(0)
    }

    fun setCutoutPosition(position: CutoutPosition) {
        _cutoutPosition.value = position
    }

    fun setForegroundPackage(pkg: String) {
        _foregroundPackage.value = pkg
    }

    fun setForegroundGameActive(active: Boolean) {
        _foregroundGameActive.value = active
    }

    fun setManualGameModeActive(active: Boolean) {
        _manualGameModeActive.value = active
    }

    fun setPowerSaveActive(active: Boolean) {
        _powerSaveActive.value = active
    }

    fun setDisplayRefreshRateHz(hz: Float) {
        if (hz.isFinite() && hz >= 30f) {
            _displayRefreshRateHz.value = hz
        }
    }

    fun updateDeviceMetrics(profile: DeviceCutoutProfile, fromActivityWindow: Boolean = false) {
        if (profile.statusBarHeightDp > 0) {
            _statusBarHeightDp.value = profile.statusBarHeightDp
        }
        if (fromActivityWindow || profile.usedHardwareCutout || _cutoutBottomDp.value == 0) {
            _cutoutBottomDp.value = profile.cutoutBottomDp.coerceAtLeast(0)
            _cutoutWidthDp.value = profile.cutoutWidthDp.coerceAtLeast(0)
            _cutoutPosition.value = profile.cutoutPosition
        }
    }

    fun updateDisplayGeometry(geometry: OverlayDisplayGeometry) {
        _displayGeometry.value = geometry
        _isLandscape.value = geometry.isLandscape
        if (geometry.statusBarHeightDp > 0) {
            _statusBarHeightDp.value = geometry.statusBarHeightDp
        }
        _cutoutBottomDp.value = geometry.cutoutBottomDp.coerceAtLeast(0)
        _cutoutWidthDp.value = geometry.cutoutWidthDp.coerceAtLeast(0)
        _cutoutPosition.value = geometry.cutoutPosition
    }

    fun markAutoExpandedCollapsed(key: String?) {
        _manualCollapsedAutoKey.value = key
    }

    fun resetTransientAndSessionState() {
        _expanded.value = false
        _quickReplyKey.value = null
        _systemEvent.value = null
        _manualCollapsedAutoKey.value = null
    }

    fun clearSensitiveOnStop() {
        _expanded.value = false
        _quickReplyKey.value = null
        _systemEvent.value = null
        _notifications.value = emptyList()
        _media.value = null
        _selectedActivityId.value = null
        _manualCollapsedAutoKey.value = null
        _foregroundGameActive.value = false
        _manualGameModeActive.value = false
    }

    private var lastToggleAtMillis: Long = 0

    /** 切換展開/收合，280ms 內重複點擊忽略，避免連點或事件重送造成抖動 */
    fun toggleExpanded() {
        val now = System.currentTimeMillis()
        if (now - lastToggleAtMillis < 280) return
        lastToggleAtMillis = now
        val next = !_expanded.value
        _expanded.value = next
        if (!next) {
            _quickReplyKey.value = null
        }
    }
}
