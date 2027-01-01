package com.aether.dynamic.island

import android.app.Activity
import android.app.ActivityOptions
import android.app.PendingIntent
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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.aether.dynamic.ui.Strings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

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
 * 展開時採全寬視窗支援無縫滿版與彈性收合動畫；收合靜止後立即縮回僅包覆膠囊本體的緊湊視窗，
 * 讓左上 Now Bar / 通知列與右上控制中心（Quick Panel）觸控完全不被遮擋。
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
    private var currentCompactTier = CompactWidthTier.IDLE_MINIMAL
    private var currentQuickReplyOpen = false
    private var hostVisible = true
    private var contentVisible = false
    private var lastAppliedSignature: String = ""

    private fun isEffectivelyVisible(): Boolean =
        hostVisible && contentVisible && IslandBus.settings.value.enabled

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
                    val strings = remember(settings.language) { Strings.of(settings.language) }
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
                    val isScreenInteractive by IslandBus.isScreenInteractive.collectAsState()
                    val statusBarHeightDp by IslandBus.statusBarHeightDp.collectAsState()
                    val cutoutBottomDp by IslandBus.cutoutBottomDp.collectAsState()
                    val cutoutWidthDp by IslandBus.cutoutWidthDp.collectAsState()
                    val cutoutPosition by IslandBus.cutoutPosition.collectAsState()
                    val deviceHasFlashlight = remember(context) { IslandService.hasFlashlight(context) }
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
                    val shouldHide = !settings.enabled || !isScreenInteractive || !displayState.visible ||
                        (settings.hideInLandscape && isLandscape) ||
                        (isLocked && !settings.showOnLockscreen)
                    val compactTier = CompactWindowMetrics.tierFor(displayState.primary, settings.idleStyle)
                    var windowIsExpanded by remember { mutableStateOf(false) }

                    // 展開前先放大視窗至全寬；收合時等待彈性動畫完全回彈靜止後再縮回緊湊視窗，避免截斷動畫與擋住狀態列左右觸控
                    LaunchedEffect(
                        effectiveExpanded,
                        displayState.secondary != null,
                        displayState.primary is IslandItem.IdleItem,
                        compactTier,
                        quickReplyKey != null,
                        shouldHide,
                        settings.alignment,
                        settings.idleStyle,
                        settings.topOffsetDp,
                        settings.horizontalOffsetDp,
                        settings.pillHeightDp,
                        settings.scale,
                        settings.fillStatusBarGap,
                        settings.animationStyle,
                        statusBarHeightDp,
                        cutoutWidthDp,
                        cutoutPosition,
                    ) {
                        val wasExpanded = currentExpanded
                        currentHasSecondary = displayState.secondary != null
                        currentIsIdle = displayState.primary is IslandItem.IdleItem
                        currentCompactTier = compactTier
                        currentQuickReplyOpen = quickReplyKey != null
                        contentVisible = !shouldHide

                        if (shouldHide) {
                            currentExpanded = false
                            windowIsExpanded = false
                            applyLayout(settings)
                        } else if (effectiveExpanded) {
                            currentExpanded = true
                            applyLayout(settings)
                            windowIsExpanded = true
                        } else if (wasExpanded) {
                            val collapseDelayMs = when (settings.animationStyle) {
                                AnimationStyle.ELASTIC_JELLY -> 920L
                                AnimationStyle.IOS_SPRING -> 760L
                                AnimationStyle.SNAPPY -> 520L
                            }
                            delay(collapseDelayMs)
                            currentExpanded = false
                            windowIsExpanded = false
                            applyLayout(settings)
                        } else {
                            currentExpanded = false
                            windowIsExpanded = false
                            applyLayout(settings)
                        }
                    }

                    val horizontalOffsetPx = settings.horizontalOffsetDp * context.resources.displayMetrics.density
                    val animatedTopOffset by animateDpAsState(
                        targetValue = if (effectiveExpanded && settings.fillStatusBarGap) 0.dp else settings.topOffsetDp.dp,
                        animationSpec = islandMorphSpringSpec(settings.animationStyle, expanding = effectiveExpanded),
                        label = "overlayTopOffset",
                    )

                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (effectiveExpanded && settings.touchOutsideToCollapse && !shouldHide) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        collapseCurrent(displayState)
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(top = animatedTopOffset.coerceAtLeast(0.dp)),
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
                                modifier = Modifier.fillMaxWidth(),
                                horizontalOffsetPx = if (effectiveExpanded || !windowIsExpanded) 0f else horizontalOffsetPx,
                                compactWindowMode = !windowIsExpanded,
                                statusBarHeightDp = statusBarHeightDp,
                                cutoutBottomDp = cutoutBottomDp,
                                cutoutWidthDp = cutoutWidthDp,
                                cutoutPosition = cutoutPosition,
                                hasFlashlight = deviceHasFlashlight,
                                onTapPrimary = {
                                    val primary = displayState.primary
                                    if (primary is IslandItem.NotificationItem) {
                                        if (effectiveExpanded || settings.tapNotificationOpensApp) {
                                            openItemApp(primary)
                                            if (!primary.activity.isOngoing) {
                                                IslandBus.dismissNotification(primary.activity.key)
                                            }
                                            collapseCurrent(displayState)
                                        } else {
                                            IslandBus.setExpanded(true)
                                        }
                                    } else if (settings.tapToExpand) {
                                        if (effectiveExpanded) {
                                            collapseCurrent(displayState)
                                        } else {
                                            IslandBus.setExpanded(true)
                                        }
                                    } else {
                                        openItemApp(primary)
                                        collapseCurrent(displayState)
                                    }
                                },
                                onLongPressPrimary = {
                                    val primary = displayState.primary
                                    if (primary is IslandItem.NotificationItem && !effectiveExpanded && settings.tapNotificationOpensApp) {
                                        IslandBus.setExpanded(true)
                                    } else if (settings.tapToExpand) {
                                        openItemApp(primary)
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
                                    if (item is IslandItem.NotificationItem && !item.activity.isOngoing) {
                                        IslandBus.dismissNotification(item.activity.key)
                                    }
                                    collapseCurrent(displayState)
                                },
                                onPlayPause = { mediaProvider()?.playPause() },
                                onNext = { mediaProvider()?.next() },
                                onPrevious = { mediaProvider()?.previous() },
                                onSeekTo = { pos -> mediaProvider()?.seekTo(pos) },
                                onMediaCustomAction = { action -> mediaProvider()?.sendCustomAction(action) },
                                onToggleFavorite = { mediaProvider()?.toggleFavorite() },
                                onOpenAudioOutput = {
                                    openAudioOutputSwitcher()
                                    collapseCurrent(displayState)
                                },
                                onPauseResumeTimer = { IslandBus.pauseOrResumeTimer() },
                                onAddMinuteTimer = { IslandBus.addOneMinuteToTimer() },
                                onCancelTimer = {
                                    IslandBus.setTimer(TimerState())
                                    collapseCurrent(displayState)
                                },
                                onTriggerAction = { activity, action ->
                                    action.pendingIntent?.let { sendPendingIntentSafely(it) }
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
                                            label = strings.quickTimerLabel(mins),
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
        lastAppliedSignature = ""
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
        lastAppliedSignature = ""
        view.visibility = View.GONE
        runCatching { overlayComposeView?.disposeComposition() }
        overlayComposeView = null
        runCatching { windowManager.removeViewImmediate(view) }
            .onFailure { runCatching { windowManager.removeView(view) } }
        rootContainer = null
    }

    fun setVisible(visible: Boolean) {
        hostVisible = visible
        applyLayout(IslandBus.settings.value)
    }

    fun updateLayout() {
        lastAppliedSignature = ""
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
        val visibleNow = isEffectivelyVisible()
        val params = buildLayoutParams(settings)
        val sig = "${params.width}|${params.height}|${params.x}|${params.y}|${params.gravity}|${params.flags}|$visibleNow"
        view.visibility = if (visibleNow) View.VISIBLE else View.GONE
        if (sig == lastAppliedSignature) return
        lastAppliedSignature = sig
        runCatching {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun buildLayoutParams(settings: IslandSettings): WindowManager.LayoutParams {
        val metrics: DisplayMetrics = context.resources.displayMetrics
        val density = metrics.density.coerceAtLeast(1f)
        val screenWidthPx = metrics.widthPixels.coerceAtLeast(1)
        val screenWidthDp = (screenWidthPx / density).roundToInt()

        val scale = settings.scale.coerceIn(0.8f, 1.3f)
        val visibleNow = isEffectivelyVisible()
        val topSpaceDp = settings.topOffsetDp.coerceAtLeast(0)
        val extraTopDp = if (settings.fillStatusBarGap) {
            maxOf(IslandBus.statusBarHeightDp.value, topSpaceDp)
        } else {
            topSpaceDp
        }

        val cutoutPos = IslandBus.cutoutPosition.value
        val cutoutW = IslandBus.cutoutWidthDp.value
        val hasCenterCutout = settings.alignment == 1 &&
            (cutoutPos == CutoutPosition.CENTER_PUNCH ||
                cutoutPos == CutoutPosition.CENTER_PILL ||
                cutoutPos == CutoutPosition.TOP_NOTCH) &&
            cutoutW > 0

        val windowWidthPx: Int
        val windowHeightPx: Int
        val windowGravity: Int
        val windowXPx: Int

        if (currentExpanded) {
            val heightDp = if (currentQuickReplyOpen) extraTopDp + 364 else extraTopDp + 332
            windowWidthPx = WindowManager.LayoutParams.MATCH_PARENT
            windowHeightPx = (heightDp * density).toInt()
            windowGravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            windowXPx = 0
        } else {
            val spec = CompactWindowMetrics.compute(
                screenWidthDp = screenWidthDp,
                tier = currentCompactTier,
                alignment = settings.alignment,
                horizontalOffsetDp = settings.horizontalOffsetDp,
                hasSecondary = currentHasSecondary,
                scale = scale,
                pillHeightDp = settings.pillHeightDp,
                hasCenterCutout = hasCenterCutout,
                cutoutWidthDp = cutoutW,
            )
            val heightDp = topSpaceDp + (settings.pillHeightDp * scale + 10).toInt().coerceAtLeast(40)
            windowWidthPx = spec.windowWidthPx(density, screenWidthPx)
            windowHeightPx = (heightDp * density).toInt()
            windowGravity = when (settings.alignment) {
                0 -> Gravity.TOP or Gravity.START
                2 -> Gravity.TOP or Gravity.END
                else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            }
            windowXPx = spec.windowOffsetXPx(density)
        }

        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (currentExpanded || currentQuickReplyOpen) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && !currentQuickReplyOpen) {
            flags = flags or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        }
        if (!currentQuickReplyOpen || !visibleNow) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (!visibleNow) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }

        return WindowManager.LayoutParams(
            windowWidthPx,
            windowHeightPx,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = windowGravity
            x = windowXPx
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                isFitInsetsIgnoringVisibility = true
            }
            if (currentQuickReplyOpen) {
                @Suppress("DEPRECATION")
                softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            }
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun openAudioOutputSwitcher() {
        val candidates = listOf(
            Intent(android.provider.Settings.Panel.ACTION_VOLUME),
            Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS),
        )
        for (intent in candidates) {
            val ok = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (ok) return
        }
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
        val pi = activity.contentIntent
        if (pi != null && sendPendingIntentSafely(pi)) {
            return
        }
        launchPackage(activity.packageName)
    }

    private fun sendPendingIntentSafely(pendingIntent: PendingIntent): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val opts = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                .toBundle()
            pendingIntent.send(context, 0, null, null, null, null, opts)
        } else {
            pendingIntent.send()
        }
        true
    } catch (_: Throwable) {
        false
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
        /** 自動偵測裝置機型與螢幕挖孔相機（DisplayCutout）位置，回傳建議 topOffsetDp */
        fun detectCutoutTopOffsetDp(context: Context): Int =
            DeviceCutoutDetector.detect(context).recommendedTopOffsetDp
    }
}
