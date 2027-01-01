package com.aether.dynamic

import android.content.res.Configuration
import android.view.Surface
import com.aether.dynamic.island.GameModeAction
import com.aether.dynamic.island.IslandEngineInput
import com.aether.dynamic.island.IslandPhase
import com.aether.dynamic.island.IslandSettings
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.island.OverlayDisplayGeometry
import com.aether.dynamic.island.OverlayRotationCoordinator
import com.aether.dynamic.island.SystemEvent
import com.aether.dynamic.island.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayRotationCoordinatorTest {

    private val now = System.currentTimeMillis()
    private val music = MediaState(packageName = "com.spotify.music", title = "Track A", artist = "Artist", isPlaying = true)
    private val charging = SystemEvent.Charging(percent = 76, plugged = true, expiresAtMillis = now + 5_000L)
    private val activeTimer = TimerState(endAtMillis = now + 120_000L, totalMs = 120_000L, label = "Timer")

    private fun baseInput(
        settings: IslandSettings = IslandSettings(enabled = true),
        isLandscape: Boolean = false,
        expanded: Boolean = false,
        media: MediaState? = music,
        event: SystemEvent? = null,
        timer: TimerState = TimerState(),
        locked: Boolean = false,
        interactive: Boolean = true,
        gameActive: Boolean = false,
        quickReplyKey: String? = null,
    ) = IslandEngineInput(
        settings = settings,
        systemEvent = event,
        media = media,
        builtinTimer = timer,
        notifications = emptyList(),
        selectedActivityId = null,
        manualCollapsedAutoKey = null,
        expandedManual = expanded,
        quickReplyKey = quickReplyKey,
        isScreenInteractive = interactive,
        isLocked = locked,
        isLandscape = isLandscape,
        foregroundGameActive = gameActive,
        manualGameModeActive = false,
        nowMillis = now,
    )

    @Test fun hideInLandscapeRecoversSynchronouslyOnPortraitReturn() {
        val settings = IslandSettings(enabled = true, hideInLandscape = true)
        val portrait = OverlayRotationCoordinator.evaluateSync(baseInput(settings, isLandscape = false), hostVisible = true)
        assertTrue(portrait.effectiveVisible)
        assertTrue(portrait.proxyActive)

        val landscape = OverlayRotationCoordinator.evaluateSync(baseInput(settings, isLandscape = true), hostVisible = true)
        assertFalse(landscape.effectiveVisible)
        assertFalse(landscape.proxyActive)
        assertFalse(landscape.effectiveExpanded)

        val recovered = OverlayRotationCoordinator.evaluateSync(baseInput(settings, isLandscape = false), hostVisible = true)
        assertTrue(recovered.effectiveVisible)
        assertTrue(recovered.proxyActive)
        assertEquals(IslandPhase.COMPACT, recovered.snapshot.phase)
    }

    @Test fun landscapeStaysVisibleByDefaultAndChangesSignature() {
        val settings = IslandSettings(enabled = true)
        assertFalse("hideInLandscape should default to false", settings.hideInLandscape)

        val pGeom = OverlayDisplayGeometry(widthPx = 1200, heightPx = 1920, density = 1.5f, rotation = Surface.ROTATION_0, isLandscape = false)
        val lGeom = OverlayDisplayGeometry(widthPx = 1920, heightPx = 1200, density = 1.5f, rotation = Surface.ROTATION_90, isLandscape = true)

        val pState = OverlayRotationCoordinator.evaluateSync(baseInput(settings, isLandscape = false), hostVisible = true)
        val lState = OverlayRotationCoordinator.evaluateSync(baseInput(settings, isLandscape = true), hostVisible = true)
        assertTrue(pState.effectiveVisible)
        assertTrue(lState.effectiveVisible)

        val pSig = OverlayRotationCoordinator.buildVisualSignature(-1, 600, 0, 0, 49, 100, pState.effectiveVisible, pGeom)
        val lSig = OverlayRotationCoordinator.buildVisualSignature(-1, 600, 0, 0, 49, 100, lState.effectiveVisible, lGeom)
        assertNotEquals(pSig, lSig)

        val pProxySig = OverlayRotationCoordinator.buildProxySignature(240, 64, 0, 6, 49, 100, pState.proxyActive, pState.effectiveExpanded, pGeom)
        val lProxySig = OverlayRotationCoordinator.buildProxySignature(240, 64, 0, 6, 49, 100, lState.proxyActive, lState.effectiveExpanded, lGeom)
        assertNotEquals(pProxySig, lProxySig)
    }

    @Test fun twentyFiveConsecutiveRotationsPreserveExpandedDualAndTimerState() {
        val settings = IslandSettings(enabled = true, hideInLandscape = true, twoPopupsEnabled = true)
        repeat(25) { step ->
            val landscape = step % 2 == 1
            val sync = OverlayRotationCoordinator.evaluateSync(
                baseInput(
                    settings = settings,
                    isLandscape = landscape,
                    expanded = true,
                    media = music,
                    event = charging,
                    timer = activeTimer,
                ),
                hostVisible = true,
            )
            assertEquals(!landscape, sync.effectiveVisible)
            assertEquals(!landscape, sync.effectiveExpanded)
            assertEquals(true, sync.snapshot.displayState.allItems.size >= 2)
        }
        val finalSync = OverlayRotationCoordinator.evaluateSync(
            baseInput(
                settings = settings,
                isLandscape = false,
                expanded = true,
                media = music,
                event = charging,
                timer = activeTimer,
            ),
            hostVisible = true,
        )
        assertTrue(finalSync.effectiveVisible)
        assertTrue(finalSync.effectiveExpanded)
        assertEquals(IslandPhase.EXPANDED, finalSync.snapshot.phase)
    }

    @Test fun needsReattachDetectsOsDetachedWindows() {
        assertFalse(OverlayRotationCoordinator.needsReattach(shouldBeAttached = false, visualAttached = false, proxyAttached = false))
        assertFalse(OverlayRotationCoordinator.needsReattach(shouldBeAttached = true, visualAttached = true, proxyAttached = true))
        assertTrue(OverlayRotationCoordinator.needsReattach(shouldBeAttached = true, visualAttached = false, proxyAttached = true))
        assertTrue(OverlayRotationCoordinator.needsReattach(shouldBeAttached = true, visualAttached = true, proxyAttached = false))
    }

    @Test fun resolveIsLandscapePrefersLiveWindowBounds() {
        assertTrue(OverlayRotationCoordinator.resolveIsLandscape(1920, 1200, Configuration.ORIENTATION_PORTRAIT, Surface.ROTATION_0))
        assertFalse(OverlayRotationCoordinator.resolveIsLandscape(1200, 1920, Configuration.ORIENTATION_LANDSCAPE, Surface.ROTATION_90))
        assertTrue(OverlayRotationCoordinator.resolveIsLandscape(0, 0, Configuration.ORIENTATION_UNDEFINED, Surface.ROTATION_270))
        assertFalse(OverlayRotationCoordinator.resolveIsLandscape(0, 0, Configuration.ORIENTATION_PORTRAIT, Surface.ROTATION_90))
    }

    @Test fun lockGameModeAndSplitScreenTransitions() {
        val lockHide = IslandSettings(enabled = true, showOnLockscreen = false)
        assertFalse(OverlayRotationCoordinator.evaluateSync(baseInput(lockHide, locked = true), hostVisible = true).effectiveVisible)
        assertTrue(OverlayRotationCoordinator.evaluateSync(baseInput(lockHide, locked = false), hostVisible = true).effectiveVisible)

        val gameHide = IslandSettings(enabled = true, gameModeEnabled = true, gameModeAction = GameModeAction.HIDE)
        assertFalse(OverlayRotationCoordinator.evaluateSync(baseInput(gameHide, gameActive = true), hostVisible = true).effectiveVisible)
        assertTrue(OverlayRotationCoordinator.evaluateSync(baseInput(gameHide, gameActive = false), hostVisible = true).effectiveVisible)

        val splitGeom = OverlayDisplayGeometry(widthPx = 600, heightPx = 1200, density = 1.5f, rotation = Surface.ROTATION_90, isLandscape = false)
        assertEquals(400, splitGeom.widthDp)
        assertEquals(800, splitGeom.heightDp)

        val reply = OverlayRotationCoordinator.evaluateSync(baseInput(quickReplyKey = "k1"), hostVisible = true)
        assertTrue(reply.quickReplyOpen)
        assertFalse(reply.proxyActive)
    }

    @Test fun upgradeMigrationDisablesLegacyStoredHideInLandscapeOnce() {
        assertEquals(2, OverlayRotationCoordinator.PREF_SCHEMA_VERSION_LANDSCAPE_OPT_IN)
        assertFalse(OverlayRotationCoordinator.migrateHideInLandscape(storedSchemaVersion = 1, storedHideInLandscape = true))
        assertFalse(OverlayRotationCoordinator.migrateHideInLandscape(storedSchemaVersion = 1, storedHideInLandscape = false))
        assertFalse(OverlayRotationCoordinator.migrateHideInLandscape(storedSchemaVersion = 0, storedHideInLandscape = true))
        assertTrue(OverlayRotationCoordinator.migrateHideInLandscape(storedSchemaVersion = 2, storedHideInLandscape = true))
        assertFalse(OverlayRotationCoordinator.migrateHideInLandscape(storedSchemaVersion = 2, storedHideInLandscape = false))
    }

    @Test fun bothLandscapeOrientationsKeepOverlayAndTouchProxyActiveByDefault() {
        val settings = IslandSettings(enabled = true, hideInLandscape = false, twoPopupsEnabled = true)
        val rotations = listOf(
            OverlayDisplayGeometry(widthPx = 1200, heightPx = 1920, density = 1.5f, rotation = Surface.ROTATION_0, isLandscape = false),
            OverlayDisplayGeometry(widthPx = 1920, heightPx = 1200, density = 1.5f, rotation = Surface.ROTATION_90, isLandscape = true),
            OverlayDisplayGeometry(widthPx = 1920, heightPx = 1200, density = 1.5f, rotation = Surface.ROTATION_270, isLandscape = true),
            OverlayDisplayGeometry(widthPx = 1200, heightPx = 1920, density = 1.5f, rotation = Surface.ROTATION_0, isLandscape = false),
        )
        val visualSigs = mutableListOf<String>()
        val proxySigs = mutableListOf<String>()
        for (geom in rotations) {
            val state = OverlayRotationCoordinator.evaluateSync(
                baseInput(settings = settings, isLandscape = geom.isLandscape, media = music, event = charging),
                hostVisible = true,
            )
            assertTrue("Expected visible at rotation ${geom.rotation}", state.effectiveVisible)
            assertTrue("Expected proxy active at rotation ${geom.rotation}", state.proxyActive)
            assertFalse(state.effectiveExpanded)
            visualSigs += OverlayRotationCoordinator.buildVisualSignature(-1, 600, 0, 0, 49, 100, state.effectiveVisible, geom)
            proxySigs += OverlayRotationCoordinator.buildProxySignature(240, 64, 0, 6, 49, 100, state.proxyActive, state.effectiveExpanded, geom)
        }
        assertNotEquals(visualSigs[0], visualSigs[1])
        assertNotEquals(visualSigs[1], visualSigs[2])
        assertNotEquals(proxySigs[1], proxySigs[2])
        assertEquals(visualSigs[0], visualSigs[3])
    }

    @Test fun twentyFiveRotationsWithLandscapeVisiblePreserveCollapsedExpandedMusicAndDualState() {
        val settings = IslandSettings(enabled = true, hideInLandscape = false, twoPopupsEnabled = true)
        repeat(26) { step ->
            val rot = when (step % 3) {
                0 -> Surface.ROTATION_0
                1 -> Surface.ROTATION_90
                else -> Surface.ROTATION_270
            }
            val landscape = rot != Surface.ROTATION_0
            val expanded = step % 2 == 0
            val sync = OverlayRotationCoordinator.evaluateSync(
                baseInput(
                    settings = settings,
                    isLandscape = landscape,
                    expanded = expanded,
                    media = music,
                    event = charging,
                    timer = activeTimer,
                ),
                hostVisible = true,
            )
            assertTrue("Overlay must remain visible on step $step (rot=$rot)", sync.effectiveVisible)
            assertEquals(expanded, sync.effectiveExpanded)
            assertEquals(!expanded, sync.proxyActive)
            assertTrue(sync.snapshot.displayState.allItems.size >= 2)
        }
    }

    @Test fun gameModeRemainsIndependentFromLandscapeOrientation() {
        val settings = IslandSettings(
            enabled = true,
            hideInLandscape = false,
            gameModeEnabled = true,
            gameModeAction = GameModeAction.HIDE,
        )
        val landscapeNoGame = OverlayRotationCoordinator.evaluateSync(
            baseInput(settings = settings, isLandscape = true, gameActive = false),
            hostVisible = true,
        )
        assertTrue("Landscape alone must never trigger Game Mode", landscapeNoGame.effectiveVisible)

        val portraitWithGame = OverlayRotationCoordinator.evaluateSync(
            baseInput(settings = settings, isLandscape = false, gameActive = true),
            hostVisible = true,
        )
        assertFalse("Active game must still trigger Game Mode in portrait", portraitWithGame.effectiveVisible)

        val landscapeWithGame = OverlayRotationCoordinator.evaluateSync(
            baseInput(settings = settings, isLandscape = true, gameActive = true),
            hostVisible = true,
        )
        assertFalse(landscapeWithGame.effectiveVisible)
    }

    @Test fun horizontalOffsetClampingAndExpandedTopClearanceRespectViewportBounds() {
        // Extreme portrait offset clamped inside narrow split-screen window
        assertEquals(36, OverlayRotationCoordinator.clampHorizontalOffsetDp(120, screenWidthDp = 320, capsuleWidthDp = 224))
        assertEquals(-36, OverlayRotationCoordinator.clampHorizontalOffsetDp(-120, screenWidthDp = 320, capsuleWidthDp = 224))
        // Tablet landscape keeps user's offset intact
        assertEquals(120, OverlayRotationCoordinator.clampHorizontalOffsetDp(120, screenWidthDp = 1280, capsuleWidthDp = 224))
        assertEquals(-90, OverlayRotationCoordinator.clampHorizontalOffsetDp(-90, screenWidthDp = 1280, capsuleWidthDp = 224))

        // Bezel tablet without cutout gets >= 12dp top clearance when expanded
        assertEquals(12, OverlayRotationCoordinator.resolveSafeTopOffsetDp(userTopOffsetDp = 10, statusBarHeightDp = 28, cutoutBottomDp = 0, expanded = true, fillStatusBarGap = true))
        assertEquals(12, OverlayRotationCoordinator.resolveSafeTopOffsetDp(userTopOffsetDp = 0, statusBarHeightDp = 28, cutoutBottomDp = 0, expanded = true, fillStatusBarGap = true))
        assertEquals(20, OverlayRotationCoordinator.resolveSafeTopOffsetDp(userTopOffsetDp = 20, statusBarHeightDp = 28, cutoutBottomDp = 0, expanded = true, fillStatusBarGap = true))
        // Phone with top cutout keeps >= maxOf(userTopOffsetDp, 10)
        assertEquals(10, OverlayRotationCoordinator.resolveSafeTopOffsetDp(userTopOffsetDp = 4, statusBarHeightDp = 36, cutoutBottomDp = 34, expanded = true, fillStatusBarGap = true))
        assertEquals(14, OverlayRotationCoordinator.resolveSafeTopOffsetDp(userTopOffsetDp = 14, statusBarHeightDp = 36, cutoutBottomDp = 34, expanded = true, fillStatusBarGap = true))
        // Collapsed keeps user offset untouched
        assertEquals(0, OverlayRotationCoordinator.resolveSafeTopOffsetDp(userTopOffsetDp = 0, statusBarHeightDp = 28, cutoutBottomDp = 0, expanded = false, fillStatusBarGap = true))
    }
}
