package com.aether.dynamic

import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.island.ExpandedActivityCategory
import com.aether.dynamic.island.ExpandedIslandMetrics
import com.aether.dynamic.island.IslandItem
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.island.NotificationActivity
import com.aether.dynamic.island.SystemEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandedIslandMetricsTest {

    @Test fun categoryForDistinguishesCountdownStopwatchNavAndPersistent() {
        val dummyNotif = NotificationActivity(
            key = "k",
            packageName = "p",
            appLabel = "App",
            kind = ActivityKind.NOTIFICATION,
            title = "T",
            text = "B",
        )
        assertEquals(
            ExpandedActivityCategory.TIMER,
            ExpandedIslandMetrics.categoryFor(
                IslandItem.TimerItem(id = "t1", remainingMs = 60_000L, totalMs = 120_000L, label = "T", isPaused = false, isCountDown = true)
            ),
        )
        assertEquals(
            ExpandedActivityCategory.STOPWATCH,
            ExpandedIslandMetrics.categoryFor(
                IslandItem.TimerItem(id = "t2", remainingMs = 12_345L, totalMs = 0L, label = "SW", isPaused = false, isCountDown = false)
            ),
        )
        assertEquals(ExpandedActivityCategory.NAVIGATION, ExpandedIslandMetrics.categoryFor(IslandItem.NavigationItem(dummyNotif)))
        assertEquals(ExpandedActivityCategory.PERSISTENT, ExpandedIslandMetrics.categoryFor(IslandItem.LiveOngoingItem(dummyNotif)))
        assertEquals(ExpandedActivityCategory.MEDIA, ExpandedIslandMetrics.categoryFor(IslandItem.MusicItem(MediaState())))
        assertEquals(
            ExpandedActivityCategory.COMPACT_EVENT,
            ExpandedIslandMetrics.categoryFor(
                IslandItem.SystemEventItem(
                    event = SystemEvent.Charging(percent = 85, plugged = true, expiresAtMillis = 0L),
                    accentColor = 0xFF30D158.toInt(),
                )
            ),
        )
    }

    @Test fun tabletPortraitAndLandscapeStayFloatingNeverFullWidthBanner() {
        for (category in ExpandedActivityCategory.entries) {
            val portraitTab = ExpandedIslandMetrics.compute(
                windowWidthDp = 800,
                windowHeightDp = 1340,
                fontScale = 1.0f,
                category = category,
                hasDualActivity = true,
                isLandscape = false,
                statusBarHeightDp = 28,
                cutoutBottomDp = 0,
                cutoutWidthDp = 0,
                userTopOffsetDp = 10,
                fillStatusBarGap = true,
            )
            assertTrue("Tab A9+ portrait width too large for $category: ${portraitTab.targetWidthDp}", portraitTab.targetWidthDp in 336..440)
            assertTrue("Tab A9+ portrait must keep >= 24dp margin", portraitTab.sideMarginDp >= 24)
            assertTrue("Corners must never flatten to 0dp even with fillStatusBarGap", portraitTab.topCornerRadiusDp >= 30)
            assertTrue("Bottom corners must remain rounded", portraitTab.bottomCornerRadiusDp >= 30)

            val landscapeTab = ExpandedIslandMetrics.compute(
                windowWidthDp = 1340,
                windowHeightDp = 800,
                fontScale = 1.0f,
                category = category,
                hasDualActivity = true,
                isLandscape = true,
                statusBarHeightDp = 28,
                cutoutBottomDp = 0,
                cutoutWidthDp = 0,
                userTopOffsetDp = 10,
                fillStatusBarGap = false,
            )
            assertTrue("Tab A9+ landscape must never stretch full width: ${landscapeTab.targetWidthDp}", landscapeTab.targetWidthDp in 336..440)
            assertTrue(landscapeTab.targetWidthDp <= 1340 - 48)
        }
    }

    @Test fun phonesSplitScreenAndLargeFontScaleRemainBounded() {
        val compactPhone = ExpandedIslandMetrics.compute(
            windowWidthDp = 360,
            windowHeightDp = 800,
            fontScale = 1.0f,
            category = ExpandedActivityCategory.MEDIA,
            hasDualActivity = false,
            isLandscape = false,
            statusBarHeightDp = 36,
            cutoutBottomDp = 34,
            cutoutWidthDp = 24,
            userTopOffsetDp = 8,
            fillStatusBarGap = true,
        )
        assertTrue(compactPhone.targetWidthDp <= 360 - 24)
        assertTrue(compactPhone.sideMarginDp >= 12)
        assertTrue("Content top padding must clear cutout", compactPhone.contentTopPadDp >= 18)

        val splitScreen = ExpandedIslandMetrics.compute(
            windowWidthDp = 320,
            windowHeightDp = 640,
            fontScale = 1.0f,
            category = ExpandedActivityCategory.NOTIFICATION,
            hasDualActivity = false,
            isLandscape = false,
            statusBarHeightDp = 24,
            cutoutBottomDp = 0,
            cutoutWidthDp = 0,
            userTopOffsetDp = 8,
            fillStatusBarGap = false,
        )
        assertTrue(splitScreen.targetWidthDp in 296..(320 - 24))

        val largeFontTab = ExpandedIslandMetrics.compute(
            windowWidthDp = 800,
            windowHeightDp = 1200,
            fontScale = 1.3f,
            category = ExpandedActivityCategory.MEDIA,
            hasDualActivity = true,
            isLandscape = false,
            statusBarHeightDp = 28,
            cutoutBottomDp = 0,
            cutoutWidthDp = 0,
            userTopOffsetDp = 10,
            fillStatusBarGap = false,
        )
        assertTrue(largeFontTab.targetWidthDp in 394..456)

        val phoneLandscape = ExpandedIslandMetrics.compute(
            windowWidthDp = 800,
            windowHeightDp = 390,
            fontScale = 1.0f,
            category = ExpandedActivityCategory.MEDIA,
            hasDualActivity = false,
            isLandscape = true,
            statusBarHeightDp = 24,
            cutoutBottomDp = 0,
            cutoutWidthDp = 0,
            userTopOffsetDp = 8,
            fillStatusBarGap = false,
        )
        assertTrue("maxHeightDp must fit inside landscape viewport", phoneLandscape.maxHeightDp <= 390 - 24)
    }

    @Test fun expandedTopClearancePreventsTightTopEdgeClipping() {
        val tabletPortrait = ExpandedIslandMetrics.compute(
            windowWidthDp = 800,
            windowHeightDp = 1280,
            fontScale = 1.0f,
            category = ExpandedActivityCategory.MEDIA,
            hasDualActivity = true,
            isLandscape = false,
            statusBarHeightDp = 28,
            cutoutBottomDp = 0,
            cutoutWidthDp = 0,
            userTopOffsetDp = 10,
            fillStatusBarGap = true,
        )
        assertTrue("Bezel tablet topOffsetDp must stay >= 12dp, got ${tabletPortrait.topOffsetDp}", tabletPortrait.topOffsetDp >= 12)

        val tabletLandscape = ExpandedIslandMetrics.compute(
            windowWidthDp = 1280,
            windowHeightDp = 800,
            fontScale = 1.0f,
            category = ExpandedActivityCategory.NOTIFICATION,
            hasDualActivity = false,
            isLandscape = true,
            statusBarHeightDp = 28,
            cutoutBottomDp = 0,
            cutoutWidthDp = 0,
            userTopOffsetDp = 0,
            fillStatusBarGap = true,
        )
        assertTrue("Bezel tablet landscape topOffsetDp must stay >= 12dp, got ${tabletLandscape.topOffsetDp}", tabletLandscape.topOffsetDp >= 12)

        val cutoutPhone = ExpandedIslandMetrics.compute(
            windowWidthDp = 390,
            windowHeightDp = 844,
            fontScale = 1.0f,
            category = ExpandedActivityCategory.MEDIA,
            hasDualActivity = false,
            isLandscape = false,
            statusBarHeightDp = 36,
            cutoutBottomDp = 34,
            cutoutWidthDp = 24,
            userTopOffsetDp = 4,
            fillStatusBarGap = true,
        )
        assertTrue("Cutout phone topOffsetDp must stay >= 10dp, got ${cutoutPhone.topOffsetDp}", cutoutPhone.topOffsetDp >= 10)
    }
}
