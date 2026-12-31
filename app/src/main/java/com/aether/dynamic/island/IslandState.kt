package com.aether.dynamic.island

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 使用者設定（SharedPreferences 持久化，服務與設定頁共用） */
data class IslandSettings(
    val enabled: Boolean = false,
    val musicEnabled: Boolean = true,
    val chargingEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val led: Boolean = true,
    val tapOpen: Boolean = false,
    val live: Boolean = true,
    val always: Boolean = true,
    val privateText: Boolean = false,
    val timeout: Int = 6,
    val blocked: Set<String> = emptySet(),
    val favorites: Set<String> = emptySet(),
    val accent: Int = 0,
    val timerEnabled: Boolean = true,
    /** 膠囊大小倍率 0.85 / 1.0 / 1.15 */
    val scale: Float = 1.0f,
    /** 距螢幕頂端距離 dp */
    val topOffsetDp: Int = 12,
    /** 對齊：0 左 / 1 中 / 2 右 */
    val alignment: Int = 1,
)

object Prefs {
    private const val NAME = "aether_dynamic_prefs"

    fun load(context: Context): IslandSettings {
        val p = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        return IslandSettings(
            enabled = p.getBoolean("enabled", false),
            musicEnabled = p.getBoolean("music", true),
            chargingEnabled = p.getBoolean("charging", true),
            notificationsEnabled = p.getBoolean("notifications", true),
            led = p.getBoolean("led", true),
            tapOpen = p.getBoolean("tapOpen", false),
            live = p.getBoolean("live", true),
            always = p.getBoolean("always", true),
            privateText = p.getBoolean("private", false),
            timeout = p.getInt("timeout", 6),
            accent = p.getInt("accent", 0),
            blocked = p.getStringSet("blocked", null)?.toSet().orEmpty(),
            favorites = p.getStringSet("favorites", null)?.toSet().orEmpty(),
            timerEnabled = p.getBoolean("timer", true),
            scale = p.getFloat("scale", 1.0f),
            topOffsetDp = p.getInt("topOffsetDp", 12),
            alignment = p.getInt("alignment", 1),
        )
    }

    fun save(context: Context, s: IslandSettings) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", s.enabled)
            .putBoolean("music", s.musicEnabled)
            .putBoolean("charging", s.chargingEnabled)
            .putBoolean("notifications", s.notificationsEnabled)
            .putBoolean("led", s.led)
            .putBoolean("tapOpen", s.tapOpen)
            .putBoolean("live", s.live)
            .putBoolean("always", s.always)
            .putBoolean("private", s.privateText)
            .putInt("timeout", s.timeout)
            .putInt("accent", s.accent)
            .putStringSet("blocked", s.blocked)
            .putStringSet("favorites", s.favorites)
            .putBoolean("timer", s.timerEnabled)
            .putFloat("scale", s.scale)
            .putInt("topOffsetDp", s.topOffsetDp)
            .putInt("alignment", s.alignment)
            .apply()
        IslandBus.updateSettings(s)
    }
}

/** 播放中媒體狀態（由 MediaWatcher 更新） */
data class MediaState(
    val packageName: String = "",
    val appLabel: String = "",
    val title: String = "",
    val artist: String = "",
    val art: Bitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val custom: List<android.media.session.PlaybackState.CustomAction> = emptyList(),
    val canSeek: Boolean = true,
)

/** 短暫彈出的膠囊事件（通知 / 充電 / 計時結束） */
sealed interface TransientEvent {
    val expiresAtMillis: Long

    data class Notification(
        val key: String,
        val pkg: String,
        val ongoing: Boolean,
        val percent: Int?,
        val indefinite: Boolean,
        val clock: Long?,
        val countdown: Boolean,
        val actions: List<android.app.Notification.Action>,
        val appLabel: String,
        val title: String,
        val text: String,
        val icon: Drawable?,
        val contentIntent: PendingIntent?,
        override val expiresAtMillis: Long,
    ) : TransientEvent

    data class Charging(
        val percent: Int,
        val plugged: Boolean,
        val alert: String? = null,
        override val expiresAtMillis: Long,
    ) : TransientEvent

    data class TimerDone(
        override val expiresAtMillis: Long,
    ) : TransientEvent
}

/** 計時器狀態 */
data class TimerState(
    val endAtMillis: Long = 0,
    val totalMs: Long = 0,
) {
    val running: Boolean get() = endAtMillis > System.currentTimeMillis()
}

/**
 * 全 App 共用的狀態匯流排：服務、通知監聽器、設定頁都透過這裡溝通，
 * 避免互相持有 Context 參照。
 */
object IslandBus {
    private val _settings = MutableStateFlow(IslandSettings())
    val settings: StateFlow<IslandSettings> = _settings.asStateFlow()

    private val _serviceRunning = MutableStateFlow(false)
    val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

    private val _media = MutableStateFlow<MediaState?>(null)
    val media: StateFlow<MediaState?> = _media.asStateFlow()

    private val _transient = MutableStateFlow<TransientEvent?>(null)
    val transient: StateFlow<TransientEvent?> = _transient.asStateFlow()

    private val _timer = MutableStateFlow(TimerState())
    val timer: StateFlow<TimerState> = _timer.asStateFlow()

    private val _batteryPercent = MutableStateFlow(-1)
    val batteryPercent: StateFlow<Int> = _batteryPercent.asStateFlow()

    private val _expanded = MutableStateFlow(false)
    val expanded: StateFlow<Boolean> = _expanded.asStateFlow()

    fun updateSettings(s: IslandSettings) { _settings.value = s }
    fun setServiceRunning(running: Boolean) { _serviceRunning.value = running }
    fun setMedia(state: MediaState?) { _media.value = state }
    fun postTransient(event: TransientEvent) { _transient.value = event }
    fun clearTransient() { _transient.value = null }
    fun setTimer(state: TimerState) { _timer.value = state }
    fun setBatteryPercent(percent: Int) { _batteryPercent.value = percent }
    fun setExpanded(expanded: Boolean) { _expanded.value = expanded }

    private var lastToggleAtMillis: Long = 0

    /** 切換展開/收合，400ms 內重複點擊忽略，避免連點或事件重送造成抖動 */
    fun toggleExpanded() {
        val now = System.currentTimeMillis()
        if (now - lastToggleAtMillis < 400) return
        lastToggleAtMillis = now
        _expanded.value = !_expanded.value
    }
}
