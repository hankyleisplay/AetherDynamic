package com.aether.dynamic.island

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.ViewConfiguration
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
import androidx.compose.runtime.SideEffect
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
import com.aether.dynamic.ui.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Container detecting outside touches (`ACTION_OUTSIDE`) when expanded so tapping
 * outside collapses the card cleanly.
 */
@SuppressLint("ViewConstructor")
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
 * Transparent compact touch proxy window positioned strictly over the collapsed pill
 * (and secondary satellite bubble if present). Keeps the visual Compose window fixed
 * at MATCH_PARENT so SurfaceFlinger never resizes, shifts left, or crops during morphs,
 * while letting status-bar / Control Center / Now Bar touches pass straight through.
 */
@SuppressLint("ViewConstructor")
private class CollapsedTouchProxyView(
    context: Context,
    private val onTapAtRawX: (Float) -> Unit,
    private val onLongPress: () -> Unit,
    private val onDragX: (Float) -> Unit,
    private val onSwipe: (delta: Int) -> Unit,
) : View(context) {

    private val handler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong()
    private val swipeThresholdPx = 56f * context.resources.displayMetrics.density.coerceAtLeast(1f) * 0.40f

    private var downRawX = 0f
    private var downRawY = 0f
    private var isDragging = false
    private var longPressFired = false

    private val longPressRunnable = Runnable {
        if (!isDragging) {
            longPressFired = true
            onLongPress()
        }
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                isDragging = false
                longPressFired = false
                handler.removeCallbacks(longPressRunnable)
                handler.postDelayed(longPressRunnable, longPressTimeoutMs)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downRawX
                val dy = event.rawY - downRawY
                if (!isDragging && abs(dx) > touchSlop && abs(dx) > abs(dy)) {
                    handler.removeCallbacks(longPressRunnable)
                    isDragging = true
                } else if (!isDragging && abs(dy) > touchSlop) {
                    handler.removeCallbacks(longPressRunnable)
                }
                if (isDragging) {
                    onDragX(dx)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                if (isDragging) {
                    val dx = event.rawX - downRawX
                    onDragX(0f)
                    isDragging = false
                    if (abs(dx) >= swipeThresholdPx) {
                        onSwipe(if (dx < 0f) 1 else -1)
                    }
                } else if (!longPressFired) {
                    performClick()
                    onTapAtRawX(event.rawX)
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                if (isDragging) {
                    onDragX(0f)
                }
                isDragging = false
                longPressFired = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }
}

/**
 * Dynamic Island overlay controller using a **Two-Window Zero-Resize Architecture**:
 * 1. `rootContainer` (Visual Canvas): stays permanently fixed at `MATCH_PARENT` width
 *    and constant height. When collapsed, it has `FLAG_NOT_TOUCHABLE` so touches pass
 *    straight through to OS status-bar panels without resizing SurfaceFlinger buffers.
 * 2. `touchProxyView` (Collapsed Touch Proxy): transparent native window sized tightly
 *    to the collapsed pill via `CompactWindowMetrics`, handling tap / long-press / swipe
 *    when collapsed and hiding (`GONE` + `FLAG_NOT_TOUCHABLE`) while expanded.
 *
 * Visibility and `WindowManager` layout flags are driven synchronously by a controller-owned
 * coroutine observing `IslandBus` outside `ComposeView`, eliminating any `View.GONE` <->
 * `Recomposer` deadlock across display rotations.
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
    private var touchProxyView: CollapsedTouchProxyView? = null
    private var controllerScope: CoroutineScope? = null
    private var isAttached = false
    private var isReattaching = false

    private val proxyDragXFlow = MutableStateFlow(0f)

    @Volatile
    private var latestDisplayState: IslandDisplayState? = null

    @Volatile
    private var latestSecondaryLeftPx: Float = -1f

    @Volatile
    private var liveGeometry: OverlayDisplayGeometry = readLiveDisplayGeometry(context)

    private var currentExpanded = false
    private var currentHasSecondary = false
    private var currentCompactTier = CompactWidthTier.IDLE_MINIMAL
    private var currentQuickReplyOpen = false
    private var hostVisible = true
    private var contentVisible = true
    private var lastVisualVisible = false
    private var lastVisualSignature: String = ""
    private var lastProxySignature: String = ""

    private fun isEffectivelyVisible(): Boolean =
        hostVisible && contentVisible && IslandBus.settings.value.enabled

    private fun performHaptic(strong: Boolean) {
        if (!IslandBus.settings.value.hapticFeedback) return
        val code = if (strong) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.VIRTUAL_KEY
        runCatching { rootContainer?.performHapticFeedback(code) }
    }

    fun attach(): Boolean {
        if (isAttached) return true
        liveGeometry = readLiveDisplayGeometry(context)
        IslandBus.updateDisplayGeometry(liveGeometry)

        val container = IslandTouchContainer(context) {
            val settings = IslandBus.settings.value
            if (settings.touchOutsideToCollapse && (IslandBus.expanded.value || IslandBus.quickReplyKey.value != null)) {
                collapseCurrent(latestDisplayState)
            }
        }.apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
        }

        val proxy = CollapsedTouchProxyView(
            context = context,
            onTapAtRawX = { rawX ->
                val state = latestDisplayState ?: return@CollapsedTouchProxyView
                performHaptic(strong = false)
                if (currentHasSecondary && latestSecondaryLeftPx > 0f && rawX >= latestSecondaryLeftPx) {
                    handleSecondaryTap(state)
                } else {
                    handlePrimaryTap(state, expanded = false)
                }
            },
            onLongPress = {
                val state = latestDisplayState ?: return@CollapsedTouchProxyView
                performHaptic(strong = true)
                handlePrimaryLongPress(state, expanded = false)
            },
            onDragX = { dx ->
                proxyDragXFlow.value = dx.coerceIn(-72f, 72f)
            },
            onSwipe = { delta ->
                val state = latestDisplayState ?: return@CollapsedTouchProxyView
                performHaptic(strong = false)
                handleSwipe(state, delta)
            },
        )

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
            setContent {
                val settings by IslandBus.settings.collectAsState()
                val powerSaveActive by IslandBus.powerSaveActive.collectAsState()
                val displayRefreshRateHz by IslandBus.displayRefreshRateHz.collectAsState()
                val isScreenInteractive by IslandBus.isScreenInteractive.collectAsState()
                val displayGeometry by IslandBus.displayGeometry.collectAsState()
                val isLowRamDevice = remember(context) { DevicePerformanceProfile.isLowRam(context) }
                val isSoftwareRenderer = remember { DevicePerformanceProfile.isSoftwareRendererDevice() }
                val isReduceMotion = remember(isScreenInteractive) {
                    DevicePerformanceProfile.readReduceMotion(context)
                }
                val performanceProfile = remember(
                    settings.renderQualityMode,
                    displayRefreshRateHz,
                    isLowRamDevice,
                    powerSaveActive,
                    isReduceMotion,
                    isSoftwareRenderer,
                ) {
                    DevicePerformanceProfile.resolve(
                        mode = settings.renderQualityMode,
                        refreshRateHz = displayRefreshRateHz,
                        isLowRamDevice = isLowRamDevice,
                        isPowerSaveMode = powerSaveActive,
                        sdkInt = Build.VERSION.SDK_INT,
                        isReduceMotion = isReduceMotion,
                        isSoftwareRenderer = isSoftwareRenderer,
                    )
                }
                AetherDynamicTheme(
                    themeMode = settings.appThemeMode,
                    performanceProfile = performanceProfile,
                ) {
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
                    val statusBarHeightDp by IslandBus.statusBarHeightDp.collectAsState()
                    val cutoutBottomDp by IslandBus.cutoutBottomDp.collectAsState()
                    val cutoutWidthDp by IslandBus.cutoutWidthDp.collectAsState()
                    val cutoutPosition by IslandBus.cutoutPosition.collectAsState()
                    val foregroundGameActive by IslandBus.foregroundGameActive.collectAsState()
                    val manualGameModeActive by IslandBus.manualGameModeActive.collectAsState()
                    val proxyDragX by proxyDragXFlow.collectAsState()
                    val deviceHasFlashlight = remember(context) { IslandService.hasFlashlight(context) }
                    val deadlineEpoch by IslandBus.deadlineEpoch.collectAsState()
                    val evalNowMillis = remember(deadlineEpoch, settings, systemEvent, media, timer, notifications, selectedId, manualCollapsedKey, expandedManual, quickReplyKey, isScreenInteractive, isLocked, isLandscape, foregroundGameActive, manualGameModeActive) {
                        System.currentTimeMillis()
                    }
                    val flashlightOn by flashlightFlow.collectAsState()

                    val engineSnapshot = remember(
                        settings,
                        systemEvent,
                        media,
                        timer,
                        notifications,
                        selectedId,
                        manualCollapsedKey,
                        expandedManual,
                        quickReplyKey,
                        isScreenInteractive,
                        isLocked,
                        isLandscape,
                        foregroundGameActive,
                        manualGameModeActive,
                        deadlineEpoch,
                    ) {
                        IslandEngine.evaluate(
                            IslandEngineInput(
                                settings = settings,
                                systemEvent = systemEvent,
                                media = media,
                                builtinTimer = timer,
                                notifications = notifications,
                                selectedActivityId = selectedId,
                                manualCollapsedAutoKey = manualCollapsedKey,
                                expandedManual = expandedManual,
                                quickReplyKey = quickReplyKey,
                                isScreenInteractive = isScreenInteractive,
                                isLocked = isLocked,
                                isLandscape = isLandscape,
                                foregroundGameActive = foregroundGameActive,
                                manualGameModeActive = manualGameModeActive,
                                nowMillis = evalNowMillis,
                            )
                        )
                    }
                    val displayState = engineSnapshot.displayState
                    val effectiveExpanded = engineSnapshot.effectiveExpanded
                    val shouldHide = engineSnapshot.shouldHideOverlay

                    SideEffect {
                        latestDisplayState = displayState
                    }

                    LaunchedEffect(effectiveExpanded) {
                        if (effectiveExpanded) {
                            mediaProvider()?.refreshNow()
                        }
                    }

                    val clampedHorizontalOffsetDp = OverlayRotationCoordinator.clampHorizontalOffsetDp(
                        horizontalOffsetDp = settings.horizontalOffsetDp,
                        screenWidthDp = displayGeometry.widthDp,
                        capsuleWidthDp = if (effectiveExpanded) 394 else 224,
                    )
                    val horizontalOffsetPx = clampedHorizontalOffsetDp * displayGeometry.safeDensity
                    val animatedTopOffset by animateDpAsState(
                        targetValue = OverlayRotationCoordinator.resolveSafeTopOffsetDp(
                            userTopOffsetDp = settings.topOffsetDp,
                            statusBarHeightDp = statusBarHeightDp,
                            cutoutBottomDp = cutoutBottomDp,
                            expanded = effectiveExpanded,
                            fillStatusBarGap = settings.fillStatusBarGap,
                        ).dp,
                        animationSpec = IslandMotionEngine.animationSpec(
                            style = settings.animationStyle,
                            kind = if (effectiveExpanded) {
                                IslandMotionTransitionKind.EXPAND
                            } else {
                                IslandMotionTransitionKind.COLLAPSE
                            },
                            stiffnessScale = performanceProfile.springStiffnessScale,
                            reduceMotion = performanceProfile.isReduceMotion,
                        ),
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
                                nowMillis = evalNowMillis,
                                quickReplyKey = quickReplyKey,
                                flashlightOn = flashlightOn,
                                modifier = Modifier.fillMaxWidth(),
                                horizontalOffsetPx = horizontalOffsetPx,
                                externalDragX = if (effectiveExpanded) 0f else proxyDragX,
                                compactWindowMode = false,
                                statusBarHeightDp = statusBarHeightDp,
                                cutoutBottomDp = cutoutBottomDp,
                                cutoutWidthDp = cutoutWidthDp,
                                cutoutPosition = cutoutPosition,
                                windowWidthDp = displayGeometry.widthDp,
                                windowHeightDp = displayGeometry.heightDp,
                                isLandscape = displayGeometry.isLandscape,
                                hasFlashlight = deviceHasFlashlight,
                                performanceProfile = performanceProfile,
                                onSecondaryLeftPx = { leftPx ->
                                    latestSecondaryLeftPx = leftPx
                                },
                                onObservedPhaseChanged = { phase ->
                                    IslandBus.setObservedPhase(phase)
                                },
                                onTapPrimary = { handlePrimaryTap(displayState, effectiveExpanded) },
                                onLongPressPrimary = { handlePrimaryLongPress(displayState, effectiveExpanded) },
                                onTapSecondary = { handleSecondaryTap(displayState) },
                                onSwipeCycle = { delta ->
                                    val items = displayState.allItems
                                    if (items.size > 1) {
                                        val nextIdx = (displayState.selectedIndex + delta).mod(items.size)
                                        IslandBus.setSelectedActivityId(items[nextIdx].id)
                                    }
                                },
                                onSwipeDismiss = { dismissPrimaryNotification(displayState) },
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
                                            endAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime() + total,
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
        touchProxyView = proxy
        lastVisualSignature = ""
        lastProxySignature = ""
        lastVisualVisible = false

        val initialSettings = IslandBus.settings.value
        val visualAdded = try {
            windowManager.addView(container, buildVisualLayoutParams(initialSettings))
            true
        } catch (_: Throwable) {
            false
        }
        if (!visualAdded) {
            runCatching { composeView.disposeComposition() }
            overlayComposeView = null
            rootContainer = null
            touchProxyView = null
            return false
        }

        val proxyAdded = try {
            windowManager.addView(proxy, buildProxyLayoutParams(initialSettings))
            true
        } catch (_: Throwable) {
            false
        }
        if (!proxyAdded) {
            runCatching { composeView.disposeComposition() }
            runCatching { windowManager.removeViewImmediate(container) }
                .onFailure { runCatching { windowManager.removeView(container) } }
            overlayComposeView = null
            rootContainer = null
            touchProxyView = null
            return false
        }

        isAttached = true
        startBusObserver()
        syncFromBus(forceLayout = true)
        return true
    }

    private fun startBusObserver() {
        controllerScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        controllerScope = scope
        scope.launch {
            merge(
                IslandBus.settings,
                IslandBus.systemEvent,
                IslandBus.media,
                IslandBus.timer,
                IslandBus.notifications,
                IslandBus.selectedActivityId,
                IslandBus.manualCollapsedAutoKey,
                IslandBus.expanded,
                IslandBus.quickReplyKey,
                IslandBus.isScreenInteractive,
                IslandBus.isKeyguardLocked,
                IslandBus.isLandscape,
                IslandBus.displayGeometry,
                IslandBus.foregroundGameActive,
                IslandBus.manualGameModeActive,
                IslandBus.deadlineEpoch,
            ).collect {
                syncFromBus(forceLayout = false)
            }
        }
    }

    private fun syncFromBus(forceLayout: Boolean) {
        if (!isAttached) return
        val settings = IslandBus.settings.value
        val syncState = OverlayRotationCoordinator.evaluateSync(
            input = IslandEngineInput(
                settings = settings,
                systemEvent = IslandBus.systemEvent.value,
                media = IslandBus.media.value,
                builtinTimer = IslandBus.timer.value,
                notifications = IslandBus.notifications.value,
                selectedActivityId = IslandBus.selectedActivityId.value,
                manualCollapsedAutoKey = IslandBus.manualCollapsedAutoKey.value,
                expandedManual = IslandBus.expanded.value,
                quickReplyKey = IslandBus.quickReplyKey.value,
                isScreenInteractive = IslandBus.isScreenInteractive.value,
                isLocked = IslandBus.isKeyguardLocked.value,
                isLandscape = IslandBus.isLandscape.value,
                foregroundGameActive = IslandBus.foregroundGameActive.value,
                manualGameModeActive = IslandBus.manualGameModeActive.value,
                nowMillis = System.currentTimeMillis(),
            ),
            hostVisible = hostVisible,
        )
        val snap = syncState.snapshot
        latestDisplayState = snap.displayState
        currentExpanded = snap.effectiveExpanded
        currentHasSecondary = snap.displayState.secondary != null
        currentCompactTier = snap.compactTier
        currentQuickReplyOpen = snap.quickReplyOpen
        contentVisible = !snap.shouldHideOverlay
        if (snap.effectiveExpanded || snap.shouldHideOverlay) {
            proxyDragXFlow.value = 0f
        }
        if (!currentHasSecondary) {
            latestSecondaryLeftPx = -1f
        }
        applyLayout(settings, forceLayout = forceLayout)
    }

    fun detach() {
        controllerScope?.cancel()
        controllerScope = null

        val proxy = touchProxyView
        val container = rootContainer
        if (proxy == null && container == null) {
            isAttached = false
            return
        }

        isAttached = false
        lastVisualSignature = ""
        lastProxySignature = ""
        lastVisualVisible = false
        proxyDragXFlow.value = 0f

        if (proxy != null) {
            proxy.visibility = View.GONE
            runCatching { windowManager.removeViewImmediate(proxy) }
                .onFailure { runCatching { windowManager.removeView(proxy) } }
            touchProxyView = null
        }
        if (container != null) {
            container.visibility = View.GONE
            runCatching { overlayComposeView?.disposeComposition() }
            overlayComposeView = null
            runCatching { windowManager.removeViewImmediate(container) }
                .onFailure { runCatching { windowManager.removeView(container) } }
            rootContainer = null
        }
    }

    fun setVisible(visible: Boolean) {
        hostVisible = visible
        syncFromBus(forceLayout = true)
    }

    fun updateLayout() {
        onDisplayOrConfigChanged("update_layout")
    }

    /**
     * Handles orientation changes, display-listener events, and delayed post-rotation settle
     * passes. Re-reads live `WindowMetrics`, re-attaches cleanly once if the OS detached either
     * window, and synchronously recalculates visibility/layout without waiting on Compose frames.
     */
    fun onDisplayOrConfigChanged(reason: String) {
        val prev = liveGeometry
        liveGeometry = readLiveDisplayGeometry(context)
        IslandBus.updateDisplayGeometry(liveGeometry)
        if (prev.rotation != liveGeometry.rotation ||
            prev.widthPx != liveGeometry.widthPx ||
            prev.heightPx != liveGeometry.heightPx ||
            prev.isLandscape != liveGeometry.isLandscape
        ) {
            Log.d(
                "AetherOverlay",
                "displayChanged reason=$reason rot=${liveGeometry.rotation} " +
                    "size=${liveGeometry.widthPx}x${liveGeometry.heightPx} " +
                    "land=${liveGeometry.isLandscape} hideInLand=${IslandBus.settings.value.hideInLandscape}",
            )
        }
        if (!isAttached || isReattaching) return

        val visualAttached = rootContainer?.isAttachedToWindow == true
        val proxyAttached = touchProxyView?.isAttachedToWindow == true
        if (OverlayRotationCoordinator.needsReattach(isAttached, visualAttached, proxyAttached)) {
            Log.d("AetherOverlay", "reattach reason=$reason visual=$visualAttached proxy=$proxyAttached")
            isReattaching = true
            try {
                detach()
                if (IslandBus.settings.value.enabled) {
                    attach()
                }
            } finally {
                isReattaching = false
            }
            return
        }

        lastVisualSignature = ""
        lastProxySignature = ""
        syncFromBus(forceLayout = true)
    }

    private fun handlePrimaryTap(displayState: IslandDisplayState, expanded: Boolean) {
        val settings = IslandBus.settings.value
        val primary = displayState.primary
        if (primary is IslandItem.NotificationItem) {
            if (expanded || settings.tapNotificationOpensApp) {
                openItemApp(primary)
                if (!primary.activity.isOngoing) {
                    IslandBus.dismissNotification(primary.activity.key)
                }
                collapseCurrent(displayState)
            } else {
                IslandBus.setExpanded(true)
            }
        } else if (settings.tapToExpand) {
            if (expanded) {
                collapseCurrent(displayState)
            } else {
                IslandBus.setExpanded(true)
            }
        } else {
            openItemApp(primary)
            collapseCurrent(displayState)
        }
    }

    private fun handlePrimaryLongPress(displayState: IslandDisplayState, expanded: Boolean) {
        val settings = IslandBus.settings.value
        val primary = displayState.primary
        if (primary is IslandItem.NotificationItem && !expanded && settings.tapNotificationOpensApp) {
            IslandBus.setExpanded(true)
        } else if (settings.tapToExpand) {
            openItemApp(primary)
            collapseCurrent(displayState)
        } else {
            if (expanded) collapseCurrent(displayState)
            else IslandBus.setExpanded(true)
        }
    }

    private fun handleSecondaryTap(displayState: IslandDisplayState) {
        displayState.secondary?.let { sec ->
            IslandBus.setSelectedActivityId(sec.id)
            IslandBus.setExpanded(true)
        }
    }

    private fun handleSwipe(displayState: IslandDisplayState, delta: Int) {
        val settings = IslandBus.settings.value
        if (displayState.allItems.size > 1) {
            val nextIdx = (displayState.selectedIndex + delta).mod(displayState.allItems.size)
            IslandBus.setSelectedActivityId(displayState.allItems[nextIdx].id)
        } else if (settings.swipeToDismiss && displayState.primary is IslandItem.NotificationItem) {
            dismissPrimaryNotification(displayState)
        }
    }

    private fun dismissPrimaryNotification(displayState: IslandDisplayState) {
        val settings = IslandBus.settings.value
        val item = displayState.primary
        if (item is IslandItem.NotificationItem) {
            IslandBus.dismissNotification(item.activity.key)
            if (settings.syncClearSystemNotification) {
                DynamicNotificationListener.cancelSystemNotification(item.activity.key)
            }
            collapseCurrent(displayState)
        }
    }

    private fun collapseCurrent(displayState: IslandDisplayState? = null) {
        if (displayState?.autoExpanded == true && displayState.primary is IslandItem.NotificationItem) {
            IslandBus.markAutoExpandedCollapsed(displayState.primary.activity.key)
        }
        IslandBus.closeQuickReply()
        IslandBus.setExpanded(false)
    }

    private fun applyLayout(settings: IslandSettings, forceLayout: Boolean = false) {
        if (!isAttached) return
        val geom = liveGeometry
        val visibleNow = isEffectivelyVisible()
        val visibilityChanged = visibleNow != lastVisualVisible
        val becameVisible = visibleNow && !lastVisualVisible
        lastVisualVisible = visibleNow
        if (visibilityChanged) {
            Log.d(
                "AetherOverlay",
                "visibility visible=$visibleNow rot=${geom.rotation} land=${geom.isLandscape} " +
                    "host=$hostVisible content=$contentVisible hideInLand=${settings.hideInLandscape}",
            )
        }
        val expandedNow = visibleNow && (currentExpanded || currentQuickReplyOpen)
        val proxyActiveNow = visibleNow && !currentExpanded && !currentQuickReplyOpen

        val visualView = rootContainer
        if (visualView != null) {
            val params = buildVisualLayoutParams(settings, geom)
            val sig = OverlayRotationCoordinator.buildVisualSignature(
                width = params.width,
                height = params.height,
                x = params.x,
                y = params.y,
                gravity = params.gravity,
                flags = params.flags,
                visible = visibleNow,
                geometry = geom,
            )
            visualView.visibility = if (visibleNow) View.VISIBLE else View.GONE
            if (forceLayout || becameVisible || sig != lastVisualSignature) {
                lastVisualSignature = sig
                runCatching { windowManager.updateViewLayout(visualView, params) }
                if (visibleNow && (forceLayout || becameVisible)) {
                    visualView.requestLayout()
                    overlayComposeView?.requestLayout()
                    visualView.invalidate()
                }
            }
        }

        val proxy = touchProxyView
        if (proxy != null) {
            val params = buildProxyLayoutParams(settings, geom)
            val sig = OverlayRotationCoordinator.buildProxySignature(
                width = params.width,
                height = params.height,
                x = params.x,
                y = params.y,
                gravity = params.gravity,
                flags = params.flags,
                proxyActive = proxyActiveNow,
                expanded = expandedNow,
                geometry = geom,
            )
            proxy.visibility = if (proxyActiveNow) View.VISIBLE else View.GONE
            if (forceLayout || becameVisible || sig != lastProxySignature) {
                lastProxySignature = sig
                runCatching { windowManager.updateViewLayout(proxy, params) }
                if (proxyActiveNow && (forceLayout || becameVisible)) {
                    proxy.requestLayout()
                    proxy.invalidate()
                }
            }
        }
    }

    /** Fixed full-width visual window: NEVER changes width/height/x/y between collapsed & expanded. */
    private fun buildVisualLayoutParams(
        settings: IslandSettings,
        geom: OverlayDisplayGeometry = liveGeometry,
    ): WindowManager.LayoutParams {
        val density = geom.safeDensity
        val visibleNow = isEffectivelyVisible()
        val interactiveExpanded = visibleNow && (currentExpanded || currentQuickReplyOpen)

        val topSpaceDp = settings.topOffsetDp.coerceAtLeast(0)
        val extraTopDp = if (settings.fillStatusBarGap) {
            maxOf(geom.statusBarHeightDp, topSpaceDp)
        } else {
            topSpaceDp
        }
        val fixedHeightPx = ((extraTopDp + 440) * density).roundToInt()
            .coerceIn(1, geom.heightPx.coerceAtLeast(1))

        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (interactiveExpanded) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        } else {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && !currentQuickReplyOpen) {
            flags = flags or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        }
        if (!currentQuickReplyOpen || !visibleNow) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            fixedHeightPx,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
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

    /** Compact touch proxy window active strictly when collapsed & visible. */
    private fun buildProxyLayoutParams(
        settings: IslandSettings,
        geom: OverlayDisplayGeometry = liveGeometry,
    ): WindowManager.LayoutParams {
        val density = geom.safeDensity
        val screenWidthPx = geom.widthPx.coerceAtLeast(1)
        val screenWidthDp = geom.widthDp

        val scale = settings.scale.coerceIn(0.8f, 1.3f)
        val topSpaceDp = settings.topOffsetDp.coerceAtLeast(0)
        val proxyActive = isEffectivelyVisible() && !currentExpanded && !currentQuickReplyOpen

        val cutoutPos = geom.cutoutPosition
        val cutoutW = geom.cutoutWidthDp
        val hasCenterCutout = settings.alignment == 1 &&
            (cutoutPos == CutoutPosition.CENTER_PUNCH ||
                cutoutPos == CutoutPosition.CENTER_PILL ||
                cutoutPos == CutoutPosition.TOP_NOTCH) &&
            cutoutW > 0

        val baseSpec = CompactWindowMetrics.compute(
            screenWidthDp = screenWidthDp,
            tier = currentCompactTier,
            alignment = settings.alignment,
            horizontalOffsetDp = 0,
            hasSecondary = currentHasSecondary,
            scale = scale,
            pillHeightDp = settings.pillHeightDp,
            hasCenterCutout = hasCenterCutout,
            cutoutWidthDp = cutoutW,
        )
        val clampedHorizontalOffsetDp = OverlayRotationCoordinator.clampHorizontalOffsetDp(
            horizontalOffsetDp = settings.horizontalOffsetDp,
            screenWidthDp = screenWidthDp,
            capsuleWidthDp = baseSpec.windowWidthDp,
        )
        val spec = CompactWindowMetrics.compute(
            screenWidthDp = screenWidthDp,
            tier = currentCompactTier,
            alignment = settings.alignment,
            horizontalOffsetDp = clampedHorizontalOffsetDp,
            hasSecondary = currentHasSecondary,
            scale = scale,
            pillHeightDp = settings.pillHeightDp,
            hasCenterCutout = hasCenterCutout,
            cutoutWidthDp = cutoutW,
        )

        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        if (!proxyActive) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            flags = flags or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        }

        val proxyGravity = when (settings.alignment) {
            0 -> Gravity.TOP or Gravity.START
            2 -> Gravity.TOP or Gravity.END
            else -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }

        return WindowManager.LayoutParams(
            spec.windowWidthPx(density, screenWidthPx),
            ((settings.pillHeightDp * scale + 12f) * density).roundToInt().coerceAtLeast(1),
            windowType,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = proxyGravity
            x = spec.windowOffsetXPx(density)
            y = ((topSpaceDp - 4).coerceAtLeast(0) * density).roundToInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                isFitInsetsIgnoringVisibility = true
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
            Intent(Settings.Panel.ACTION_VOLUME),
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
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

        /**
         * Reads live window bounds, density, rotation, orientation, and cutout metrics from
         * `WindowManager.currentWindowMetrics` (API 30+) or default `Display.getRealMetrics` (API 29).
         */
        fun readLiveDisplayGeometry(context: Context): OverlayDisplayGeometry {
            val wm = context.getSystemService(WindowManager::class.java)
            val dm = context.getSystemService(DisplayManager::class.java)
            val defaultDisplay = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            val resMetrics = context.resources.displayMetrics
            var widthPx = resMetrics.widthPixels.coerceAtLeast(1)
            var heightPx = resMetrics.heightPixels.coerceAtLeast(1)
            var density = resMetrics.density.takeIf { it.isFinite() && it > 0.25f } ?: 1f

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
                runCatching {
                    val bounds = wm.currentWindowMetrics.bounds
                    if (bounds.width() > 0 && bounds.height() > 0) {
                        widthPx = bounds.width()
                        heightPx = bounds.height()
                    }
                }
            } else if (defaultDisplay != null) {
                runCatching {
                    val real = DisplayMetrics()
                    @Suppress("DEPRECATION")
                    defaultDisplay.getRealMetrics(real)
                    if (real.widthPixels > 0 && real.heightPixels > 0) {
                        widthPx = real.widthPixels
                        heightPx = real.heightPixels
                        if (real.density > 0.25f) density = real.density
                    }
                }
            }

            val rotation = runCatching {
                defaultDisplay?.rotation
                    ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        context.display?.rotation
                    } else {
                        @Suppress("DEPRECATION")
                        wm?.defaultDisplay?.rotation
                    }
                    ?: Surface.ROTATION_0
            }.getOrDefault(Surface.ROTATION_0)

            val isLandscape = OverlayRotationCoordinator.resolveIsLandscape(
                widthPx = widthPx,
                heightPx = heightPx,
                configOrientation = context.resources.configuration.orientation,
                surfaceRotation = rotation,
            )

            val profile = runCatching { DeviceCutoutDetector.detect(context) }.getOrNull()
            return OverlayDisplayGeometry(
                widthPx = widthPx,
                heightPx = heightPx,
                density = density,
                rotation = rotation,
                isLandscape = isLandscape,
                statusBarHeightDp = profile?.statusBarHeightDp?.coerceAtLeast(0)
                    ?: IslandBus.statusBarHeightDp.value,
                cutoutBottomDp = profile?.cutoutBottomDp?.coerceAtLeast(0)
                    ?: IslandBus.cutoutBottomDp.value,
                cutoutWidthDp = profile?.cutoutWidthDp?.coerceAtLeast(0)
                    ?: IslandBus.cutoutWidthDp.value,
                cutoutPosition = profile?.cutoutPosition ?: IslandBus.cutoutPosition.value,
            )
        }
    }
}
