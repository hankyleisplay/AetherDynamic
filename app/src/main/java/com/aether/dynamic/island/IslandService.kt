package com.aether.dynamic.island

import android.Manifest
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import com.aether.dynamic.MainActivity
import com.aether.dynamic.notify.DynamicNotificationListener
import com.aether.dynamic.ui.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * 動態島主前景服務：
 * - 管理系統廣播（充電/快充/低電量/充飽、藍牙音訊連線與電量、靜音/震動/響鈴切換、鎖屏與螢幕狀態）
 * - 管理 MediaWatcher 即時媒體監控與自適應節流 Ticker
 * - 若未啟用無障礙服務，負責掛載 `TYPE_APPLICATION_OVERLAY` 懸浮窗；
 *   若已啟用 `IslandAccessibilityService`，自動讓出視窗層避免重複顯示。
 * - 嚴格遵守 `settings.enabled` 與 `ACTION_STOP`，停止時立即卸載懸浮層並移除前景通知。
 */
class IslandService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore = ViewModelStore()

    private val savedStateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var settingsJob: Job? = null

    private var overlayController: IslandOverlayController? = null
    private var mediaWatcher: MediaWatcher? = null
    private var receiversRegistered = false
    private var displayListenerRegistered = false

    private val postRotationSettleRunnable = Runnable {
        refreshDeviceMetrics()
        overlayController?.onDisplayOrConfigChanged("service_settle")
        IslandAccessibilityService.notifyDisplayChanged("service_settle")
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) {
                handleDisplayOrConfigChanged("service_display_changed")
            }
        }
    }

    private var lastPlugged: Boolean? = null
    private var lastBatteryPercent: Int = -1
    private var lastRingerMode: Int? = null
    private var timerDoneFiredFor: Long = 0L
    private var expandedSinceElapsedMs: Long = 0L
    private var isScreenInteractive: Boolean = true
    private var lastLanguage: AppLanguage? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    expandedSinceElapsedMs = 0L
                    IslandBus.setScreenInteractive(false)
                    IslandBus.resetTransientAndSessionState()
                    overlayController?.setVisible(false)
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive = true
                    val now = System.currentTimeMillis()
                    _sharedNowMillis.value = now
                    IslandBus.setScreenInteractive(true)
                    refreshPerformanceMetrics()
                    refreshVisibility()
                    mediaWatcher?.refreshNow()
                    DynamicNotificationListener.syncActiveNotifications()
                    IslandBus.bumpDeadlineEpoch()
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    refreshPerformanceMetrics()
                }
            }
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handleBatteryIntent(intent)
        }
    }

    private val ringerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AudioManager.RINGER_MODE_CHANGED_ACTION) {
                handleRingerChange(intent)
            }
        }
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handleBluetoothEvent(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        serviceInstanceRef = WeakReference(this)
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        val initialSettings = Prefs.load(this)
        IslandBus.updateSettings(initialSettings)
        registerDisplayListenerIfNeeded()
        refreshDeviceMetrics()

        // Android 8+ 要求 startForegroundService 後必須先呼叫 startForeground 才可 stopSelf
        startForegroundWithNotification()
        if (!initialSettings.enabled) {
            IslandAccessibilityService.syncOverlay()
            stopNow()
            return
        }
        ensureActiveRuntime()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            Prefs.save(this, IslandBus.settings.value.copy(enabled = false))
            IslandBus.clearSensitiveOnStop()
            IslandAccessibilityService.syncOverlay()
            stopNow()
            return START_NOT_STICKY
        }

        val latest = Prefs.load(this)
        IslandBus.updateSettings(latest)
        if (!latest.enabled) {
            IslandBus.clearSensitiveOnStop()
            IslandAccessibilityService.syncOverlay()
            stopNow()
            return START_NOT_STICKY
        }

        ensureActiveRuntime()
        overlayController?.updateLayout()
        return START_STICKY
    }

    private fun ensureActiveRuntime() {
        if (mediaWatcher == null) {
            mediaWatcher = MediaWatcher(this)
        }
        startForegroundWithNotification()
        if (!receiversRegistered) {
            registerSystemReceivers()
            receiversRegistered = true
        }
        mediaWatcher?.start()

        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                lifecycleRegistry.currentState = Lifecycle.State.STARTED
            }
            if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                lifecycleRegistry.currentState = Lifecycle.State.RESUMED
            }
        }
        IslandBus.setServiceRunning(true)

        IslandAccessibilityService.syncOverlay()
        syncOverlayOwnership()
        refreshVisibility()
        runCatching { DynamicNotificationListener.syncActiveNotifications() }
        observeSettings()
        startPowerScheduler()
    }

    private fun observeSettings() {
        settingsJob?.cancel()
        settingsJob = scope.launch {
            IslandBus.settings.collect { s ->
                if (!s.enabled) {
                    stopNow()
                } else if (lastLanguage != null && lastLanguage != s.language) {
                    startForegroundWithNotification()
                }
            }
        }
    }

    private fun stopNow() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { stopNow() }
            return
        }
        tickJob?.cancel()
        tickJob = null
        settingsJob?.cancel()
        settingsJob = null
        overlayController?.detach()
        overlayController = null
        IslandBus.setServiceRunning(false)
        IslandBus.clearSensitiveOnStop()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun registerDisplayListenerIfNeeded() {
        if (displayListenerRegistered) return
        val dm = getSystemService(DisplayManager::class.java) ?: return
        runCatching {
            dm.registerDisplayListener(displayListener, mainHandler)
            displayListenerRegistered = true
        }
    }

    private fun unregisterDisplayListener() {
        mainHandler.removeCallbacks(postRotationSettleRunnable)
        if (!displayListenerRegistered) return
        runCatching {
            getSystemService(DisplayManager::class.java)?.unregisterDisplayListener(displayListener)
        }
        displayListenerRegistered = false
    }

    private fun handleDisplayOrConfigChanged(reason: String) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { handleDisplayOrConfigChanged(reason) }
            return
        }
        refreshDeviceMetrics()
        overlayController?.onDisplayOrConfigChanged(reason)
        if (IslandBus.accessibilityActive.value) {
            IslandAccessibilityService.notifyDisplayChanged(reason)
        }
        mainHandler.removeCallbacks(postRotationSettleRunnable)
        mainHandler.postDelayed(postRotationSettleRunnable, 150L)
    }

    private fun refreshDeviceMetrics() {
        runCatching {
            Prefs.restoreDeviceMetrics(this)
            val geometry = IslandOverlayController.readLiveDisplayGeometry(this)
            IslandBus.updateDisplayGeometry(geometry)
        }
        refreshPerformanceMetrics()
    }

    private fun refreshPerformanceMetrics() {
        runCatching {
            IslandBus.setDisplayRefreshRateHz(DevicePerformanceProfile.readRefreshRateHz(this))
            IslandBus.setPowerSaveActive(DevicePerformanceProfile.isPowerSave(this))
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handleDisplayOrConfigChanged("service_config_changed")
    }

    override fun onDestroy() {
        if (serviceInstanceRef?.get() === this) {
            serviceInstanceRef = null
        }
        unregisterDisplayListener()
        IslandBus.setServiceRunning(false)
        if (!IslandBus.settings.value.enabled || !IslandBus.accessibilityActive.value) {
            IslandBus.clearSensitiveOnStop()
        } else {
            IslandBus.resetTransientAndSessionState()
        }
        tickJob?.cancel()
        tickJob = null
        settingsJob?.cancel()
        settingsJob = null
        scope.cancel()
        mediaWatcher?.stop()
        if (receiversRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            runCatching { unregisterReceiver(batteryReceiver) }
            runCatching { unregisterReceiver(ringerReceiver) }
            runCatching { unregisterReceiver(bluetoothReceiver) }
            receiversRegistered = false
        }
        overlayController?.detach()
        overlayController = null
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
        viewModelStore.clear()
        super.onDestroy()
    }

    private fun syncOverlayOwnership() {
        if (!IslandBus.settings.value.enabled) {
            overlayController?.detach()
            overlayController = null
            return
        }
        if (IslandBus.accessibilityActive.value) {
            overlayController?.detach()
            overlayController = null
            return
        }
        if (overlayController != null) return
        if (!Settings.canDrawOverlays(this)) return

        val controller = IslandOverlayController(
            context = this,
            lifecycleOwner = this,
            viewModelStoreOwner = this,
            savedStateRegistryOwner = this,
            windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            nowMillisFlow = _sharedNowMillis.asStateFlow(),
            flashlightFlow = _sharedFlashlightOn.asStateFlow(),
            mediaProvider = { mediaWatcher },
            onToggleFlashlight = { toggleFlashlight(this) },
        )
        if (controller.attach()) {
            overlayController = controller
        }
    }

    private fun refreshVisibility() {
        val locked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        val interactive = getSystemService(PowerManager::class.java)?.isInteractive == true
        isScreenInteractive = interactive
        IslandBus.setScreenInteractive(interactive)
        IslandBus.setKeyguardLocked(locked)

        val settings = IslandBus.settings.value
        val showOverlay = settings.enabled && interactive && (!locked || settings.showOnLockscreen)
        if (!interactive || (locked && !settings.showOnLockscreen)) {
            IslandBus.resetTransientAndSessionState()
        }
        overlayController?.setVisible(showOverlay)
    }

    // ---------- 前景服務通知 ----------

    private fun startForegroundWithNotification() {
        val language = IslandBus.settings.value.language
        lastLanguage = language
        val strings = Strings.of(language)
        val channelId = "aether_dynamic_island"
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(
            NotificationChannel(
                channelId,
                strings.serviceChannelName,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = strings.serviceChannelDesc
                setShowBadge(false)
            }
        )

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, IslandService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(strings.serviceNotifTitle)
            .setContentText(strings.serviceNotifText)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, strings.serviceNotifStopAction, stopIntent)
            .setOngoing(true)
            .setSilent(true)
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

    // ---------- 廣播監聽 ----------

    private fun registerSystemReceivers() {
        runCatching {
            ContextCompat.registerReceiver(
                this,
                screenReceiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_USER_PRESENT)
                    addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
                },
                ContextCompat.RECEIVER_EXPORTED,
            )
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_EXPORTED,
            )
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                ringerReceiver,
                IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION),
                ContextCompat.RECEIVER_EXPORTED,
            )
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                bluetoothReceiver,
                IntentFilter().apply {
                    addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                    addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                    addAction(ACTION_BT_BATTERY_CHANGED)
                },
                ContextCompat.RECEIVER_EXPORTED,
            )
        }
    }

    private fun handleBatteryIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scaleLevel = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scaleLevel > 0) level * 100 / scaleLevel else -1
        if (percent >= 0) IslandBus.setBatteryPercent(percent)

        val pluggedStatus = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        if (pluggedStatus < 0) return
        val plugged = pluggedStatus != 0
        IslandBus.setCharging(plugged)

        val strings = Strings.of(IslandBus.settings.value.language)
        val isWireless = pluggedStatus == BatteryManager.BATTERY_PLUGGED_WIRELESS
        val isAc = pluggedStatus == BatteryManager.BATTERY_PLUGGED_AC
        val chargeLabel = when {
            !plugged -> strings.chargingUnplugged
            isWireless -> strings.chargingWireless
            isAc -> strings.chargingFast
            else -> strings.chargingStandard
        }

        val previousPlugged = lastPlugged
        val prevPercent = lastBatteryPercent
        lastPlugged = plugged
        if (percent >= 0) lastBatteryPercent = percent

        val settings = IslandBus.settings.value
        val allowPost = settings.enabled && settings.chargingEnabled && percent >= 0 &&
            (settings.showOnLockscreen || getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false)

        if (!allowPost) return

        val now = System.currentTimeMillis()
        when {
            ChargingTransition.changed(previousPlugged, plugged) -> {
                IslandBus.postSystemEvent(
                    SystemEvent.Charging(
                        percent = percent,
                        plugged = plugged,
                        label = chargeLabel,
                        accentArgb = if (plugged) 0xFF30D158.toInt() else 0xFFA5B8C9.toInt(),
                        expiresAtMillis = now + 4_200L,
                    )
                )
                if (settings.hapticFeedback && plugged) vibrateShort()
            }
            plugged && prevPercent in 0..99 && percent == 100 -> {
                IslandBus.postSystemEvent(
                    SystemEvent.Charging(
                        percent = 100,
                        plugged = true,
                        label = strings.batteryFull,
                        accentArgb = 0xFF30D158.toInt(),
                        expiresAtMillis = now + 4_500L,
                    )
                )
            }
            !plugged && prevPercent > 15 && percent in 1..15 -> {
                IslandBus.postSystemEvent(
                    SystemEvent.Charging(
                        percent = percent,
                        plugged = false,
                        label = strings.batteryLow,
                        accentArgb = 0xFFFF453A.toInt(),
                        expiresAtMillis = now + 5_000L,
                    )
                )
            }
        }
    }

    private fun handleRingerChange(intent: Intent) {
        val mode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
        if (mode < 0) return
        val prev = lastRingerMode
        lastRingerMode = mode
        // 略過註冊後第一次 sticky 廣播
        if (prev == null || prev == mode) return
        if (!IslandBus.settings.value.enabled || !IslandBus.settings.value.ringerEventsEnabled) return

        val ringerType = when (mode) {
            AudioManager.RINGER_MODE_SILENT -> RingerModeType.SILENT
            AudioManager.RINGER_MODE_VIBRATE -> RingerModeType.VIBRATE
            else -> RingerModeType.NORMAL
        }
        IslandBus.postSystemEvent(
            SystemEvent.RingerMode(
                mode = ringerType,
                expiresAtMillis = System.currentTimeMillis() + 3_000L,
            )
        )
        if (IslandBus.settings.value.hapticFeedback) vibrateShort()
    }

    private fun handleBluetoothEvent(intent: Intent) {
        if (!IslandBus.settings.value.enabled || !IslandBus.settings.value.bluetoothEventsEnabled) return
        val hasBtPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasBtPerm) return

        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        if (device == null) return

        val strings = Strings.of(IslandBus.settings.value.language)
        val name = runCatching { device.name }.getOrNull().orEmpty().ifBlank { strings.btDeviceFallback }
        val battery = when (intent.action) {
            ACTION_BT_BATTERY_CHANGED -> intent.getIntExtra(EXTRA_BT_BATTERY_LEVEL, -1)
            else -> -1
        }
        val connected = intent.action != BluetoothDevice.ACTION_ACL_DISCONNECTED
        IslandBus.postSystemEvent(
            SystemEvent.BluetoothAudio(
                deviceName = name,
                connected = connected,
                batteryPercent = battery,
                expiresAtMillis = System.currentTimeMillis() + 4_500L,
            )
        )
    }

    // ---------- Power Engine 2.0：事件驅動精準截止時間排程 ----------

    private fun startPowerScheduler() {
        tickJob?.cancel()
        tickJob = scope.launch {
            val wakeTriggers = merge(
                IslandBus.settings.map { },
                IslandBus.isScreenInteractive.map { },
                IslandBus.timer.map { },
                IslandBus.systemEvent.map { },
                IslandBus.notifications.map { },
                IslandBus.media.map { },
                IslandBus.expanded.map { },
                IslandBus.quickReplyKey.map { },
                IslandBus.manualCollapsedAutoKey.map { },
                IslandBus.accessibilityActive.map { },
            ).onStart { emit(Unit) }

            wakeTriggers.collectLatest {
                while (isActive) {
                    val settings = IslandBus.settings.value
                    if (!settings.enabled) {
                        stopNow()
                        return@collectLatest
                    }
                    if (!Settings.canDrawOverlays(this@IslandService) &&
                        !IslandBus.accessibilityActive.value &&
                        !IslandAccessibilityService.isEnabled(this@IslandService)
                    ) {
                        stopNow()
                        return@collectLatest
                    }

                    val nowWall = System.currentTimeMillis()
                    val nowElapsed = SystemClock.elapsedRealtime()
                    var deadlineMutated = false

                    // 內建計時器到期（使用單調時鐘；息屏時仍精準觸發鬧鈴與狀態同步）
                    val timer = IslandBus.timer.value
                    if (PowerScheduleCoordinator.isTimerExpired(timer, nowWall, nowElapsed)) {
                        val timerKey = if (timer.endAtElapsedRealtimeMs > 0L) {
                            timer.endAtElapsedRealtimeMs
                        } else {
                            timer.endAtMillis
                        }
                        if (timerKey > 0L && timerDoneFiredFor != timerKey) {
                            timerDoneFiredFor = timerKey
                            val doneLabel = timer.label
                            IslandBus.setTimer(TimerState())
                            IslandBus.postSystemEvent(
                                SystemEvent.TimerDone(
                                    label = doneLabel,
                                    expiresAtMillis = nowWall + 6_500L,
                                ),
                            )
                            vibrateAlarm()
                            deadlineMutated = true
                        }
                    }

                    val interactive = isScreenInteractive && IslandBus.isScreenInteractive.value
                    if (interactive) {
                        if (!settings.musicEnabled && IslandBus.media.value != null) {
                            IslandBus.setMedia(null)
                        }

                        // 清除已過期的系統短暫事件
                        val sys = IslandBus.systemEvent.value
                        if (sys != null && nowWall >= sys.expiresAtMillis) {
                            IslandBus.clearSystemEvent()
                            deadlineMutated = true
                        }

                        // 展開逾時自動收合（使用單調時鐘；Quick Reply 輸入中暫停計時）
                        val isExp = IslandBus.expanded.value
                        if (isExp && IslandBus.quickReplyKey.value == null && settings.autoCollapseSeconds > 0) {
                            if (expandedSinceElapsedMs == 0L) {
                                expandedSinceElapsedMs = nowElapsed
                            } else if (nowElapsed - expandedSinceElapsedMs >= settings.autoCollapseSeconds * 1_000L) {
                                IslandBus.setExpanded(false)
                                expandedSinceElapsedMs = 0L
                                deadlineMutated = true
                            }
                        } else {
                            expandedSinceElapsedMs = 0L
                        }
                    } else {
                        expandedSinceElapsedMs = 0L
                    }

                    if (deadlineMutated) {
                        _sharedNowMillis.value = nowWall
                        IslandBus.bumpDeadlineEpoch()
                    }

                    val decision = PowerScheduleCoordinator.computeNextWake(
                        PowerScheduleInput(
                            isScreenInteractive = interactive,
                            nowWallMs = nowWall,
                            nowElapsedMs = nowElapsed,
                            timer = IslandBus.timer.value,
                            systemEvent = IslandBus.systemEvent.value,
                            notifications = IslandBus.notifications.value,
                            media = IslandBus.media.value,
                            musicEnabled = settings.musicEnabled,
                            expanded = IslandBus.expanded.value,
                            expandedSinceElapsedMs = expandedSinceElapsedMs,
                            quickReplyOpen = IslandBus.quickReplyKey.value != null,
                            autoCollapseSeconds = settings.autoCollapseSeconds,
                            manualCollapsedAutoKey = IslandBus.manualCollapsedAutoKey.value,
                        ),
                    )
                    val delayMs = decision.nextDelayMs ?: return@collectLatest
                    delay(delayMs.coerceAtLeast(16L))

                    if (decision.shouldPollMedia) {
                        if (isScreenInteractive && IslandBus.settings.value.musicEnabled) {
                            mediaWatcher?.poll()
                        }
                    } else {
                        // 截止時間已到達（例如通知到期或自動展開結束），通知訂閱者重算一次
                        _sharedNowMillis.value = System.currentTimeMillis()
                        IslandBus.bumpDeadlineEpoch()
                    }
                }
            }
        }
    }

    private fun vibrateShort() {
        runCatching {
            getVibrator()?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun vibrateAlarm() {
        runCatching {
            getVibrator()?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 220, 100, 220, 100, 260), -1))
        }
    }

    private fun getVibrator(): Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(Vibrator::class.java)
    }

    companion object {
        const val ACTION_STOP = "com.aether.dynamic.action.STOP"

        private const val NOTIFICATION_ID = 1001
        private const val ACTION_BT_BATTERY_CHANGED =
            "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BT_BATTERY_LEVEL =
            "android.bluetooth.device.extra.BATTERY_LEVEL"

        private val _sharedNowMillis = MutableStateFlow(System.currentTimeMillis())
        val sharedNowMillis: StateFlow<Long> = _sharedNowMillis.asStateFlow()

        private val _sharedFlashlightOn = MutableStateFlow(false)
        val sharedFlashlightOn: StateFlow<Boolean> = _sharedFlashlightOn.asStateFlow()

        @Volatile
        private var serviceInstanceRef: WeakReference<IslandService>? = null

        fun activeMediaWatcher(): MediaWatcher? = serviceInstanceRef?.get()?.mediaWatcher

        fun onAccessibilityChanged() {
            val service = serviceInstanceRef?.get() ?: return
            if (Looper.myLooper() == Looper.getMainLooper()) {
                service.syncOverlayOwnership()
            } else {
                service.mainHandler.post { service.syncOverlayOwnership() }
            }
        }

        /** 偵測裝置是否具備可用閃光燈 / 手電筒硬體 */
        fun hasFlashlight(context: Context): Boolean {
            if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
                return false
            }
            return runCatching {
                val cm = context.getSystemService(CameraManager::class.java) ?: return@runCatching true
                cm.cameraIdList.any { id ->
                    cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
            }.getOrDefault(true)
        }

        fun toggleFlashlight(context: Context) {
            runCatching {
                val cm = context.getSystemService(CameraManager::class.java) ?: return
                val cameraId = cm.cameraIdList.firstOrNull { id ->
                    cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                } ?: return
                val next = !_sharedFlashlightOn.value
                cm.setTorchMode(cameraId, next)
                _sharedFlashlightOn.value = next
            }
        }

        /** 使用者已啟用且具備懸浮窗或無障礙權限時啟動服務 */
        fun startIfEnabled(context: Context) {
            val settings = Prefs.load(context)
            if (!settings.enabled) return
            if (!Settings.canDrawOverlays(context) && !IslandAccessibilityService.isEnabled(context)) return
            runCatching {
                context.startForegroundService(Intent(context, IslandService::class.java))
            }
        }

        fun stop(context: Context) {
            serviceInstanceRef?.get()?.stopNow()
            IslandBus.setServiceRunning(false)
            runCatching {
                context.stopService(Intent(context, IslandService::class.java))
            }
        }
    }
}
