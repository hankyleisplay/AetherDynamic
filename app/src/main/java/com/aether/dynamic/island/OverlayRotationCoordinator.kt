package com.aether.dynamic.island

import android.content.res.Configuration
import android.view.Surface
import kotlin.math.roundToInt

/**
 * Immutable live display geometry snapshot sourced from `WindowManager.currentWindowMetrics`
 * (API 30+) or default `Display` real metrics (API 29) and cutout detection.
 */
data class OverlayDisplayGeometry(
    val widthPx: Int = 1080,
    val heightPx: Int = 2400,
    val density: Float = 3f,
    val rotation: Int = Surface.ROTATION_0,
    val isLandscape: Boolean = false,
    val statusBarHeightDp: Int = 32,
    val cutoutBottomDp: Int = 0,
    val cutoutWidthDp: Int = 0,
    val cutoutPosition: CutoutPosition = CutoutPosition.CENTER_PUNCH,
) {
    val safeDensity: Float get() = density.takeIf { it.isFinite() && it > 0.25f } ?: 1f
    val widthDp: Int get() = (widthPx.coerceAtLeast(1) / safeDensity).roundToInt().coerceAtLeast(320)
    val heightDp: Int get() = (heightPx.coerceAtLeast(1) / safeDensity).roundToInt().coerceAtLeast(320)
}

/**
 * Synchronous overlay visibility & interaction snapshot computed outside Compose so
 * `WindowManager` `View.GONE` / `View.VISIBLE` transitions can never deadlock with `Recomposer`.
 */
data class OverlaySyncState(
    val snapshot: IslandEngineSnapshot,
    val hostVisible: Boolean,
    val enabled: Boolean,
) {
    val effectiveVisible: Boolean
        get() = hostVisible && enabled && !snapshot.shouldHideOverlay

    val effectiveExpanded: Boolean
        get() = effectiveVisible && snapshot.effectiveExpanded

    val quickReplyOpen: Boolean
        get() = effectiveVisible && snapshot.quickReplyOpen

    val proxyActive: Boolean
        get() = effectiveVisible && !snapshot.effectiveExpanded && !snapshot.quickReplyOpen
}

/** Pure JVM-testable coordination helpers for overlay rotation and lifecycle recovery. */
object OverlayRotationCoordinator {

    /**
     * Resolves landscape orientation preferring live pixel bounds over potentially stale
     * service `Configuration` values, falling back to config orientation or surface rotation.
     */
    fun resolveIsLandscape(
        widthPx: Int,
        heightPx: Int,
        configOrientation: Int,
        surfaceRotation: Int,
    ): Boolean {
        if (widthPx > 0 && heightPx > 0 && widthPx != heightPx) {
            return widthPx > heightPx
        }
        if (configOrientation == Configuration.ORIENTATION_LANDSCAPE) return true
        if (configOrientation == Configuration.ORIENTATION_PORTRAIT) return false
        return surfaceRotation == Surface.ROTATION_90 || surfaceRotation == Surface.ROTATION_270
    }

    /** Evaluates overlay visibility and layout mode synchronously from live bus state. */
    fun evaluateSync(
        input: IslandEngineInput,
        hostVisible: Boolean,
    ): OverlaySyncState = OverlaySyncState(
        snapshot = IslandEngine.evaluate(input),
        hostVisible = hostVisible,
        enabled = input.settings.enabled,
    )

    /** Returns true when the controller believes it is attached but either OS window detached. */
    fun needsReattach(
        shouldBeAttached: Boolean,
        visualAttached: Boolean,
        proxyAttached: Boolean,
    ): Boolean = shouldBeAttached && (!visualAttached || !proxyAttached)

    /** Visual window layout signature including rotation & pixel dimensions to force rotation updates. */
    fun buildVisualSignature(
        width: Int,
        height: Int,
        x: Int,
        y: Int,
        gravity: Int,
        flags: Int,
        visible: Boolean,
        geometry: OverlayDisplayGeometry,
    ): String = buildString(96) {
        append(width).append('|').append(height).append('|')
        append(x).append('|').append(y).append('|')
        append(gravity).append('|').append(flags).append('|')
        append(visible).append('|')
        append(geometry.rotation).append('|')
        append(geometry.widthPx).append('x').append(geometry.heightPx).append('|')
        append(geometry.isLandscape)
    }

    /** Collapsed touch proxy window layout signature including rotation & pixel dimensions. */
    fun buildProxySignature(
        width: Int,
        height: Int,
        x: Int,
        y: Int,
        gravity: Int,
        flags: Int,
        proxyActive: Boolean,
        expanded: Boolean,
        geometry: OverlayDisplayGeometry,
    ): String = buildString(96) {
        append(width).append('|').append(height).append('|')
        append(x).append('|').append(y).append('|')
        append(gravity).append('|').append(flags).append('|')
        append(proxyActive).append('|').append(expanded).append('|')
        append(geometry.rotation).append('|')
        append(geometry.widthPx).append('x').append(geometry.heightPx).append('|')
        append(geometry.isLandscape)
    }
}
