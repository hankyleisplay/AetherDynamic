package com.aether.dynamic.island

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * 選配無障礙服務：僅用於取得 `TYPE_ACCESSIBILITY_OVERLAY` 視窗層級以支援狀態列上方覆蓋，
 * 以及讀取前景視窗事件之 `packageName` 以支援遊戲模式自動偵測。
 * 嚴格遵守 `settings.enabled` 開關，關閉時立即卸載懸浮視窗。
 * `canRetrieveWindowContent="false"`：絕不讀取任何螢幕文字或執行自動操作，完全本機隱私保護。
 */
class IslandAccessibilityService :
    AccessibilityService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore = ViewModelStore()

    private val savedStateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var settingsJob: Job? = null
    private var overlayController: IslandOverlayController? = null

    private val gameCategoryCache = object : LinkedHashMap<String, Boolean>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > 128
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        refreshDeviceMetrics()
        val loaded = Prefs.load(this)
        IslandBus.updateSettings(loaded)
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.STARTED
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        settingsJob?.cancel()
        settingsJob = scope.launch {
            IslandBus.settings.collect { s ->
                syncOverlayInternal(s)
                val fg = IslandBus.foregroundPackage.value
                if (fg.isNotEmpty()) {
                    IslandBus.setForegroundGameActive(isGamePackage(fg, s))
                }
            }
        }
        syncOverlayInternal(loaded)
    }

    private fun refreshDeviceMetrics() {
        runCatching {
            Prefs.restoreDeviceMetrics(this)
            val profile = DeviceCutoutDetector.detect(this)
            IslandBus.updateDeviceMetrics(profile, fromActivityWindow = false)
        }
    }

    private fun syncOverlayInternal(settings: IslandSettings = IslandBus.settings.value) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { syncOverlayInternal(IslandBus.settings.value) }
            return
        }
        if (!settings.enabled) {
            detachOverlay()
            IslandService.onAccessibilityChanged()
            return
        }
        if (overlayController != null) {
            IslandBus.setAccessibilityActive(true)
            overlayController?.updateLayout()
            return
        }
        val controller = IslandOverlayController(
            context = this,
            lifecycleOwner = this,
            viewModelStoreOwner = this,
            savedStateRegistryOwner = this,
            windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            nowMillisFlow = IslandService.sharedNowMillis,
            flashlightFlow = IslandService.sharedFlashlightOn,
            mediaProvider = { IslandService.activeMediaWatcher() },
            onToggleFlashlight = { IslandService.toggleFlashlight(this) },
        )
        if (controller.attach()) {
            overlayController = controller
            IslandBus.setAccessibilityActive(true)
            // 通知主服務更新並讓出一般懸浮窗，避免重複兩層膠囊
            IslandService.onAccessibilityChanged()
            IslandService.startIfEnabled(this)
            runCatching { com.aether.dynamic.notify.DynamicNotificationListener.syncActiveNotifications() }
        }
    }

    private fun detachOverlay() {
        IslandBus.setAccessibilityActive(false)
        overlayController?.detach()
        overlayController = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString()?.trim().orEmpty()
        if (pkg.isBlank() || pkg == packageName || pkg == "com.android.systemui") return
        // Ignore transient IME windows so keyboard opening doesn't flicker game mode state
        if (pkg.contains("inputmethod", ignoreCase = true) || pkg.endsWith(".ime")) return

        val settings = IslandBus.settings.value
        IslandBus.setForegroundPackage(pkg)
        IslandBus.setForegroundGameActive(isGamePackage(pkg, settings))
    }

    private fun isGamePackage(pkg: String, settings: IslandSettings): Boolean {
        if (pkg in settings.gamePackages) return true
        synchronized(gameCategoryCache) {
            gameCategoryCache[pkg]?.let { return it }
        }
        val detected = runCatching {
            packageManager.getApplicationInfo(pkg, 0).category == ApplicationInfo.CATEGORY_GAME
        }.getOrDefault(false)
        synchronized(gameCategoryCache) {
            gameCategoryCache[pkg] = detected
        }
        return detected
    }

    override fun onInterrupt() {
        // 無需處理
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        IslandBus.setLandscape(newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE)
        refreshDeviceMetrics()
        overlayController?.updateLayout()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        detachOverlay()
        IslandService.onAccessibilityChanged()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        settingsJob?.cancel()
        scope.cancel()
        detachOverlay()
        IslandService.onAccessibilityChanged()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
        viewModelStore.clear()
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<IslandAccessibilityService>? = null

        fun isConnected(): Boolean = instanceRef?.get() != null

        fun syncOverlay() {
            val service = instanceRef?.get()
            if (service == null) {
                IslandBus.setAccessibilityActive(false)
                return
            }
            service.syncOverlayInternal(IslandBus.settings.value)
        }

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val component = ComponentName(context, IslandAccessibilityService::class.java)
            return enabled.split(":").any {
                ComponentName.unflattenFromString(it) == component
            }
        }
    }
}
