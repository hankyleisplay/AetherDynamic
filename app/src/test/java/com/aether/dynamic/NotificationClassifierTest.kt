package com.aether.dynamic

import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.island.IslandBus
import com.aether.dynamic.island.NotificationActivity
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

    @Test
    fun waveletOngoingNotificationsArePreservedAndNotDroppedAsNoiseOrMedia() {
        // Third-party background text must NOT be dropped as OS noise
        assertFalse(
            NotificationClassifier.isNoiseNotification(
                packageName = "com.pittvandewitt.wavelet",
                template = null,
                isGroupSummary = false,
                isOngoing = true,
                title = "Wavelet",
                text = "正在背景執行",
                subText = "",
                hasProgress = false,
                usesChronometer = false,
            )
        )
        assertFalse(
            NotificationClassifier.isNoiseNotification(
                packageName = "com.pittvandewitt.wavelet",
                template = null,
                isGroupSummary = false,
                isOngoing = true,
                title = "Wavelet",
                text = "Wavelet is running in the background",
                subText = "",
                hasProgress = false,
                usesChronometer = false,
            )
        )
        // Minimal blank ongoing notification with contentIntent must still pass
        assertFalse(
            NotificationClassifier.isNoiseNotification(
                packageName = "com.pittvandewitt.wavelet",
                template = null,
                isGroupSummary = false,
                isOngoing = true,
                title = "",
                text = "",
                subText = "",
                hasProgress = false,
                usesChronometer = false,
                hasContentIntent = true,
            )
        )
        // System package "running in the background" must still be filtered out
        assertTrue(
            NotificationClassifier.isNoiseNotification(
                packageName = "android",
                template = null,
                isGroupSummary = false,
                isOngoing = true,
                title = "App 正在背景執行",
                text = "",
                subText = "",
                hasProgress = false,
                usesChronometer = false,
            )
        )
        // CATEGORY_TRANSPORT without MediaSession becomes LIVE_ONGOING instead of dropped MEDIA
        assertEquals(
            ActivityKind.LIVE_ONGOING,
            NotificationClassifier.classifyKind(
                packageName = "com.pittvandewitt.wavelet",
                category = "transport",
                title = "Wavelet",
                text = "Spotify",
                isOngoing = true,
                usesChronometer = false,
                progressMax = 0,
                progressIndeterminate = false,
                hasMediaSession = false,
            )
        )
        assertEquals(
            ActivityKind.MEDIA,
            NotificationClassifier.classifyKind(
                packageName = "com.spotify.music",
                category = "transport",
                title = "Track",
                text = "Artist",
                isOngoing = true,
                usesChronometer = false,
                progressMax = 0,
                progressIndeterminate = false,
                hasMediaSession = true,
            )
        )
    }

    @Test
    fun trimNotificationsProtectsOldOngoingWaveletFromRegularAlertEviction() {
        val wavelet = NotificationActivity(
            key = "wavelet:1",
            packageName = "com.pittvandewitt.wavelet",
            appLabel = "Wavelet",
            kind = ActivityKind.LIVE_ONGOING,
            title = "Wavelet",
            text = "Spotify",
            isOngoing = true,
            postedAtMillis = 1_000L,
            contentIntent = null,
        )
        val regularList = (1..20).map { i ->
            NotificationActivity(
                key = "chat:$i",
                packageName = "jp.naver.line.android",
                appLabel = "LINE",
                kind = ActivityKind.NOTIFICATION,
                title = "Msg $i",
                text = "Body $i",
                isOngoing = false,
                postedAtMillis = 2_000L + i * 1_000L,
                contentIntent = null,
            )
        }
        val trimmed = IslandBus.trimNotifications(listOf(wavelet) + regularList, maxTotal = 12, reservedOngoing = 6)
        assertEquals(12, trimmed.size)
        assertTrue("Expected Wavelet ongoing notification to survive trimming", trimmed.any { it.key == "wavelet:1" })
        assertTrue("Expected newest regular notification to survive trimming", trimmed.any { it.key == "chat:20" })
    }
}
