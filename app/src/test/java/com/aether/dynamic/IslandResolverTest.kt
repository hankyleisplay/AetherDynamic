package com.aether.dynamic

import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.island.IslandItem
import com.aether.dynamic.island.IslandResolver
import com.aether.dynamic.island.IslandSettings
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.island.NotificationActivity
import com.aether.dynamic.island.PersistenceMode
import com.aether.dynamic.island.SystemEvent
import com.aether.dynamic.island.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandResolverTest {

    @Test
    fun disabledSettingsAlwaysHidesIslandEvenWithActivitiesAndAlwaysShowPill() {
        val now = 10_000L
        val media = MediaState(packageName = "com.spotify.music", title = "Song", isPlaying = true)
        val charging = SystemEvent.Charging(percent = 80, plugged = true, expiresAtMillis = now + 4_000L)
        val timer = TimerState(endAtMillis = now + 60_000L, totalMs = 120_000L)
        val notif = NotificationActivity(
            key = "n1",
            packageName = "com.msg",
            appLabel = "LINE",
            kind = ActivityKind.NOTIFICATION,
            title = "嗨",
            text = "測試訊息",
            postedAtMillis = now,
            expiresAtMillis = Long.MAX_VALUE,
            autoExpandUntilMillis = now + 4_000L,
        )
        val state = IslandResolver.resolve(
            settings = IslandSettings(
                enabled = false,
                persistenceMode = PersistenceMode.ALWAYS_SHOW_PILL,
                autoExpandNotifications = true,
            ),
            systemEvent = charging,
            media = media,
            builtinTimer = timer,
            notifications = listOf(notif),
            selectedActivityId = null,
            manualCollapsedAutoKey = null,
            nowMillis = now,
        )
        assertFalse(state.visible)
        assertTrue(state.allItems.isEmpty())
        assertNull(state.secondary)
        assertFalse(state.autoExpanded)
    }

    @Test
    fun alwaysShowPillVisibleWhenIdleAndHiddenWhenAutoHide() {
        val now = 10_000L
        val persistent = IslandResolver.resolve(
            settings = IslandSettings(enabled = true, persistenceMode = PersistenceMode.ALWAYS_SHOW_PILL),
            systemEvent = null,
            media = null,
            builtinTimer = TimerState(),
            notifications = emptyList(),
            selectedActivityId = null,
            manualCollapsedAutoKey = null,
            nowMillis = now,
        )
        assertTrue(persistent.visible)
        assertTrue(persistent.primary is IslandItem.IdleItem)

        val autoHide = IslandResolver.resolve(
            settings = IslandSettings(enabled = true, persistenceMode = PersistenceMode.AUTO_HIDE_IDLE),
            systemEvent = null,
            media = null,
            builtinTimer = TimerState(),
            notifications = emptyList(),
            selectedActivityId = null,
            manualCollapsedAutoKey = null,
            nowMillis = now,
        )
        assertFalse(autoHide.visible)
    }

    @Test
    fun ordersActivitiesByPriorityAndSplitsSecondIntoBubble() {
        val now = 10_000L
        val media = MediaState(packageName = "com.spotify.music", title = "Song", isPlaying = true)
        val timer = TimerState(endAtMillis = now + 60_000L, totalMs = 120_000L)
        val call = NotificationActivity(
            key = "call1",
            packageName = "com.dialer",
            appLabel = "電話",
            kind = ActivityKind.CALL,
            title = "來電",
            text = "王大明",
            isOngoing = true,
            postedAtMillis = now,
        )
        val state = IslandResolver.resolve(
            settings = IslandSettings(enabled = true, twoPopupsEnabled = true),
            systemEvent = null,
            media = media,
            builtinTimer = timer,
            notifications = listOf(call),
            selectedActivityId = null,
            manualCollapsedAutoKey = null,
            nowMillis = now,
        )
        assertTrue(state.primary is IslandItem.CallItem)
        assertTrue(state.secondary is IslandItem.TimerItem)
        assertEquals(3, state.allItems.size)

        // 關閉 twoPopups 時不應出現右側圓球
        val single = IslandResolver.resolve(
            settings = IslandSettings(enabled = true, twoPopupsEnabled = false),
            systemEvent = null,
            media = media,
            builtinTimer = timer,
            notifications = listOf(call),
            selectedActivityId = null,
            manualCollapsedAutoKey = null,
            nowMillis = now,
        )
        assertNull(single.secondary)
    }

    @Test
    fun autoExpandRespectsWindowAndManualCollapse() {
        val now = 10_000L
        val notif = NotificationActivity(
            key = "n1",
            packageName = "com.msg",
            appLabel = "LINE",
            kind = ActivityKind.NOTIFICATION,
            title = "嗨",
            text = "今晚見",
            postedAtMillis = now,
            expiresAtMillis = Long.MAX_VALUE,
            autoExpandUntilMillis = now + 4_000L,
        )
        val autoExpanded = IslandResolver.resolve(
            settings = IslandSettings(enabled = true, autoExpandNotifications = true),
            systemEvent = null,
            media = null,
            builtinTimer = TimerState(),
            notifications = listOf(notif),
            selectedActivityId = null,
            manualCollapsedAutoKey = null,
            nowMillis = now + 1_000L,
        )
        assertTrue(autoExpanded.autoExpanded)

        val manuallyCollapsed = IslandResolver.resolve(
            settings = IslandSettings(enabled = true, autoExpandNotifications = true),
            systemEvent = null,
            media = null,
            builtinTimer = TimerState(),
            notifications = listOf(notif),
            selectedActivityId = null,
            manualCollapsedAutoKey = "n1",
            nowMillis = now + 1_000L,
        )
        assertFalse(manuallyCollapsed.autoExpanded)

        val afterWindow = IslandResolver.resolve(
            settings = IslandSettings(enabled = true, autoExpandNotifications = true),
            systemEvent = null,
            media = null,
            builtinTimer = TimerState(),
            notifications = listOf(notif),
            selectedActivityId = null,
            manualCollapsedAutoKey = null,
            nowMillis = now + 5_000L,
        )
        assertFalse(afterWindow.autoExpanded)
        assertTrue(afterWindow.primary is IslandItem.NotificationItem) // 仍常駐保留
    }

    @Test
    fun systemEventPreemptsOtherActivitiesAndSelectedIdOverrides() {
        val now = 10_000L
        val media = MediaState(packageName = "com.spotify.music", title = "Song", isPlaying = true)
        val charging = SystemEvent.Charging(percent = 80, plugged = true, expiresAtMillis = now + 4_000L)
        val state = IslandResolver.resolve(
            settings = IslandSettings(enabled = true),
            systemEvent = charging,
            media = media,
            builtinTimer = TimerState(),
            notifications = emptyList(),
            selectedActivityId = null,
            manualCollapsedAutoKey = null,
            nowMillis = now,
        )
        assertTrue(state.primary is IslandItem.SystemEventItem)
        assertNotNull(state.secondary)

        val swiped = IslandResolver.resolve(
            settings = IslandSettings(enabled = true),
            systemEvent = charging,
            media = media,
            builtinTimer = TimerState(),
            notifications = emptyList(),
            selectedActivityId = "media:com.spotify.music",
            manualCollapsedAutoKey = null,
            nowMillis = now,
        )
        assertTrue(swiped.primary is IslandItem.MusicItem)
        assertTrue(swiped.secondary is IslandItem.SystemEventItem)
    }

    @Test
    fun expiredNotificationsAreFilteredOut() {
        val now = 10_000L
        val expired = NotificationActivity(
            key = "old",
            packageName = "com.msg",
            appLabel = "Msg",
            kind = ActivityKind.NOTIFICATION,
            title = "舊通知",
            text = "",
            postedAtMillis = 1_000L,
            expiresAtMillis = 5_000L,
        )
        val state = IslandResolver.resolve(
            settings = IslandSettings(enabled = true, persistenceMode = PersistenceMode.AUTO_HIDE_IDLE),
            systemEvent = null,
            media = null,
            builtinTimer = TimerState(),
            notifications = listOf(expired),
            selectedActivityId = null,
            manualCollapsedAutoKey = null,
            nowMillis = now,
        )
        assertFalse(state.visible)
        assertTrue(state.allItems.isEmpty())
    }
}
