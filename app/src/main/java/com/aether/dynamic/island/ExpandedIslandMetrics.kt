package com.aether.dynamic.island

import kotlin.math.roundToInt

/** Dedicated activity presentation category for responsive Expanded Dynamic Island sizing and layout. */
enum class ExpandedActivityCategory {
    COMPACT_EVENT,
    NOTIFICATION,
    MEDIA,
    TIMER,
    STOPWATCH,
    CALL,
    NAVIGATION,
    DOWNLOAD,
    RECORDING,
    PERSISTENT,
    IDLE_HUB,
}

/** Computed floating capsule geometry ensuring Expanded Dynamic Island never degrades into a full-screen banner. */
data class ExpandedIslandGeometry(
    val targetWidthDp: Int,
    val sideMarginDp: Int,
    val topOffsetDp: Int,
    val topCornerRadiusDp: Int,
    val bottomCornerRadiusDp: Int,
    val contentTopPadDp: Int,
    val contentHorizontalPadDp: Int,
    val contentBottomPadDp: Int,
    val maxHeightDp: Int,
)

/** Pure JVM-testable responsive geometry calculator for Expanded Dynamic Island capsules. */
object ExpandedIslandMetrics {

    fun categoryFor(item: IslandItem): ExpandedActivityCategory = when (item) {
        is IslandItem.MusicItem -> ExpandedActivityCategory.MEDIA
        is IslandItem.NotificationItem -> ExpandedActivityCategory.NOTIFICATION
        is IslandItem.CallItem -> ExpandedActivityCategory.CALL
        is IslandItem.TimerItem -> if (item.isCountDown) {
            ExpandedActivityCategory.TIMER
        } else {
            ExpandedActivityCategory.STOPWATCH
        }
        is IslandItem.NavigationItem -> ExpandedActivityCategory.NAVIGATION
        is IslandItem.RecordingItem -> ExpandedActivityCategory.RECORDING
        is IslandItem.DownloadItem -> ExpandedActivityCategory.DOWNLOAD
        is IslandItem.LiveOngoingItem -> ExpandedActivityCategory.PERSISTENT
        is IslandItem.SystemEventItem -> when (item.event) {
            is SystemEvent.Charging, is SystemEvent.BluetoothAudio,
            is SystemEvent.RingerMode, is SystemEvent.TimerDone,
            -> ExpandedActivityCategory.COMPACT_EVENT
        }
        is IslandItem.IdleItem -> ExpandedActivityCategory.IDLE_HUB
    }

    /**
     * Computes floating capsule dimensions across phones, foldables, tablets, and landscape windows.
     * - Phones (`< 600dp`): centered capsule with `>= 12dp` side margins, capped at `404dp`.
     * - Tablets / Landscape (`>= 600dp`): floating `336–440dp` capsule (`456dp` max for large font scale)
     *   with `>= 24dp` side margins — never stretches into a full-width notification banner.
     * - Corners always stay smooth floating superellipse (`36–38dp`), never flattened to `0dp`.
     */
    fun compute(
        windowWidthDp: Int,
        windowHeightDp: Int,
        fontScale: Float,
        category: ExpandedActivityCategory,
        hasDualActivity: Boolean,
        isLandscape: Boolean,
        statusBarHeightDp: Int,
        cutoutBottomDp: Int,
        cutoutWidthDp: Int,
        userTopOffsetDp: Int,
        fillStatusBarGap: Boolean,
    ): ExpandedIslandGeometry {
        val safeW = windowWidthDp.coerceAtLeast(320)
        val safeH = windowHeightDp.coerceAtLeast(320)
        val safeFont = fontScale.takeIf { it.isFinite() }?.coerceIn(0.85f, 1.5f) ?: 1.0f

        val baseDesired = when (category) {
            ExpandedActivityCategory.COMPACT_EVENT -> 342
            ExpandedActivityCategory.NOTIFICATION,
            ExpandedActivityCategory.DOWNLOAD,
            ExpandedActivityCategory.PERSISTENT,
            -> 368
            ExpandedActivityCategory.MEDIA,
            ExpandedActivityCategory.TIMER,
            ExpandedActivityCategory.STOPWATCH,
            ExpandedActivityCategory.CALL,
            ExpandedActivityCategory.NAVIGATION,
            ExpandedActivityCategory.RECORDING,
            ExpandedActivityCategory.IDLE_HUB,
            -> 394
        }
        val dualBump = if (hasDualActivity) 16 else 0
        val fontBump = (((safeFont - 1.0f).coerceAtLeast(0f)) * 76f).roundToInt().coerceIn(0, 40)
        val desired = baseDesired + dualBump + fontBump

        val isTabletOrWide = safeW >= 600
        val sideMarginDp = if (isTabletOrWide) 24 else 12
        val targetWidthDp = if (isTabletOrWide) {
            val maxCap = if (safeFont > 1.2f) 456 else 440
            desired.coerceIn(336, minOf(maxCap, (safeW - sideMarginDp * 2).coerceAtLeast(336)))
        } else {
            val maxPhoneW = (safeW - sideMarginDp * 2).coerceAtLeast(296)
            desired.coerceIn(minOf(304, maxPhoneW), minOf(404, maxPhoneW))
        }

        val topOffsetDp = OverlayRotationCoordinator.resolveSafeTopOffsetDp(
            userTopOffsetDp = userTopOffsetDp,
            statusBarHeightDp = statusBarHeightDp,
            cutoutBottomDp = cutoutBottomDp,
            expanded = true,
            fillStatusBarGap = fillStatusBarGap,
        )

        val effectiveCutoutBottom = maxOf(
            cutoutBottomDp.coerceAtLeast(0),
            if (cutoutWidthDp > 0) statusBarHeightDp.coerceAtLeast(0) else 0,
        )
        val contentTopPadDp = when {
            effectiveCutoutBottom > 0 -> ((effectiveCutoutBottom - topOffsetDp) + 12).coerceIn(18, 56)
            fillStatusBarGap -> maxOf((statusBarHeightDp * 0.60f).roundToInt(), 18).coerceIn(18, 44)
            else -> 18
        }
        val contentHorizontalPadDp = if (targetWidthDp < 340) 16 else 18
        val contentBottomPadDp = if (isLandscape && safeH < 480) 14 else 18
        val maxHeightDp = (safeH - topOffsetDp - 24).coerceIn(220, 420)

        return ExpandedIslandGeometry(
            targetWidthDp = targetWidthDp,
            sideMarginDp = sideMarginDp,
            topOffsetDp = topOffsetDp,
            topCornerRadiusDp = 36,
            bottomCornerRadiusDp = 38,
            contentTopPadDp = contentTopPadDp,
            contentHorizontalPadDp = contentHorizontalPadDp,
            contentBottomPadDp = contentBottomPadDp,
            maxHeightDp = maxHeightDp,
        )
    }
}
