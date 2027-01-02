package com.aether.dynamic

import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.island.NotificationActivity
import com.aether.dynamic.island.PowerScheduleCoordinator
import com.aether.dynamic.island.PowerScheduleInput
import com.aether.dynamic.island.SystemEvent
import com.aether.dynamic.island.TimerState
import com.aether.dynamic.island.WakeReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerScheduleCoordinatorTest {

    private fun baseInput(
        interactive: Boolean = true,
        nowWallMs: Long = 100_000L,
        nowElapsedMs: Long = 50_000L,
        timer: TimerState = TimerState(),
        systemEvent: SystemEvent? = null,
        notifications: List<NotificationActivity> = emptyList(),
        media: MediaState? = null,
        musicEnabled: Boolean = true,
        expanded: Boolean = false,
        expandedSinceElapsedMs: Long = 0L,
        quickReplyOpen: Boolean = false,
        autoCollapseSeconds: Int = 8,
        manualCollapsedAutoKey: String? = null,
    ) = PowerScheduleInput(
        isScreenInteractive = interactive,
        nowWallMs = nowWallMs,
        nowElapsedMs = nowElapsedMs,
        timer = timer,
        systemEvent = systemEvent,
        notifications = notifications,
        media = media,
        musicEnabled = musicEnabled,
        expanded = expanded,
        expandedSinceElapsedMs = expandedSinceElapsedMs,
        quickReplyOpen = quickReplyOpen,
        autoCollapseSeconds = autoCollapseSeconds,
        manualCollapsedAutoKey = manualCollapsedAutoKey,
    )

    @Test
    fun screenOffIdleSuspendsWithZeroWakeups() {
        val d = PowerScheduleCoordinator.computeNextWake(baseInput(interactive = false))
        assertNull(d.nextDelayMs)
        assertEquals(WakeReason.SCREEN_OFF_IDLE, d.reason)
        assertFalse(d.shouldPollMedia)
        assertFalse(d.shouldEmitUiClockTick)
    }

    @Test
    fun screenOffIgnoresPlayingMediaAndNotifications() {
        val notif = NotificationActivity(
            key = "n1",
            packageName = "com.example",
            appLabel = "Chat",
            kind = ActivityKind.NOTIFICATION,
            title = "Hi",
            text = "Hello",
            expiresAtMillis = 105_000L,
        )
        val media = MediaState(packageName = "com.music", isPlaying = true, durationMs = 200_000L)
        val d = PowerScheduleCoordinator.computeNextWake(
            baseInput(
                interactive = false,
                notifications = listOf(notif),
                media = media,
                systemEvent = SystemEvent.RingerMode(
                    mode = com.aether.dynamic.island.RingerModeType.SILENT,
                    expiresAtMillis = 102_000L,
                ),
            ),
        )
        assertNull(d.nextDelayMs)
        assertEquals(WakeReason.SCREEN_OFF_IDLE, d.reason)
        assertFalse(d.shouldPollMedia)
    }

    @Test
    fun screenOffTimerUsesMonotonicClockAndSurvivesWallClockJump() {
        // Wall clock jumps +1 hour backward/forward, monotonic elapsedRealtime stays accurate
        val timer = TimerState(
            endAtMillis = 10_000L,
            totalMs = 30_000L,
            endAtElapsedRealtimeMs = 62_500L,
        )
        val d = PowerScheduleCoordinator.computeNextWake(
            baseInput(
                interactive = false,
                nowWallMs = 999_999_999L,
                nowElapsedMs = 50_000L,
                timer = timer,
            ),
        )
        assertEquals(12_500L, d.nextDelayMs)
        assertEquals(WakeReason.SCREEN_OFF_TIMER, d.reason)
        assertFalse(d.shouldPollMedia)
        assertFalse(d.shouldEmitUiClockTick)
        assertFalse(PowerScheduleCoordinator.isTimerExpired(timer, nowWallMs = 999_999_999L, nowElapsedMs = 62_499L))
        assertTrue(PowerScheduleCoordinator.isTimerExpired(timer, nowWallMs = 0L, nowElapsedMs = 62_500L))
    }

    @Test
    fun screenOffPausedTimerSuspendsCompletely() {
        val paused = TimerState(
            endAtMillis = 0L,
            totalMs = 60_000L,
            isPaused = true,
            pausedRemainingMs = 20_000L,
            endAtElapsedRealtimeMs = 0L,
        )
        val d = PowerScheduleCoordinator.computeNextWake(baseInput(interactive = false, timer = paused))
        assertNull(d.nextDelayMs)
        assertEquals(WakeReason.SCREEN_OFF_IDLE, d.reason)
    }

    @Test
    fun screenOnIdleSuspendsWithZeroWakeups() {
        val pausedMedia = MediaState(packageName = "com.music", isPlaying = false, durationMs = 180_000L)
        val d = PowerScheduleCoordinator.computeNextWake(baseInput(interactive = true, media = pausedMedia))
        assertNull(d.nextDelayMs)
        assertEquals(WakeReason.IDLE_SUSPEND, d.reason)
        assertFalse(d.shouldPollMedia)
    }

    @Test
    fun screenOnSelectsEarliestDeadlineAcrossEvents() {
        val timer = TimerState(endAtMillis = 120_000L, totalMs = 30_000L, endAtElapsedRealtimeMs = 70_000L)
        val sys = SystemEvent.RingerMode(
            mode = com.aether.dynamic.island.RingerModeType.VIBRATE,
            expiresAtMillis = 103_200L,
        )
        val notif = NotificationActivity(
            key = "n1",
            packageName = "com.example",
            appLabel = "Chat",
            kind = ActivityKind.NOTIFICATION,
            title = "Hi",
            text = "Ping",
            expiresAtMillis = 106_000L,
            autoExpandUntilMillis = 101_400L,
        )
        val d = PowerScheduleCoordinator.computeNextWake(
            baseInput(
                interactive = true,
                nowWallMs = 100_000L,
                nowElapsedMs = 50_000L,
                timer = timer,
                systemEvent = sys,
                notifications = listOf(notif),
                media = MediaState(packageName = "com.music", isPlaying = true),
            ),
        )
        assertEquals(1_400L, d.nextDelayMs)
        assertEquals(WakeReason.AUTO_EXPAND_END, d.reason)
        assertFalse(d.shouldPollMedia)
    }

    @Test
    fun screenOnPlayingMediaPollsAtExpectedIntervalAndSkipsWhenCollapsedAndPaused() {
        val playing = MediaState(packageName = "com.music", isPlaying = true, durationMs = 200_000L)
        val collapsedDecision = PowerScheduleCoordinator.computeNextWake(
            baseInput(media = playing, expanded = false),
        )
        assertEquals(2_500L, collapsedDecision.nextDelayMs)
        assertEquals(WakeReason.MEDIA_POLL, collapsedDecision.reason)
        assertTrue(collapsedDecision.shouldPollMedia)

        val expandedDecision = PowerScheduleCoordinator.computeNextWake(
            baseInput(media = playing, expanded = true, autoCollapseSeconds = 0),
        )
        assertEquals(1_000L, expandedDecision.nextDelayMs)
        assertEquals(WakeReason.MEDIA_POLL, expandedDecision.reason)
        assertTrue(expandedDecision.shouldPollMedia)

        val pausedDecision = PowerScheduleCoordinator.computeNextWake(
            baseInput(media = playing.copy(isPlaying = false), expanded = true, autoCollapseSeconds = 0),
        )
        assertNull(pausedDecision.nextDelayMs)
        assertEquals(WakeReason.IDLE_SUSPEND, pausedDecision.reason)
    }

    @Test
    fun screenOnAutoCollapseUsesMonotonicElapsedAndPausesForQuickReply() {
        val collapse = PowerScheduleCoordinator.computeNextWake(
            baseInput(
                expanded = true,
                expandedSinceElapsedMs = 45_000L,
                nowElapsedMs = 50_000L,
                autoCollapseSeconds = 8,
            ),
        )
        assertEquals(3_000L, collapse.nextDelayMs)
        assertEquals(WakeReason.AUTO_COLLAPSE, collapse.reason)

        val replying = PowerScheduleCoordinator.computeNextWake(
            baseInput(
                expanded = true,
                quickReplyOpen = true,
                expandedSinceElapsedMs = 45_000L,
                nowElapsedMs = 50_000L,
                autoCollapseSeconds = 8,
            ),
        )
        assertNull(replying.nextDelayMs)
        assertEquals(WakeReason.IDLE_SUSPEND, replying.reason)
    }

    @Test
    fun timerStateRemainingAtPrefersMonotonicDeadline() {
        val timer = TimerState(
            endAtMillis = 10_000L,
            totalMs = 60_000L,
            endAtElapsedRealtimeMs = 80_000L,
        )
        assertEquals(30_000L, timer.remainingAt(nowWallMs = 500_000L, nowElapsedMs = 50_000L))
        assertEquals(5_000L, TimerState(endAtMillis = 55_000L, totalMs = 60_000L).remainingAt(50_000L))
    }

    @Test
    fun alreadyExpiredNotificationSuspendsInsteadOfBusyLooping() {
        val expired = NotificationActivity(
            key = "old",
            packageName = "com.example",
            appLabel = "Chat",
            kind = ActivityKind.NOTIFICATION,
            title = "Old",
            text = "Expired",
            expiresAtMillis = 99_000L,
            autoExpandUntilMillis = 98_000L,
        )
        val d = PowerScheduleCoordinator.computeNextWake(
            baseInput(nowWallMs = 100_000L, notifications = listOf(expired)),
        )
        assertNull(d.nextDelayMs)
        assertEquals(WakeReason.IDLE_SUSPEND, d.reason)
    }
}
