package com.aether.dynamic

import com.aether.dynamic.island.GameModeAction
import com.aether.dynamic.island.IslandEngine
import com.aether.dynamic.island.IslandEngineInput
import com.aether.dynamic.island.IslandPhase
import com.aether.dynamic.island.IslandSettings
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.island.PersistenceMode
import com.aether.dynamic.island.SystemEvent
import com.aether.dynamic.island.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandEngineTest {
    private val now = 10_000L
    private fun input(
        settings: IslandSettings = IslandSettings(enabled = true),
        media: MediaState? = null,
        event: SystemEvent? = null,
        expanded: Boolean = false,
        locked: Boolean = false,
        landscape: Boolean = false,
        game: Boolean = false,
        manualGame: Boolean = false,
    ) = IslandEngineInput(
        settings = settings, systemEvent = event, media = media, builtinTimer = TimerState(),
        notifications = emptyList(), selectedActivityId = null, manualCollapsedAutoKey = null,
        expandedManual = expanded, quickReplyKey = null, isScreenInteractive = true, isLocked = locked,
        isLandscape = landscape, foregroundGameActive = game, manualGameModeActive = manualGame, nowMillis = now,
    )

    private val music = MediaState(packageName = "com.spotify.music", title = "Song", isPlaying = true)
    private val charging = SystemEvent.Charging(percent = 80, plugged = true, expiresAtMillis = now + 4_000L)

    @Test fun disabledIsHidden() {
        assertEquals(IslandPhase.HIDDEN, IslandEngine.evaluate(input(IslandSettings(enabled = false), media = music)).phase)
    }

    @Test fun idleWhenAlwaysShowPill() {
        val s = IslandSettings(enabled = true, persistenceMode = PersistenceMode.ALWAYS_SHOW_PILL)
        assertEquals(IslandPhase.IDLE, IslandEngine.evaluate(input(s)).phase)
    }

    @Test fun compactWithMedia() {
        assertEquals(IslandPhase.COMPACT, IslandEngine.evaluate(input(media = music)).phase)
    }

    @Test fun expandedWhenManual() {
        val snap = IslandEngine.evaluate(input(media = music, expanded = true))
        assertEquals(IslandPhase.EXPANDED, snap.phase)
        assertTrue(snap.effectiveExpanded)
    }

    @Test fun dualActivityWithTwoSources() {
        val snap = IslandEngine.evaluate(input(IslandSettings(enabled = true, twoPopupsEnabled = true), media = music, event = charging))
        assertEquals(IslandPhase.DUAL_ACTIVITY, snap.phase)
    }

    @Test fun gameModeHideSuppressesOverlay() {
        val s = IslandSettings(enabled = true, gameModeEnabled = true, gameModeAction = GameModeAction.HIDE)
        val snap = IslandEngine.evaluate(input(s, media = music, game = true))
        assertTrue(snap.shouldHideOverlay)
        assertTrue(snap.gameModeSuppressed)
        assertTrue(IslandEngine.evaluate(input(s, media = music, manualGame = true)).shouldHideOverlay)
    }

    @Test fun gameModeDisabledDoesNothing() {
        val s = IslandSettings(enabled = true, gameModeEnabled = false)
        assertFalse(IslandEngine.evaluate(input(s, media = music, game = true)).shouldHideOverlay)
    }

    @Test fun gameModeMinimalDropsSecondary() {
        val s = IslandSettings(enabled = true, twoPopupsEnabled = true, gameModeEnabled = true, gameModeAction = GameModeAction.MINIMAL_COMPACT)
        val snap = IslandEngine.evaluate(input(s, media = music, event = charging, game = true))
        assertNull(snap.displayState.secondary)
        assertEquals(IslandPhase.COMPACT, snap.phase)
    }

    @Test fun landscapeAndLockHide() {
        val land = IslandSettings(enabled = true, hideInLandscape = true)
        assertTrue(IslandEngine.evaluate(input(land, media = music, landscape = true)).shouldHideOverlay)
        val lock = IslandSettings(enabled = true, showOnLockscreen = false)
        assertTrue(IslandEngine.evaluate(input(lock, media = music, locked = true)).shouldHideOverlay)
    }
}
