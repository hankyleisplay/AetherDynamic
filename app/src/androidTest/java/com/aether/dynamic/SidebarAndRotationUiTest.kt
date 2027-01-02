package com.aether.dynamic

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.island.AppLanguage
import com.aether.dynamic.island.IslandCapsule
import com.aether.dynamic.island.IslandDisplayState
import com.aether.dynamic.island.IslandItem
import com.aether.dynamic.island.IslandPhase
import com.aether.dynamic.island.IslandSettings
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.island.NotificationActivity
import com.aether.dynamic.ui.AetherDynamicTheme
import com.aether.dynamic.ui.LiquidGlassNavigationSidebar
import com.aether.dynamic.ui.LiquidGlassSidebarExpandHandle
import com.aether.dynamic.ui.NavTabSpec
import com.aether.dynamic.ui.NavigationSidebarMode
import com.aether.dynamic.ui.Strings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI instrumentation tests covering:
 * - Dynamic Island phase visibility (`IDLE`, `COMPACT`, `DUAL_ACTIVITY`, `EXPANDED`) & `PhaseTransitionTracker`
 * - Portrait and landscape `IslandCapsule` geometry without overflow/crash
 * - Collapsible `LiquidGlassNavigationSidebar` 3-mode cycle
 */
@RunWith(AndroidJUnit4::class)
class SidebarAndRotationUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun islandCapsuleReportsPhaseTransitionsAcrossStatesAndOrientations() {
        val observed = mutableListOf<IslandPhase>()
        val media = IslandItem.MusicItem(
            MediaState(packageName = "com.example.music", title = "Horizon", artist = "Aether", isPlaying = true, durationMs = 180_000L),
        )
        val notif = IslandItem.NotificationItem(
            NotificationActivity(
                key = "n1",
                packageName = "com.example.chat",
                appLabel = "Chat",
                kind = ActivityKind.NOTIFICATION,
                title = "Alex",
                text = "Hello",
                postedAtMillis = 1_000_000L,
            ),
        )

        var displayState by mutableStateOf(
            IslandDisplayState(true, IslandItem.IdleItem, null, listOf(IslandItem.IdleItem), 0, false, 0),
        )
        var expanded by mutableStateOf(false)
        var landscape by mutableStateOf(false)
        var winW by mutableStateOf(412)
        var winH by mutableStateOf(915)

        composeRule.setContent {
            AetherDynamicTheme {
                IslandCapsule(
                    displayState = displayState,
                    settings = IslandSettings(language = AppLanguage.EN),
                    expanded = expanded,
                    batteryPercent = 82,
                    isCharging = false,
                    isLocked = false,
                    nowMillis = 1_005_000L,
                    useLiveLeafClocks = false,
                    quickReplyKey = null,
                    flashlightOn = false,
                    windowWidthDp = winW,
                    windowHeightDp = winH,
                    isLandscape = landscape,
                    onObservedPhaseChanged = { observed.add(it) },
                    onTapPrimary = {},
                    onLongPressPrimary = {},
                    onTapSecondary = {},
                    onSwipeCycle = {},
                    onSwipeDismiss = {},
                    onCollapse = {},
                    onOpenApp = {},
                    onPlayPause = {},
                    onNext = {},
                    onPrevious = {},
                    onSeekTo = {},
                    onPauseResumeTimer = {},
                    onAddMinuteTimer = {},
                    onCancelTimer = {},
                    onTriggerAction = { _, _ -> },
                    onSendQuickReply = { _, _, _ -> },
                    onOpenQuickReply = {},
                    onCloseQuickReply = {},
                    onLaunchPackage = {},
                    onToggleFlashlight = {},
                    onQuickStartTimer = {},
                    onOpenSettings = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            displayState = IslandDisplayState(true, media, null, listOf(media), 0, false, 0)
        }
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            displayState = IslandDisplayState(true, media, notif, listOf(media, notif), 0, false, 1)
        }
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            expanded = true
            landscape = true
            winW = 915
            winH = 412
        }
        composeRule.waitForIdle()

        assertTrue("Expected PhaseTransitionTracker to emit phases", observed.isNotEmpty())
        assertTrue(
            "Expected TRANSITIONING or final EXPANDED phase to be observed: $observed",
            observed.contains(IslandPhase.TRANSITIONING) || observed.last() == IslandPhase.EXPANDED,
        )
    }

    @Test
    fun sidebarCyclesExpandedCompactCollapsedAndBack() {
        val strings = Strings.of(AppLanguage.EN)
        var mode by mutableStateOf(NavigationSidebarMode.EXPANDED)
        val tabs = listOf(
            NavTabSpec("home", Icons.Filled.Home, "Home"),
            NavTabSpec("look", Icons.Filled.Palette, "Appearance"),
        )

        composeRule.setContent {
            AetherDynamicTheme {
                if (mode == NavigationSidebarMode.COLLAPSED) {
                    LiquidGlassSidebarExpandHandle(
                        strings = strings,
                        onExpand = { mode = NavigationSidebarMode.EXPANDED },
                    )
                } else {
                    LiquidGlassNavigationSidebar(
                        items = tabs,
                        selected = "home",
                        mode = mode,
                        strings = strings,
                        onSelect = {},
                        onModeChange = { mode = it },
                    )
                }
            }
        }

        // EXPANDED -> COMPACT
        composeRule.onNodeWithContentDescription(strings.sidebarCompactDesc).performClick()
        composeRule.waitForIdle()
        assertEquals(NavigationSidebarMode.COMPACT, mode)

        // COMPACT -> COLLAPSED
        composeRule.onNodeWithContentDescription(strings.sidebarCollapseDesc).performClick()
        composeRule.waitForIdle()
        assertEquals(NavigationSidebarMode.COLLAPSED, mode)

        // COLLAPSED -> EXPANDED
        composeRule.onNodeWithContentDescription(strings.sidebarOpenDesc).performClick()
        composeRule.waitForIdle()
        assertEquals(NavigationSidebarMode.EXPANDED, mode)
    }
}
