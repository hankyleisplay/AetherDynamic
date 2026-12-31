package com.aether.dynamic.island

import android.app.Notification
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.res.Configuration
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.aether.dynamic.MainActivity
import com.aether.dynamic.ui.AetherDynamicTheme
import com.aether.dynamic.util.Format
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 頂部膠囊懸浮窗前景服務。
 * Compose overlay 需要 Lifecycle / ViewModelStore / SavedState 三個 Owner，
 * 由服務本身實作。
 */
class IslandService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore = ViewModelStore()

    private val savedStateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var tickJob: Job? = null

    private lateinit var windowManager: WindowManager
    private var composeView: ComposeView? = null
    private lateinit var mediaWatcher: MediaWatcher

    /** 每秒更新的時間戳，驅動計時器 / 事件過期重組 */
    private var nowMillis by mutableLongStateOf(System.currentTimeMillis())

    private var lastPlugged: Boolean? = null
    private var timerDoneFiredFor: Long = 0

    private var wasVisible = false
    private var idleHidden = false
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                wasVisible = false
                LiveFeed.clear()
                IslandBus.clearTransient()
                IslandBus.setExpanded(false)
                composeView?.visibility = View.INVISIBLE
            } else {
                refreshVisibility()
            }
        }
    }

    private fun refreshVisibility() {
        val locked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false
        val interactive = getSystemService(PowerManager::class.java)?.isInteractive == true
        val visible = !locked && interactive
        if (visible && !wasVisible) LiveFeed.restore?.invoke()
        wasVisible = visible
        if (!visible) {
            LiveFeed.clear()
            IslandBus.clearTransient()
            IslandBus.setExpanded(false)
        }
        composeView?.visibility = if (visible) View.VISIBLE else View.INVISIBLE
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handleBatteryIntent(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        IslandBus.updateSettings(Prefs.load(this))
        mediaWatcher = MediaWatcher(this)
        windowManager = getSystemService(WindowManager::class.java)

        startForegroundWithNotification()
        registerBatteryReceiver()
        showOverlay()
        registerReceiver(screenReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        })
        refreshVisibility()
        startTicker()

        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        IslandBus.setServiceRunning(true)
        LiveFeed.restore?.invoke()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 設定可能在服務啟動前被改過，重新載入並套用位置
        IslandBus.updateSettings(Prefs.load(this))
        applyWindowLayout()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyWindowLayout()
    }

    override fun onDestroy() {
        IslandBus.setServiceRunning(false)
        LiveFeed.clear()
        IslandBus.setExpanded(false)
        IslandBus.clearTransient()
        IslandBus.setMedia(null)
        runCatching { unregisterReceiver(screenReceiver) }
        tickJob?.cancel()
        scope.cancel()
        try {
            unregisterReceiver(batteryReceiver)
        } catch (e: Exception) {
            // 未註冊時忽略
        }
        composeView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (e: Exception) {
                // 已移除時忽略
            }
        }
        composeView = null
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
        super.onDestroy()
    }

    // ---------- 前景服務通知 ----------

    private fun startForegroundWithNotification() {
        val channelId = "aether_dynamic_island"
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                channelId,
                "動態島膠囊",
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = "Aether Dynamic 膠囊常駐通知" }
        )

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Aether Dynamic 動態島運作中")
            .setContentText("點此開啟設定")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    // ---------- 懸浮窗 ----------

    private fun showOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            // 沒有懸浮窗權限就不要硬掛，設定頁會引導授權
            stopSelf()
            return
        }
        val view = ComposeView(this).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setViewTreeLifecycleOwner(this@IslandService)
            setViewTreeViewModelStoreOwner(this@IslandService)
            setViewTreeSavedStateRegistryOwner(this@IslandService)
            setContent {
                AetherDynamicTheme {
                    val settings by IslandBus.settings.collectAsState()
                    val media by IslandBus.media.collectAsState()
                    val transient by IslandBus.transient.collectAsState()
                    val timer by IslandBus.timer.collectAsState()
                    val battery by IslandBus.batteryPercent.collectAsState()
                    val expanded by IslandBus.expanded.collectAsState()
                    val now = nowMillis

                    val unseen by LiveFeed.unseen.collectAsState()
                    LaunchedEffect(expanded, unseen) {
                        if (expanded) LiveFeed.unseen.value = emptySet()
                    }
                    val notices by LiveFeed.items.collectAsState()
                    val pinned by LiveFeed.pinned.collectAsState()
                    val chosen by LiveFeed.chosen.collectAsState()
                    val activities = buildList<Pair<String, CapsuleMode>> {
                        if (settings.timerEnabled && timer.endAtMillis > now)
                            add("timer" to CapsuleMode.Timer(timer.endAtMillis - now, timer.totalMs))
                        if (settings.notificationsEnabled) notices.filter {
                            (it.ongoing && settings.live || it.key in pinned) && it.pkg !in settings.blocked
                        }.forEach { add(it.key to CapsuleMode.Transient(it)) }
                        media?.takeIf { settings.musicEnabled && it.packageName !in settings.blocked }
                            ?.let { add("music" to CapsuleMode.Music(it)) }
                    }
                    val selected = activities.firstOrNull { it.first == chosen } ?: activities.firstOrNull()
                    val alert = when {
                        transient == null || (!expanded && now >= transient!!.expiresAtMillis) -> CapsuleMode.Idle
                        transient is TransientEvent.Notification && !settings.notificationsEnabled -> CapsuleMode.Idle
                        transient is TransientEvent.Charging && !settings.chargingEnabled -> CapsuleMode.Idle
                        transient is TransientEvent.TimerDone && !settings.timerEnabled -> CapsuleMode.Idle
                        else -> CapsuleMode.Transient(transient!!)
                    }
                    val mode = if (alert != CapsuleMode.Idle) alert else selected?.second ?: CapsuleMode.Idle
                    val other = if (alert != CapsuleMode.Idle) selected else
                        activities.getOrNull((activities.indexOfFirst { it.first == selected?.first } + 1) % activities.size.coerceAtLeast(1))
                            ?.takeIf { activities.size > 1 }
                    val showLed = settings.led && unseen.isNotEmpty()
                    LaunchedEffect(mode == CapsuleMode.Idle, settings.always, expanded, showLed) {
                        idleHidden = mode == CapsuleMode.Idle && !settings.always && !expanded && !showLed
                        applyWindowLayout()
                    }
                    if (mode == CapsuleMode.Idle && !settings.always && !expanded && !showLed) return@AetherDynamicTheme
                    Box(
                        modifier = Modifier,
                        contentAlignment = when (settings.alignment) {
                            0 -> Alignment.TopStart
                            2 -> Alignment.TopEnd
                            else -> Alignment.TopCenter
                        },
                    ) {
                    IslandCapsule(
                        mode = mode,
                        accentIndex = settings.accent,
                        led = showLed,
                        tapOpen = settings.tapOpen,
                        onSeek = { mediaWatcher.seek(it) },
                        secondary = other?.second,
                        onSwitch = {
                            IslandBus.clearTransient()
                            LiveFeed.chosen.value = other?.first
                        },
                        deck = {
                            if (mode is CapsuleMode.Music && mode.media.custom.isNotEmpty()) {
                                MediaActions(mode.media) { mediaWatcher.customAction(mode.media.packageName, it) }
                            }
                            ActivityDeck(settings, activities, notices, mode)
                        },
                        expanded = expanded,
                        scale = settings.scale,
                        batteryPercent = battery,
                        onToggleExpand = { IslandBus.toggleExpanded() },
                        onNotificationClick = { event ->
                            try {
                                event.contentIntent?.send()
                                LiveFeed.unseen.value -= event.key
                                IslandBus.setExpanded(false)
                            } catch (e: Exception) {
                                // 來源 App 已不存在時忽略
                            }
                            IslandBus.clearTransient()
                        },
                        onPlayPause = { mediaWatcher.playPause() },
                        onNext = { mediaWatcher.next() },
                        onPrevious = { mediaWatcher.previous() },
                        onCancelTimer = {
                            IslandBus.setTimer(TimerState())
                            IslandBus.setExpanded(false)
                        },
                    )
                    }
                }
            }
        }
        composeView = view
        view.visibility = View.INVISIBLE
        try {
            windowManager.addView(view, buildLayoutParams(IslandBus.settings.value))
        } catch (e: SecurityException) {
            composeView = null
            stopSelf()
        } catch (e: WindowManager.BadTokenException) {
            composeView = null
            stopSelf()
        }
    }

    private fun buildLayoutParams(settings: IslandSettings): WindowManager.LayoutParams {
        val density = resources.displayMetrics.density
        val gravity = when (settings.alignment) {
            0 -> Gravity.TOP or Gravity.START
            2 -> Gravity.TOP or Gravity.END
            else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        // Wrap the animated surface so transparent margins do not intercept other apps.
        return WindowManager.LayoutParams(
            if (idleHidden) 1 else WindowManager.LayoutParams.WRAP_CONTENT,
            if (idleHidden) 1 else WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_SECURE or
                (if (idleHidden) WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0),
            PixelFormat.TRANSLUCENT,
        ).apply {
            this.gravity = gravity
            x = if (settings.alignment == 1) 0 else (12 * density).toInt()
            y = (settings.topOffsetDp * density).toInt()
        }
    }

    private fun applyWindowLayout() {
        val view = composeView ?: return
        try {
            windowManager.updateViewLayout(view, buildLayoutParams(IslandBus.settings.value))
        } catch (e: Exception) {
            // 視窗尚未掛上時忽略
        }
    }

    // ---------- 每秒滴答：媒體輪詢、計時器、事件過期 ----------

    private fun startTicker() {
        tickJob = scope.launch {
            while (isActive) {
                nowMillis = System.currentTimeMillis()
                if (!Settings.canDrawOverlays(this@IslandService)) {
                    stopSelf()
                    break
                }
                refreshVisibility()
                val settings = IslandBus.settings.value

                if (settings.musicEnabled && wasVisible) {
                    mediaWatcher.poll()
                } else if (IslandBus.media.value != null) {
                    IslandBus.setMedia(null)
                }

                // 短暫事件過期自動收回
                val transient = IslandBus.transient.value
                if (transient != null && nowMillis >= transient.expiresAtMillis && !IslandBus.expanded.value) {
                    IslandBus.clearTransient()
                }

                // 計時器結束：彈出「時間到」+ 震動
                val timer = IslandBus.timer.value
                if (timer.endAtMillis in 1..nowMillis &&
                    timerDoneFiredFor != timer.endAtMillis
                ) {
                    timerDoneFiredFor = timer.endAtMillis
                    IslandBus.setTimer(TimerState())
                    IslandBus.postTransient(
                        TransientEvent.TimerDone(nowMillis + 6_000)
                    )
                    vibrate()
                }

                delay(1_000)
            }
        }
    }

    private fun vibrate() {
        try {
            val vibrator: Vibrator? =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Vibrator::class.java)
                }
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 200, 100, 200), -1)
            )
        } catch (e: Exception) {
            // 無震動馬達時忽略
        }
    }

    // ---------- 充電狀態 ----------

    private fun registerBatteryReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        registerReceiver(batteryReceiver, filter)
    }

    private fun handleBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scaleLevel = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scaleLevel > 0) level * 100 / scaleLevel else -1
        val oldPercent = IslandBus.batteryPercent.value
        if (percent >= 0) IslandBus.setBatteryPercent(percent)

        val pluggedStatus = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        if (pluggedStatus < 0) return
        val plugged = pluggedStatus != 0

        val previous = lastPlugged
        lastPlugged = plugged
        // 只有插拔狀態真的改變（且不是第一次收到）才彈膠囊
        val alert = when {
            previous == null -> null
            !plugged && oldPercent > 15 && percent in 0..15 -> "電量偏低"
            plugged && oldPercent in 0..99 && percent == 100 -> "已充飽"
            else -> null
        }
        if ((ChargingTransition.changed(previous, plugged) || alert != null) &&
            IslandBus.settings.value.chargingEnabled && percent >= 0 &&
            getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false
        ) {
            IslandBus.postTransient(
                TransientEvent.Charging(
                    percent = percent,
                    plugged = plugged,
                    alert = alert,
                    expiresAtMillis = System.currentTimeMillis() + 4_000,
                )
            )
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001

        /** 使用者已啟用且有懸浮窗權限時啟動服務 */
        fun startIfEnabled(context: Context): Boolean {
            val settings = Prefs.load(context)
            if (!settings.enabled || !Settings.canDrawOverlays(context)) return false
            return runCatching {
                context.startForegroundService(Intent(context, IslandService::class.java)) != null
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, IslandService::class.java))
        }
    }
}
