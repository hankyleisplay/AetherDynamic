package com.aether.dynamic.island

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.aether.dynamic.MainActivity
import com.aether.dynamic.notify.DynamicNotificationListener
import com.aether.dynamic.ui.AetherDynamicTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

/**
 * 可偵測點擊膠囊外部（ACTION_OUTSIDE）的容器，支援點擊空白處自動收合。
 */
private class IslandTouchContainer(
    context: Context,
    private val onOutsideTouch: () -> Unit,
) : FrameLayout(context) {
    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev?.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onOutsideTouch()
        }
        return super.dispatchTouchEvent(ev)
    }
}

/**
 * 動態島懸浮視窗控制器：同時支援 `TYPE_APPLICATION_OVERLAY` 與 `TYPE_ACCESSIBILITY_OVERLAY`。
 * 採離散式視窗尺寸（展開前立即放大、收合等彈簧動畫完成 380ms 後縮小），
 * 確保無閃爍、無裁切，且收合時左右狀態列與其他 App 觸控區域完全不卡住。
 */
class IslandOverlayController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner,
    private val windowType: Int,
    private val nowMillisFlow: StateFlow<Long>,
    private val flashlightFlow: StateFlow<Boolean>,
    private val mediaProvider: () -> MediaWatcher?,
    private val onToggleFlashlight: () -> Unit,
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var rootContainer: IslandTouchContainer? = null
    private var overlayComposeView: ComposeView? = null
    private var isAttached = false

    private var currentExpanded = false
    private var currentHasSecondary = false
    private var currentIsIdle = true
    private var currentQuickReplyOpen = false
    private var currentVisible = false

    fun attach(): Boolean {
        if (isAttached) return true
        val container = IslandTouchContainer(context) {
            val settings = IslandBus.settings.value
            if (settings.touchOutsideToCollapse && (IslandBus.expanded.value || IslandBus.quickReplyKey.value != null)) {
                collapseCurrent()
            }
        }.apply {
            // Compose 的 WindowRecomposer 會從 window root（此容器）查詢 ViewTree Owners
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
        }
        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
            setContent {
                AetherDynamicTheme {
                    val settings by IslandBus.settings.collectAsState()
                    val media by IslandBus.media.collectAsState()
                    val notifications by IslandBus.notifications.collectAsState()
                    val systemEvent by IslandBus.systemEvent.collectAsState()
                    val timer by IslandBus.timer.collectAsState()
                    val battery by IslandBus.batteryPercent.collectAsState()
                    val isCharging by IslandBus.isCharging.collectAsState()
                    val expandedManual by IslandBus.expanded.collectAsState()
                    val selectedId by IslandBus.selectedActivityId.collectAsState()
                    val manualCollapsedKey by IslandBus.manualCollapsedAutoKey.collectAsState()
                    val quickReplyKey by IslandBus.quickReplyKey.collectAsState()
                    val isLocked by IslandBus.isKeyguardLocked.collectAsState()
                    val isLandscape by IslandBus.isLandscape.collectAsState()
                    val now by nowMillisFlow.collectAsState()
                    val flashlightOn by flashlightFlow.collectAsState()

                    val displayState = remember(
                        settings, systemEvent, media, timer, notifications, selectedId, manualCollapsedKey, now / 500L,
                    ) {
                        IslandResolver.resolve(
                            settings = settings,
                            systemEvent = systemEvent,
                            media = media,
                            builtinTimer = timer,
                            notifications = notifications,
                            selectedActivityId = selectedId,
                            manualCollapsedAutoKey = manualCollapsedKey,
                            nowMillis = now,
                        )
                    }

                    val effectiveExpanded = expandedManual || displayState.autoExpanded || quickReplyKey != null
                    val shouldHide = !displayState.visible || (settings.hideInLandscape && isLandscape) ||
                        (isLocked && !settings.showOnLockscreen)

                    // 更新視窗尺寸與焦點（展開立即放大；收合等動畫結束 380ms 後縮小）
                    LaunchedEffect(
                        effectiveExpanded,
                        displayState.secondary != null,
                        displayState.primary is IslandItem.IdleItem,
                        quickReplyKey != null,
                        shouldHide,
                        settings.alignment,
                        settings.topOffsetDp,
                        settings.horizontalOffsetDp,
                        settings.pillHeightDp,
                        settings.scale,
                    ) {
                        val wasExpanded = currentExpanded
                        currentHasSecondary = displayState.secondary != null
                        currentIsIdle = displayState.primary is IslandItem.IdleItem
                        currentQuickReplyOpen = quickReplyKey != null
                        currentVisible = !shouldHide

                        if (effectiveExpanded) {
                            currentExpanded = true
                            applyLayout(settings)
                        } else if (wasExpanded) {
                            delay(380)
                            currentExpanded = false
                            applyLayout(settings)
                        } else {
                            currentExpanded = false
                            applyLayout(settings)
                        }
                    }

                    Box(
                        contentAlignment = when (settings.alignment) {
                            0 -> Alignment.TopStart
                            2 -> Alignment.TopEnd
                            else -> Alignment.TopCenter
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 2.dp),
                    ) {
                        if (!shouldHide) {
                            IslandCapsule(
                                displayState = displayState,
                                settings = settings,
                                expanded = effectiveExpanded,
                                batteryPercent = battery,
                                isCharging = isCharging,
                                isLocked = isLocked,
                                nowMillis = now,
                                quickReplyKey = quickReplyKey,
                                flashlightOn = flashlightOn,
                                onTapPrimary = {
                                    if (settings.tapToExpand) {
                                        if (effectiveExpanded) {
                                            collapseCurrent(displayState)
                                        } else {
                                            IslandBus.setExpanded(true)
                                        }
                                    } else {
                                        openItemApp(displayState.primary)
                                        collapseCurrent(displayState)
                                    }
                                },
                                onLongPressPrimary = {
                                    if (settings.tapToExpand) {
                                        openItemApp(displayState.primary)
                                        collapseCurrent(displayState)
                                    } else {
                                        if (effectiveExpanded) collapseCurrent(displayState)
                                        else IslandBus.setExpanded(true)
                                    }
                                },
                                onTapSecondary = {
                                    displayState.secondary?.let { sec ->
                                        IslandBus.setSelectedActivityId(sec.id)
                                        IslandBus.setExpanded(true)
                                    }
                                },
                                onSwipeCycle = { delta ->
                                    val items = displayState.allItems
                                    if (items.size > 1) {
                                        val nextIdx = (displayState.selectedIndex + delta).mod(items.size)
                                        IslandBus.setSelectedActivityId(items[nextIdx].id)
                                    }
                                },
                                onSwipeDismiss = {
                                    val item = displayState.primary
                                    if (item is IslandItem.NotificationItem) {
                                        IslandBus.dismissNotification(item.activity.key)
                                        if (settings.syncClearSystemNotification) {
                                            DynamicNotificationListener.cancelSystemNotification(item.activity.key)
                                        }
                                        collapseCurrent(displayState)
                                    }
                                },
                                onCollapse = { collapseCurrent(displayState) },
                                onOpenApp = { item ->
                                    openItemApp(item)
                                    collapseCurrent(displayState)
                                },
                                onPlayPause = { mediaProvider()?.playPause() },
                                onNext = { mediaProvider()?.next() },
                                onPrevious = { mediaProvider()?.previous() },
                                onSeekTo = { pos -> mediaProvider()?.seekTo(pos) },
                                onPauseResumeTimer = { IslandBus.pauseOrResumeTimer() },
                                onAddMinuteTimer = { IslandBus.addOneMinuteToTimer() },
                                onCancelTimer = {
                                    IslandBus.setTimer(TimerState())
                                    collapseCurrent(displayState)
                                },
                                onTriggerAction = { activity, action ->
                                    runCatching { action.pendingIntent?.send() }
                                    if (!activity.isOngoing) {
                                        IslandBus.dismissNotification(activity.key)
                                    }
                                    collapseCurrent(displayState)
                                },
                                onSendQuickReply = { activity, action, text ->
                                    val ok = DynamicNotificationListener.sendQuickReply(context, action, text)
                                    IslandBus.closeQuickReply()
                                    if (ok) {
                                        IslandBus.dismissNotification(activity.key)
                                    }
                                    collapseCurrent(displayState)
                                },
                                onOpenQuickReply = { key -> IslandBus.openQuickReply(key) },
                                onCloseQuickReply = { IslandBus.closeQuickReply() },
                                onLaunchPackage = { pkg ->
                                    launchPackage(pkg)
                                    collapseCurrent(displayState)
                                },
                                onToggleFlashlight = onToggleFlashlight,
                                onQuickStartTimer = { mins ->
                                    val total = mins * 60_000L
                                    IslandBus.setTimer(
                                        TimerState(
                                            endAtMillis = System.currentTimeMillis() + total,
                                            totalMs = total,
                                            label = "$mins 分鐘倒數",
                                        )
                                    )
                                    collapseCurrent(displayState)
                                },
                                onOpenSettings = {
                                    launchPackage(context.packageName)
                                    collapseCurrent(displayState)
                                },
                            )
                        }
                    }
                }
            }
        }
        container.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            ),
        )
        rootContainer = container
        overlayComposeView = composeView
        return try {
            windowManager.addView(container, buildLayoutParams(IslandBus.settings.value))
            isAttached = true
            true
        } catch (_: SecurityException) {
            runCatching { composeView.disposeComposition() }
            overlayComposeView = null
            rootContainer = null
            false
        } catch (_: WindowManager.BadTokenException) {
            runCatching { composeView.disposeComposition() }
            overlayComposeView = null
            rootContainer = null
            false
        } catch (_: Throwable) {
            runCatching { composeView.disposeComposition() }
            overlayComposeView = null
            rootContainer = null
            false
        }
    }

    fun detach() {
        val view = rootContainer ?: return
        isAttached = false
        runCatching { overlayComposeView?.disposeComposition() }
        overlayComposeView = null
        runCatching { windowManager.removeView(view) }
        rootContainer = null
    }

    fun setVisible(visible: Boolean) {
        currentVisible = visible
        rootContainer?.visibility = if (visible) View.VISIBLE else View.GONE
    }

    fun updateLayout() {
        applyLayout(IslandBus.settings.value)
    }

    private fun collapseCurrent(displayState: IslandDisplayState? = null) {
        if (displayState?.autoExpanded == true && displayState.primary is IslandItem.NotificationItem) {
            IslandBus.markAutoExpandedCollapsed(displayState.primary.activity.key)
        }
        IslandBus.closeQuickReply()
        IslandBus.setExpanded(false)
    }

    private fun applyLayout(settings: IslandSettings) {
        val view = rootContainer ?: return
        if (!isAttached) return
        view.visibility = if (currentVisible) View.VISIBLE else View.GONE
        runCatching {
            windowManager.updateViewLayout(view, buildLayoutParams(settings))
        }
    }

    private fun buildLayoutParams(settings: IslandSettings): WindowManager.LayoutParams {
        val metrics: DisplayMetrics = context.resources.displayMetrics
        val density = metrics.density
        val screenWidthPx = metrics.widthPixels

        val gravity = when (settings.alignment) {
            0 -> Gravity.TOP or Gravity.START
            2 -> Gravity.TOP or Gravity.END
            else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }

        val scale = settings.scale.coerceIn(0.8f, 1.3f)
        val widthDp: Int
        val heightDp: Int
        when {
            currentExpanded && currentQuickReplyOpen -> {
                widthDp = 396
                heightDp = 356
            }
            currentExpanded -> {
                widthDp = 396
                heightDp = 304
            }
            currentHasSecondary -> {
                widthDp = (312 * scale).toInt().coerceAtLeast(240)
                heightDp = (settings.pillHeightDp * scale + 26).toInt().coerceAtLeast(56)
            }
            currentIsIdle -> {
                widthDp = (176 * scale).toInt().coerceAtLeast(136)
                heightDp = (settings.pillHeightDp * scale + 20).toInt().coerceAtLeast(50)
            }
            else -> {
                widthDp = (264 * scale).toInt().coerceAtLeast(180)
                heightDp = (settings.pillHeightDp * scale + 24).toInt().coerceAtLeast(54)
            }
        }

        val windowWidthPx = minOf(
            (widthDp * density).toInt(),
            screenWidthPx - (12 * density).toInt(),
        ).coerceAtLeast((136 * density).toInt())
        val windowHeightPx = (heightDp * density).toInt()

        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (!currentQuickReplyOpen) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }

        val params = WindowManager.LayoutParams(
            windowWidthPx,
            windowHeightPx,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            this.gravity = gravity
            val baseX = if (settings.alignment == 1) 0 else (12 * density).toInt()
            x = baseX + (settings.horizontalOffsetDp * density).toInt()
            y = (settings.topOffsetDp * density).toInt()
            if (currentQuickReplyOpen) {
                softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            }
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        return params
    }

    private fun openItemApp(item: IslandItem) {
        when (item) {
            is IslandItem.MusicItem -> mediaProvider()?.openMediaApp()
            is IslandItem.NotificationItem -> openNotificationIntent(item.activity)
            is IslandItem.CallItem -> openNotificationIntent(item.activity)
            is IslandItem.NavigationItem -> openNotificationIntent(item.activity)
            is IslandItem.RecordingItem -> openNotificationIntent(item.activity)
            is IslandItem.DownloadItem -> openNotificationIntent(item.activity)
            is IslandItem.LiveOngoingItem -> openNotificationIntent(item.activity)
            is IslandItem.TimerItem -> item.externalActivity?.let { openNotificationIntent(it) }
                ?: launchPackage(context.packageName)
            is IslandItem.SystemEventItem, is IslandItem.IdleItem -> Unit
        }
    }

    private fun openNotificationIntent(activity: NotificationActivity) {
        try {
            val pi = activity.contentIntent
            if (pi != null) {
                pi.send()
                return
            }
        } catch (_: Throwable) {
            // PendingIntent 失效時改啟動 App
        }
        launchPackage(activity.packageName)
    }

    private fun launchPackage(packageName: String) {
        if (packageName.isBlank()) return
        runCatching {
            val intent = if (packageName == context.packageName) {
                Intent(context, MainActivity::class.java)
            } else {
                context.packageManager.getLaunchIntentForPackage(packageName)
            }
            intent?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }?.let { context.startActivity(it) }
        }
    }

    companion object {
        /** 自動偵測裝置螢幕挖孔相機（DisplayCutout）頂部位置，回傳建議 topOffsetDp */
        fun detectCutoutTopOffsetDp(context: Context): Int {
            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val cutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (context is Activity) {
                    context.window?.decorView?.rootWindowInsets?.displayCutout
                } else {
                    context.getSystemService(WindowManager::class.java)
                        ?.currentWindowMetrics?.windowInsets?.displayCutout
                }
            } else {
                if (context is Activity) {
                    context.window?.decorView?.rootWindowInsets?.displayCutout
                } else {
                    null
                }
            }
            val rect = cutout?.boundingRectTop
            if (rect != null && rect.bottom > rect.top) {
                // 讓膠囊中心與挖孔圓心對齊
                val centerTopPx = rect.top.coerceAtLeast(0)
                return (centerTopPx / density).toInt().coerceIn(0, 48)
            }
            return 10
        }
    }
}
