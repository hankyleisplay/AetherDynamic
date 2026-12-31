package com.aether.dynamic

import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.notify.NotificationClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationClassifierTest {

    @Test
    fun allAppsEnabledAllowsAnyAppExceptSelfAndBlocked() {
        assertFalse(
            NotificationClassifier.shouldProcessApp(
                packageName = "com.aether.dynamic",
                selfPackage = "com.aether.dynamic",
                allAppsEnabled = true,
                allowedPackages = emptySet(),
                blockedPackages = emptySet(),
            )
        )
        assertTrue(
            NotificationClassifier.shouldProcessApp(
                packageName = "jp.naver.line.android",
                selfPackage = "com.aether.dynamic",
                allAppsEnabled = true,
                allowedPackages = emptySet(),
                blockedPackages = setOf("com.spam.app"),
            )
        )
        assertFalse(
            NotificationClassifier.shouldProcessApp(
                packageName = "com.spam.app",
                selfPackage = "com.aether.dynamic",
                allAppsEnabled = true,
                allowedPackages = emptySet(),
                blockedPackages = setOf("com.spam.app"),
            )
        )
    }

    @Test
    fun allowListModeOnlyAllowsExplicitPackages() {
        assertTrue(
            NotificationClassifier.shouldProcessApp(
                packageName = "com.whatsapp",
                selfPackage = "com.aether.dynamic",
                allAppsEnabled = false,
                allowedPackages = setOf("com.whatsapp"),
                blockedPackages = emptySet(),
            )
        )
        assertFalse(
            NotificationClassifier.shouldProcessApp(
                packageName = "com.other.app",
                selfPackage = "com.aether.dynamic",
                allAppsEnabled = false,
                allowedPackages = setOf("com.whatsapp"),
                blockedPackages = emptySet(),
            )
        )
    }

    @Test
    fun noiseFilterDropsGroupSummaryMediaStyleAndSystemClutter() {
        assertTrue(
            NotificationClassifier.isNoiseNotification(
                packageName = "jp.naver.line.android",
                template = null,
                isGroupSummary = true,
                isOngoing = false,
                title = "LINE",
                text = "3 則訊息",
                subText = "",
                hasProgress = false,
                usesChronometer = false,
            )
        )
        assertTrue(
            NotificationClassifier.isNoiseNotification(
                packageName = "com.spotify.music",
                template = "android.app.Notification\$MediaStyle",
                isGroupSummary = false,
                isOngoing = true,
                title = "Song",
                text = "Artist",
                subText = "",
                hasProgress = false,
                usesChronometer = false,
            )
        )
        assertTrue(
            NotificationClassifier.isNoiseNotification(
                packageName = "android",
                template = null,
                isGroupSummary = false,
                isOngoing = true,
                title = "USB 偵錯已連線",
                text = "",
                subText = "",
                hasProgress = false,
                usesChronometer = false,
            )
        )
        assertFalse(
            NotificationClassifier.isNoiseNotification(
                packageName = "com.google.android.apps.maps",
                template = null,
                isGroupSummary = false,
                isOngoing = true,
                title = "300 公尺後右轉",
                text = "信義路",
                subText = "",
                hasProgress = false,
                usesChronometer = false,
            )
        )
    }

    @Test
    fun classifiesAllLiveActivityKindsAccurately() {
        assertEquals(
            ActivityKind.CALL,
            NotificationClassifier.classifyKind("com.android.dialer", "call", "媽媽", "來電", true, false, 0, false),
        )
        assertEquals(
            ActivityKind.NAVIGATION,
            NotificationClassifier.classifyKind("com.google.android.apps.maps", null, "200 公尺後左轉", "預計 10 分", true, false, 0, false),
        )
        assertEquals(
            ActivityKind.TIMER,
            NotificationClassifier.classifyKind("com.google.android.deskclock", "alarm", "計時器", "倒數中", true, true, 0, false),
        )
        assertEquals(
            ActivityKind.RECORDING,
            NotificationClassifier.classifyKind("com.android.systemui", null, "正在錄製螢幕", "", true, true, 0, false),
        )
        assertEquals(
            ActivityKind.DOWNLOAD,
            NotificationClassifier.classifyKind("com.android.chrome", "progress", "更新檔", "50%", true, false, 100, false),
        )
        assertEquals(
            ActivityKind.LIVE_ONGOING,
            NotificationClassifier.classifyKind("com.ubercab.eats", null, "外送員距離您 500 公尺", "預計 5 分鐘", true, false, 0, false),
        )
        assertEquals(
            ActivityKind.NOTIFICATION,
            NotificationClassifier.classifyKind("jp.naver.line.android", "msg", "小明", "嗨！", false, false, 0, false),
        )
    }

    @Test
    fun samsungClockRemoteViewsAndPausedTimersAreClassifiedProperly() {
        // Samsung Clock RemoteViews-only notification must not be dropped as noise
        assertFalse(
            NotificationClassifier.isNoiseNotification(
                packageName = "com.sec.android.app.clockpackage",
                template = null,
                isGroupSummary = false,
                isOngoing = true,
                title = "",
                text = "",
                subText = "",
                hasProgress = false,
                usesChronometer = false,
                shortCriticalText = "",
                hasRemoteViews = true,
            )
        )
        // Paused stopwatch without ongoing/chronometer stays TIMER
        assertEquals(
            ActivityKind.TIMER,
            NotificationClassifier.classifyKind(
                packageName = "com.sec.android.app.clockpackage",
                category = null,
                title = "碼錶",
                text = "00:18.4 已暫停",
                isOngoing = false,
                usesChronometer = false,
                progressMax = 0,
                progressIndeterminate = false,
            )
        )
        // Upcoming alarm reminder must not hijack TIMER
        assertEquals(
            ActivityKind.NOTIFICATION,
            NotificationClassifier.classifyKind(
                packageName = "com.sec.android.app.clockpackage",
                category = null,
                title = "即將響起的鬧鐘",
                text = "上午 07:30",
                isOngoing = false,
                usesChronometer = false,
                progressMax = 0,
                progressIndeterminate = false,
            )
        )
    }
}
