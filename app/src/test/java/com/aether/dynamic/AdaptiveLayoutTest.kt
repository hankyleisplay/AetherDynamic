package com.aether.dynamic

import com.aether.dynamic.ui.AdaptiveLayoutSpec
import com.aether.dynamic.ui.NavigationChrome
import com.aether.dynamic.ui.WindowWidthClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun galaxyTabA9PlusPortraitAlwaysUsesNavRailAndSingleColumn() {
        // Samsung Galaxy Tab A9+ (1920x1200 px) across common Android density overrides:
        // 213dpi -> 900x1440dp, 240dpi -> 800x1280dp, 280dpi -> 685x1097dp
        listOf(
            900f to 1440f,
            800f to 1280f,
            685f to 1097f,
        ).forEach { (w, h) ->
            val spec = AdaptiveLayoutSpec.resolve(windowWidthDp = w, windowHeightDp = h, fontScale = 1f)
            assertEquals("Expected NAV_RAIL at ${w}x${h}dp", NavigationChrome.NAV_RAIL, spec.navigationChrome)
            assertFalse("Tab A9+ Portrait ${w}x${h}dp must stay single-column", spec.useTwoColumns)
        }
    }

    @Test
    fun galaxyTabA9PlusLandscapeUsesNavRailAndTwoColumns() {
        listOf(
            1440f to 900f,
            1280f to 800f,
            1097f to 685f,
        ).forEach { (w, h) ->
            val spec = AdaptiveLayoutSpec.resolve(windowWidthDp = w, windowHeightDp = h, fontScale = 1f)
            assertEquals(WindowWidthClass.EXPANDED, spec.widthClass)
            assertEquals(NavigationChrome.NAV_RAIL, spec.navigationChrome)
            assertTrue("Tab A9+ Landscape ${w}x${h}dp should use two columns", spec.useTwoColumns)
        }
    }

    @Test
    fun standardPhonesUseBottomBarAndSingleColumn() {
        listOf(
            360f to 800f,
            384f to 854f,
            412f to 915f,
        ).forEach { (w, h) ->
            val spec = AdaptiveLayoutSpec.resolve(windowWidthDp = w, windowHeightDp = h, fontScale = 1f)
            assertEquals(WindowWidthClass.COMPACT, spec.widthClass)
            assertEquals(NavigationChrome.BOTTOM_BAR, spec.navigationChrome)
            assertFalse(spec.useTwoColumns)
            assertEquals(0f, spec.navRailWidthDp, 0.001f)
        }
    }

    @Test
    fun largeAccessibilityFontScaleFallsBackToSingleColumn() {
        val spec = AdaptiveLayoutSpec.resolve(windowWidthDp = 1097f, windowHeightDp = 685f, fontScale = 1.35f)
        assertEquals(NavigationChrome.NAV_RAIL, spec.navigationChrome)
        assertFalse("Large fontScale should drop back to single column", spec.useTwoColumns)
    }

    @Test
    fun invalidDimensionsSafelyDefaultToPhoneSpec() {
        val spec = AdaptiveLayoutSpec.resolve(windowWidthDp = Float.NaN, windowHeightDp = -10f, fontScale = Float.NaN)
        assertEquals(NavigationChrome.BOTTOM_BAR, spec.navigationChrome)
        assertFalse(spec.useTwoColumns)
    }
}
