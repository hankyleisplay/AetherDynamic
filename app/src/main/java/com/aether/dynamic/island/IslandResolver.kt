package com.aether.dynamic.island

/** 膠囊內每一個可呈現的動態活動項目 */
sealed interface IslandItem {
    val id: String
    val kind: ActivityKind
    val accentColor: Int

    data class SystemEventItem(
        val event: SystemEvent,
        override val accentColor: Int,
    ) : IslandItem {
        override val id: String = "sys:${event::class.simpleName}:${event.expiresAtMillis}"
        override val kind: ActivityKind = ActivityKind.SYSTEM_EVENT
    }

    data class CallItem(
        val activity: NotificationActivity,
    ) : IslandItem {
        override val id: String = "notif:${activity.key}"
        override val kind: ActivityKind = ActivityKind.CALL
        override val accentColor: Int = 0xFF30D158.toInt()
    }

    data class TimerItem(
        override val id: String,
        val label: String,
        val remainingMs: Long,
        val totalMs: Long,
        val isPaused: Boolean,
        val isCountDown: Boolean,
        val externalActivity: NotificationActivity? = null,
        val displayFallback: String = "",
        val liveBaseTimeMillis: Long = 0L,
        override val accentColor: Int = 0xFFFF9F0A.toInt(),
    ) : IslandItem {
        override val kind: ActivityKind = ActivityKind.TIMER
    }

    data class NavigationItem(
        val activity: NotificationActivity,
    ) : IslandItem {
        override val id: String = "notif:${activity.key}"
        override val kind: ActivityKind = ActivityKind.NAVIGATION
        override val accentColor: Int = 0xFF0A84FF.toInt()
    }

    data class RecordingItem(
        val activity: NotificationActivity,
    ) : IslandItem {
        override val id: String = "notif:${activity.key}"
        override val kind: ActivityKind = ActivityKind.RECORDING
        override val accentColor: Int = 0xFFFF453A.toInt()
    }

    data class DownloadItem(
        val activity: NotificationActivity,
    ) : IslandItem {
        override val id: String = "notif:${activity.key}"
        override val kind: ActivityKind = ActivityKind.DOWNLOAD
        override val accentColor: Int = activity.accentColor
    }

    data class MusicItem(
        val media: MediaState,
    ) : IslandItem {
        override val id: String = "media:${media.packageName}"
        override val kind: ActivityKind = ActivityKind.MEDIA
        override val accentColor: Int = media.accentColor
    }

    data class NotificationItem(
        val activity: NotificationActivity,
    ) : IslandItem {
        override val id: String = "notif:${activity.key}"
        override val kind: ActivityKind = ActivityKind.NOTIFICATION
        override val accentColor: Int = activity.accentColor
    }

    data class LiveOngoingItem(
        val activity: NotificationActivity,
    ) : IslandItem {
        override val id: String = "notif:${activity.key}"
        override val kind: ActivityKind = ActivityKind.LIVE_ONGOING
        override val accentColor: Int = activity.accentColor
    }

    data object IdleItem : IslandItem {
        override val id: String = "idle"
        override val kind: ActivityKind = ActivityKind.SYSTEM_EVENT
        override val accentColor: Int = 0xFF22D3EE.toInt()
    }
}

/**
 * Dynamic Island 當下要渲染的完整畫面狀態：
 * 支援主膠囊 (primary)、雙活動分裂右側圓球 (secondary)、滑動切換列表與自動展開判斷。
 */
@androidx.compose.runtime.Stable
data class IslandDisplayState(
    val visible: Boolean,
    val primary: IslandItem,
    val secondary: IslandItem?,
    val allItems: List<IslandItem>,
    val selectedIndex: Int,
    val autoExpanded: Boolean,
    val unreadCount: Int,
)

/**
 * 純函式狀態解析器（無 Android 依賴，便於完整單元測試）。
 * 優先序：SystemEvent > Call > Notification > Timer > Navigation > Recording > Download > Music > LiveOngoing
 */
object IslandResolver {

    fun resolve(
        settings: IslandSettings,
        systemEvent: SystemEvent?,
        media: MediaState?,
        builtinTimer: TimerState,
        notifications: List<NotificationActivity>,
        selectedActivityId: String?,
        manualCollapsedAutoKey: String?,
        nowMillis: Long,
    ): IslandDisplayState {
        if (!settings.enabled) {
            return IslandDisplayState(
                visible = false,
                primary = IslandItem.IdleItem,
                secondary = null,
                allItems = emptyList(),
                selectedIndex = 0,
                autoExpanded = false,
                unreadCount = 0,
            )
        }
        val candidates = mutableListOf<Pair<Int, IslandItem>>()

        // 1) 系統短暫事件
        if (systemEvent != null && nowMillis < systemEvent.expiresAtMillis) {
            val allowed = when (systemEvent) {
                is SystemEvent.Charging -> settings.chargingEnabled
                is SystemEvent.BluetoothAudio -> settings.bluetoothEventsEnabled
                is SystemEvent.RingerMode -> settings.ringerEventsEnabled
                is SystemEvent.TimerDone -> settings.timerEnabled
            }
            if (allowed) {
                val accent = when (systemEvent) {
                    is SystemEvent.Charging -> systemEvent.accentArgb
                    is SystemEvent.BluetoothAudio -> 0xFF0A84FF.toInt()
                    is SystemEvent.RingerMode -> when (systemEvent.mode) {
                        RingerModeType.SILENT -> 0xFFFF453A.toInt()
                        RingerModeType.VIBRATE -> 0xFFFF9F0A.toInt()
                        RingerModeType.NORMAL -> 0xFF30D158.toInt()
                    }
                    is SystemEvent.TimerDone -> 0xFFFF9F0A.toInt()
                }
                candidates += priorityOf(ActivityKind.SYSTEM_EVENT) to
                    IslandItem.SystemEventItem(systemEvent, accent)
            }
        }

        // 2) 內建倒數計時器
        val builtinRemaining = builtinTimer.remainingAt(nowMillis)
        if (settings.timerEnabled && builtinRemaining > 0L) {
            candidates += priorityOf(ActivityKind.TIMER) to IslandItem.TimerItem(
                id = "timer:builtin",
                label = builtinTimer.label,
                remainingMs = builtinRemaining,
                totalMs = builtinTimer.totalMs,
                isPaused = builtinTimer.isPaused,
                isCountDown = true,
                liveBaseTimeMillis = if (!builtinTimer.isPaused) builtinTimer.endAtMillis else 0L,
            )
        }

        // 3) 通知與外部即時動態
        val activeNotifications = notifications
            .filter { nowMillis < it.expiresAtMillis }
            .sortedByDescending { it.postedAtMillis }

        var unreadCount = 0
        for (notif in activeNotifications) {
            if (!notif.isOngoing && notif.kind == ActivityKind.NOTIFICATION) {
                unreadCount++
            }
            val item: IslandItem? = when (notif.kind) {
                ActivityKind.CALL -> if (settings.callLiveEnabled) {
                    IslandItem.CallItem(notif)
                } else null

                ActivityKind.NOTIFICATION -> if (settings.notificationsEnabled) {
                    IslandItem.NotificationItem(notif)
                } else null

                ActivityKind.TIMER -> if (settings.timerEnabled && settings.ongoingLiveActivitiesEnabled) {
                    val isCountDown = notif.chronometerCountDown ||
                        (!notif.isPaused && notif.usesChronometer && notif.baseTimeMillis > nowMillis + 1_500L)
                    val elapsedOrRem = when {
                        notif.isPaused -> notif.pausedDurationMs.coerceAtLeast(0L)
                        notif.usesChronometer && notif.baseTimeMillis > 0L -> if (isCountDown) {
                            (notif.baseTimeMillis - nowMillis).coerceAtLeast(0L)
                        } else {
                            (nowMillis - notif.baseTimeMillis).coerceAtLeast(0L)
                        }
                        else -> notif.pausedDurationMs.coerceAtLeast(0L)
                    }
                    IslandItem.TimerItem(
                        id = "notif:${notif.key}",
                        label = notif.title.ifBlank { if (isCountDown) "計時器" else "碼錶" },
                        remainingMs = elapsedOrRem,
                        totalMs = 0L,
                        isPaused = notif.isPaused,
                        isCountDown = isCountDown,
                        externalActivity = notif,
                        displayFallback = notif.displayTimeFallback,
                        liveBaseTimeMillis = if (!notif.isPaused && notif.usesChronometer && notif.baseTimeMillis > 0L) {
                            notif.baseTimeMillis
                        } else {
                            0L
                        },
                        accentColor = 0xFFFF9F0A.toInt(),
                    )
                } else null

                ActivityKind.NAVIGATION -> if (settings.navigationLiveEnabled && settings.ongoingLiveActivitiesEnabled) {
                    IslandItem.NavigationItem(notif)
                } else null

                ActivityKind.RECORDING -> if (settings.ongoingLiveActivitiesEnabled) {
                    IslandItem.RecordingItem(notif)
                } else null

                ActivityKind.DOWNLOAD -> if (settings.downloadLiveEnabled && settings.ongoingLiveActivitiesEnabled) {
                    IslandItem.DownloadItem(notif)
                } else null

                ActivityKind.LIVE_ONGOING -> if (settings.ongoingLiveActivitiesEnabled) {
                    IslandItem.LiveOngoingItem(notif)
                } else null

                ActivityKind.MEDIA, ActivityKind.SYSTEM_EVENT -> null
            }
            if (item != null) {
                candidates += priorityOf(notif.kind) to item
            }
        }

        // 4) 音樂播放
        if (settings.musicEnabled && media != null) {
            candidates += priorityOf(ActivityKind.MEDIA) to IslandItem.MusicItem(media)
        }

        val ordered = candidates
            .sortedBy { it.first }
            .map { it.second }

        if (ordered.isEmpty()) {
            return IslandDisplayState(
                visible = settings.persistenceMode == PersistenceMode.ALWAYS_SHOW_PILL,
                primary = IslandItem.IdleItem,
                secondary = null,
                allItems = emptyList(),
                selectedIndex = 0,
                autoExpanded = false,
                unreadCount = 0,
            )
        }

        // 若使用者剛滑動/點選指定活動且該活動仍存在，優先保留它
        val selectedIndex = if (selectedActivityId != null) {
            ordered.indexOfFirst { it.id == selectedActivityId }.takeIf { it >= 0 } ?: 0
        } else 0

        val primary = ordered[selectedIndex]
        val secondary = if (settings.twoPopupsEnabled && ordered.size >= 2) {
            ordered.firstOrNull { it.id != primary.id }
        } else null

        // 若最新通知處於自動展開視窗內且使用者尚未手動收合它
        val autoExpandCandidate = activeNotifications.firstOrNull {
            !it.isOngoing &&
                it.kind == ActivityKind.NOTIFICATION &&
                settings.autoExpandNotifications &&
                nowMillis < it.autoExpandUntilMillis &&
                it.key != manualCollapsedAutoKey
        }
        val autoExpanded = autoExpandCandidate != null &&
            (primary is IslandItem.NotificationItem && primary.activity.key == autoExpandCandidate.key)

        return IslandDisplayState(
            visible = true,
            primary = primary,
            secondary = secondary,
            allItems = ordered,
            selectedIndex = selectedIndex,
            autoExpanded = autoExpanded,
            unreadCount = unreadCount,
        )
    }

    /** 數字越小優先權越高 */
    private fun priorityOf(kind: ActivityKind): Int = when (kind) {
        ActivityKind.SYSTEM_EVENT -> 0
        ActivityKind.CALL -> 1
        ActivityKind.NOTIFICATION -> 2
        ActivityKind.TIMER -> 3
        ActivityKind.NAVIGATION -> 4
        ActivityKind.RECORDING -> 5
        ActivityKind.DOWNLOAD -> 6
        ActivityKind.MEDIA -> 7
        ActivityKind.LIVE_ONGOING -> 8
    }
}
