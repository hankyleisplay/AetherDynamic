package com.aether.dynamic

import com.aether.dynamic.ui.AdaptiveLayoutSpec
import com.aether.dynamic.ui.NavigationChrome
import com.aether.dynamic.ui.NavigationSidebarMode
import com.aether.dynamic.ui.NavigationSidebarSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationSidebarTest {

    @Test
    fun sidebarWidthsAndTransitionsCoverAllThreeModes() {
        assertEquals(212f, NavigationSidebarSpec.widthDp(NavigationSidebarMode.EXPANDED), 0.001f)
        assertEquals(76f, NavigationSidebarSpec.widthDp(NavigationSidebarMode.COMPACT), 0.001f)
        assertEquals(0f, NavigationSidebarSpec.widthDp(NavigationSidebarMode.COLLAPSED), 0.001f)

        assertEquals(16f, NavigationSidebarSpec.outerGutterDp(NavigationSidebarMode.EXPANDED), 0.001f)
        assertEquals(16f, NavigationSidebarSpec.outerGutterDp(NavigationSidebarMode.COMPACT), 0.001f)
        assertEquals(0f, NavigationSidebarSpec.outerGutterDp(NavigationSidebarMode.COLLAPSED), 0.001f)

        assertEquals(NavigationSidebarMode.COMPACT, NavigationSidebarSpec.collapseStep(NavigationSidebarMode.EXPANDED))
        assertEquals(NavigationSidebarMode.COLLAPSED, NavigationSidebarSpec.collapseStep(NavigationSidebarMode.COMPACT))
        assertEquals(NavigationSidebarMode.COLLAPSED, NavigationSidebarSpec.collapseStep(NavigationSidebarMode.COLLAPSED))

        assertEquals(NavigationSidebarMode.COMPACT, NavigationSidebarSpec.expandStep(NavigationSidebarMode.COLLAPSED))
        assertEquals(NavigationSidebarMode.EXPANDED, NavigationSidebarSpec.expandStep(NavigationSidebarMode.COMPACT))
        assertEquals(NavigationSidebarMode.EXPANDED, NavigationSidebarSpec.expandStep(NavigationSidebarMode.EXPANDED))

        assertEquals(NavigationSidebarMode.COMPACT, NavigationSidebarSpec.cycleMode(NavigationSidebarMode.EXPANDED))
        assertEquals(NavigationSidebarMode.COLLAPSED, NavigationSidebarSpec.cycleMode(NavigationSidebarMode.COMPACT))
        assertEquals(NavigationSidebarMode.EXPANDED, NavigationSidebarSpec.cycleMode(NavigationSidebarMode.COLLAPSED))
    }

    @Test
    fun parseModeHandlesCaseWhitespaceNullAndUnknownValues() {
        assertEquals(NavigationSidebarMode.EXPANDED, NavigationSidebarSpec.parseMode("EXPANDED"))
        assertEquals(NavigationSidebarMode.EXPANDED, NavigationSidebarSpec.parseMode("  expanded "))
        assertEquals(NavigationSidebarMode.COLLAPSED, NavigationSidebarSpec.parseMode("collapsed"))
        assertEquals(NavigationSidebarMode.COMPACT, NavigationSidebarSpec.parseMode("compact"))
        assertEquals(NavigationSidebarMode.COMPACT, NavigationSidebarSpec.parseMode(null))
        assertEquals(NavigationSidebarMode.COMPACT, NavigationSidebarSpec.parseMode(""))
        assertEquals(NavigationSidebarMode.COMPACT, NavigationSidebarSpec.parseMode("UNKNOWN_MODE"))
    }

    @Test
    fun collapsedSidebarReclaimsFullContentWidthAcrossTabletAndSplitScreen() {
        val tabLandExpanded = AdaptiveLayoutSpec.resolve(1280f, 800f, 1f, NavigationSidebarMode.EXPANDED)
        val tabLandCompact = AdaptiveLayoutSpec.resolve(1280f, 800f, 1f, NavigationSidebarMode.COMPACT)
        val tabLandCollapsed = AdaptiveLayoutSpec.resolve(1280f, 800f, 1f, NavigationSidebarMode.COLLAPSED)

        assertEquals(NavigationChrome.NAV_RAIL, tabLandExpanded.navigationChrome)
        assertEquals(212f, tabLandExpanded.navRailWidthDp, 0.001f)
        assertEquals(1280f - 228f, tabLandExpanded.availableContentWidthDp, 0.001f)
        assertTrue(tabLandExpanded.useTwoColumns)

        assertEquals(76f, tabLandCompact.navRailWidthDp, 0.001f)
        assertEquals(1280f - 92f, tabLandCompact.availableContentWidthDp, 0.001f)
        assertTrue(tabLandCompact.useTwoColumns)

        assertEquals(0f, tabLandCollapsed.navRailWidthDp, 0.001f)
        assertEquals(1280f, tabLandCollapsed.availableContentWidthDp, 0.001f)
        assertTrue(tabLandCollapsed.maxTwoColumnWidthDp > tabLandCompact.maxTwoColumnWidthDp)
        assertTrue(tabLandCollapsed.maxSingleColumnWidthDp > tabLandCompact.maxSingleColumnWidthDp)

        val tabPortCollapsed = AdaptiveLayoutSpec.resolve(800f, 1280f, 1f, NavigationSidebarMode.COLLAPSED)
        assertEquals(NavigationChrome.NAV_RAIL, tabPortCollapsed.navigationChrome)
        assertEquals(800f, tabPortCollapsed.availableContentWidthDp, 0.001f)
        assertFalse(tabPortCollapsed.useTwoColumns)

        val splitCollapsed = AdaptiveLayoutSpec.resolve(640f, 800f, 1f, NavigationSidebarMode.COLLAPSED)
        assertEquals(NavigationChrome.NAV_RAIL, splitCollapsed.navigationChrome)
        assertEquals(640f, splitCollapsed.availableContentWidthDp, 0.001f)

        val phoneExpanded = AdaptiveLayoutSpec.resolve(412f, 915f, 1f, NavigationSidebarMode.EXPANDED)
        assertEquals(NavigationChrome.BOTTOM_BAR, phoneExpanded.navigationChrome)
        assertEquals(0f, phoneExpanded.navRailWidthDp, 0.001f)
        assertEquals(412f, phoneExpanded.availableContentWidthDp, 0.001f)
    }
}
