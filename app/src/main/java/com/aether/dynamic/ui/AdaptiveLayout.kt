package com.aether.dynamic.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/** Window width size class matching standard responsive breakpoints. */
enum class WindowWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

/** Adaptive navigation chrome selected solely from available window width. */
enum class NavigationChrome {
    BOTTOM_BAR,
    NAV_RAIL,
}

/**
 * Pure JVM-testable layout specification computed from actual window bounds and font scale.
 * Never branches on hardware device category — prevents cramped two-column tablet portrait views.
 */
@Immutable
data class AdaptiveLayoutSpec(
    val windowWidthDp: Float,
    val windowHeightDp: Float,
    val fontScale: Float,
    val widthClass: WindowWidthClass,
    val navigationChrome: NavigationChrome,
    val sidebarMode: NavigationSidebarMode,
    val navRailWidthDp: Float,
    val availableContentWidthDp: Float,
    val effectiveContentWidthDp: Float,
    val useTwoColumns: Boolean,
    val maxSingleColumnWidthDp: Float,
    val maxTwoColumnWidthDp: Float,
    val horizontalPaddingDp: Float,
) {
    companion object {
        const val MEDIUM_MIN_WIDTH_DP = 600f
        const val EXPANDED_MIN_WIDTH_DP = 840f
        const val RAIL_WIDTH_DP = NavigationSidebarSpec.COMPACT_WIDTH_DP
        const val RAIL_OUTER_GUTTER_DP = NavigationSidebarSpec.OUTER_GUTTER_DP
        const val TWO_COLUMN_MIN_WINDOW_DP = 900f
        const val TWO_COLUMN_MIN_EFFECTIVE_CONTENT_DP = 820f

        fun resolve(
            windowWidthDp: Float,
            windowHeightDp: Float,
            fontScale: Float = 1f,
            sidebarMode: NavigationSidebarMode = NavigationSidebarMode.COMPACT,
        ): AdaptiveLayoutSpec {
            val safeWidth = if (windowWidthDp.isFinite() && windowWidthDp > 0f) windowWidthDp else 412f
            val safeHeight = if (windowHeightDp.isFinite() && windowHeightDp > 0f) windowHeightDp else 915f
            val safeFontScale = if (fontScale.isFinite()) fontScale.coerceIn(0.85f, 1.8f) else 1f

            val widthClass = when {
                safeWidth >= EXPANDED_MIN_WIDTH_DP -> WindowWidthClass.EXPANDED
                safeWidth >= MEDIUM_MIN_WIDTH_DP -> WindowWidthClass.MEDIUM
                else -> WindowWidthClass.COMPACT
            }
            val chrome = if (widthClass == WindowWidthClass.COMPACT) {
                NavigationChrome.BOTTOM_BAR
            } else {
                NavigationChrome.NAV_RAIL
            }
            val railWidth = if (chrome == NavigationChrome.NAV_RAIL) {
                NavigationSidebarSpec.widthDp(sidebarMode)
            } else {
                0f
            }
            val gutter = if (chrome == NavigationChrome.NAV_RAIL) {
                NavigationSidebarSpec.outerGutterDp(sidebarMode)
            } else {
                0f
            }
            val available = (safeWidth - (railWidth + gutter)).coerceAtLeast(240f)
            val effective = available / safeFontScale.coerceIn(1f, 1.35f)

            // Galaxy Tab A9+ Portrait (685–900dp) stays single-column for comfortable CJK reading;
            // Tab A9+ Landscape (1097–1440dp) smoothly upgrades to balanced two columns.
            val useTwoColumns = safeWidth >= TWO_COLUMN_MIN_WINDOW_DP &&
                effective >= TWO_COLUMN_MIN_EFFECTIVE_CONTENT_DP

            val isCollapsedRail = chrome == NavigationChrome.NAV_RAIL && sidebarMode == NavigationSidebarMode.COLLAPSED
            return AdaptiveLayoutSpec(
                windowWidthDp = safeWidth,
                windowHeightDp = safeHeight,
                fontScale = safeFontScale,
                widthClass = widthClass,
                navigationChrome = chrome,
                sidebarMode = sidebarMode,
                navRailWidthDp = railWidth,
                availableContentWidthDp = available,
                effectiveContentWidthDp = effective,
                useTwoColumns = useTwoColumns,
                maxSingleColumnWidthDp = if (isCollapsedRail) 860f else 700f,
                maxTwoColumnWidthDp = if (isCollapsedRail) 1320f else 1160f,
                horizontalPaddingDp = if (widthClass == WindowWidthClass.COMPACT) 16f else 22f,
            )
        }
    }
}

val LocalAdaptiveLayout = staticCompositionLocalOf {
    AdaptiveLayoutSpec.resolve(412f, 915f, 1f)
}
