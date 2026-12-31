package com.aether.dynamic.island

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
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

/**
 * 選配無障礙服務：僅用於取得 `TYPE_ACCESSIBILITY_OVERLAY` 視窗層級，
 * 以支援狀態列上方與鎖定畫面之完整覆蓋（比照 dynamicSpot 機制）。
 * 不讀取任何螢幕文字或執行自動操作，完全本機隱私保護。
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

    private var overlayController: IslandOverlayController? = null

    override fun onCreate() {
        super.onCreate()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        IslandBus.updateSettings(Prefs.load(this))
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED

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
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 不讀取任何畫面內容
    }

    override fun onInterrupt() {
        // 無需處理
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        IslandBus.setLandscape(newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE)
        overlayController?.updateLayout()
    }

    override fun onDestroy() {
        IslandBus.setAccessibilityActive(false)
        overlayController?.detach()
        overlayController = null
        IslandService.onAccessibilityChanged()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
        viewModelStore.clear()
        super.onDestroy()
    }

    companion object {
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
