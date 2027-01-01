package com.aether.dynamic

import com.aether.dynamic.notify.TimerNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerNotificationParserTest {

    @Test
    fun parsesSamsungCountdownWithoutChronometerAndSynthesizesLiveClock() {
        val now = 1_000_000L
        val info = TimerNotificationParser.resolveTimerInfo(
            category = null,
            title = "計時器",
            text = "04:59",
            subText = "",
            shortCriticalText = "",
            remoteTexts = listOf("計時器", "04:59"),
            actionTitles = listOf("暫停", "取消"),
            usesChronometer = false,
            chronometerCountDown = false,
            notificationWhen = 0L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now,
            nowMillis = now,
        )
        assertTrue(info.isCountDown)
        assertFalse(info.isPaused)
        assertTrue(info.usesLiveClock)
        assertEquals(now + 299_000L, info.baseTimeMillis)
        assertEquals(0L, info.pausedDurationMs)
    }

    @Test
    fun parsesSamsungPausedTimerFreezingDuration() {
        val now = 1_000_000L
        val info = TimerNotificationParser.resolveTimerInfo(
            category = null,
            title = "計時器",
            text = "02:30",
            subText = "已暫停",
            shortCriticalText = "",
            remoteTexts = listOf("02:30", "已暫停"),
            actionTitles = listOf("繼續", "重設"),
            usesChronometer = false,
            chronometerCountDown = false,
            notificationWhen = 0L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now,
            nowMillis = now,
        )
        assertTrue(info.isCountDown)
        assertTrue(info.isPaused)
        assertFalse(info.usesLiveClock)
        assertEquals(150_000L, info.pausedDurationMs)
    }

    @Test
    fun parsesSamsungStopwatchWithLapHintAsCountUp() {
        val now = 1_000_000L
        val info = TimerNotificationParser.resolveTimerInfo(
            category = null,
            title = "碼錶",
            text = "00:18.4",
            subText = "",
            shortCriticalText = "",
            remoteTexts = listOf("碼錶", "00:18.4"),
            actionTitles = listOf("計圈", "暫停"),
            usesChronometer = false,
            chronometerCountDown = false,
            notificationWhen = 0L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now,
            nowMillis = now,
        )
        assertFalse(info.isCountDown)
        assertFalse(info.isPaused)
        assertTrue(info.usesLiveClock)
        assertEquals(now - 18_400L, info.baseTimeMillis)
        assertEquals("碼錶", info.cleanLabel)
    }

    @Test
    fun detectsLiveFutureChronometerAsCountdownEvenWithoutFlag() {
        val now = 1_000_000L
        val info = TimerNotificationParser.resolveTimerInfo(
            category = "alarm",
            title = "Timer",
            text = "Running",
            subText = "",
            shortCriticalText = "",
            remoteTexts = emptyList(),
            actionTitles = listOf("Pause", "+1 min"),
            usesChronometer = true,
            chronometerCountDown = false,
            notificationWhen = now + 60_000L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now,
            nowMillis = now,
        )
        assertTrue(info.isCountDown)
        assertTrue(info.usesLiveClock)
        assertEquals(now + 60_000L, info.baseTimeMillis)
    }

    @Test
    fun detectsGoogleClockPastChronometerAsStopwatch() {
        val now = 1_000_000L
        val info = TimerNotificationParser.resolveTimerInfo(
            category = "stopwatch",
            title = "Stopwatch",
            text = "",
            subText = "",
            shortCriticalText = "",
            remoteTexts = emptyList(),
            actionTitles = listOf("Lap", "Pause"),
            usesChronometer = true,
            chronometerCountDown = false,
            notificationWhen = now - 45_000L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now,
            nowMillis = now,
        )
        assertFalse(info.isCountDown)
        assertFalse(info.isPaused)
        assertTrue(info.usesLiveClock)
        assertEquals(now - 45_000L, info.baseTimeMillis)
    }

    @Test
    fun ignoresWallClockAlarmTimeStrings() {
        assertNull(TimerNotificationParser.parseDurationMs("上午 07:30 鬧鐘"))
        assertNull(TimerNotificationParser.parseDurationMs("Upcoming alarm 08:15 AM"))
        assertEquals(185_000L, TimerNotificationParser.parseDurationMs("3 分 5 秒"))
    }

    @Test
    fun parsesMinutesOnlyChineseAndEnglishCountdowns() {
        assertEquals(300_000L, TimerNotificationParser.parseDurationMs("剩餘 5 分鐘"))
        assertEquals(300_000L, TimerNotificationParser.parseDurationMs("5 分"))
        assertEquals(4_800_000L, TimerNotificationParser.parseDurationMs("1 小時 20 分"))
        assertEquals(300_000L, TimerNotificationParser.parseDurationMs("5 min left"))
        assertEquals(4_800_000L, TimerNotificationParser.parseDurationMs("1 hr 20 min"))
    }

    @Test
    fun parsesThreeDigitMillisStopwatch() {
        assertEquals(18_456L, TimerNotificationParser.parseDurationMs("00:18.456"))
    }

    @Test
    fun prefersExactColonDurationOverCoarseShortCriticalText() {
        val now = 1_000_000L
        val info = TimerNotificationParser.resolveTimerInfo(
            category = null,
            title = "計時器",
            text = "04:42",
            subText = "",
            shortCriticalText = "5 分",
            remoteTexts = listOf("計時器", "04:42"),
            actionTitles = listOf("暫停", "取消"),
            usesChronometer = false,
            chronometerCountDown = false,
            notificationWhen = 0L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now,
            nowMillis = now,
        )
        assertTrue(info.isCountDown)
        assertTrue(info.usesLiveClock)
        assertEquals(now + 282_000L, info.baseTimeMillis)
    }

    @Test
    fun treatsFutureNotificationWhenAsLiveCountdownEvenWithoutChronometerFlag() {
        val now = 1_000_000L
        val info = TimerNotificationParser.resolveTimerInfo(
            category = null,
            title = "計時器",
            text = "剩餘 5 分鐘",
            subText = "",
            shortCriticalText = "5 分",
            remoteTexts = emptyList(),
            actionTitles = listOf("暫停", "取消"),
            usesChronometer = false,
            chronometerCountDown = false,
            notificationWhen = now + 295_000L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now - 5_000L,
            nowMillis = now,
        )
        assertTrue(info.isCountDown)
        assertTrue(info.usesLiveClock)
        assertEquals(now + 295_000L, info.baseTimeMillis)
    }

    @Test
    fun stalePostedAtDoesNotClampCountdownToZero() {
        val now = 1_000_000L
        val info = TimerNotificationParser.resolveTimerInfo(
            category = null,
            title = "計時器",
            text = "剩餘 5 分鐘",
            subText = "",
            shortCriticalText = "",
            remoteTexts = emptyList(),
            actionTitles = listOf("暫停"),
            usesChronometer = false,
            chronometerCountDown = false,
            notificationWhen = 0L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now - 600_000L,
            nowMillis = now,
        )
        assertTrue(info.isCountDown)
        assertTrue(info.usesLiveClock)
        assertEquals(now + 300_000L, info.baseTimeMillis)
    }

    @Test
    fun ignoresZeroZeroPlaceholderBeforeRealCountdownDuration() {
        assertEquals(
            293_000L,
            TimerNotificationParser.parseBestDurationMs(listOf("00:00", "計時器", "04:53")),
        )
        assertEquals(
            0L,
            TimerNotificationParser.parseBestDurationMs(listOf("00:00")),
        )
    }

    @Test
    fun normalizesFullwidthAndSpacedColonsAndStripsWallClockEndTimes() {
        assertEquals(293_000L, TimerNotificationParser.parseDurationMs("04：53"))
        assertEquals(293_000L, TimerNotificationParser.parseDurationMs("04 : 53"))
        assertEquals(293_000L, TimerNotificationParser.parseDurationMs("剩餘 04:53（下午 3:45 結束）"))
        assertNull(TimerNotificationParser.parseDurationMs("倒數計時 · 下午 3:45 結束"))
        assertEquals(0L, TimerNotificationParser.parseDurationMs("-00:05"))
    }

    @Test
    fun pickBestChronometerSkipsUninitializedPlaceholderAndSelectsFutureCountdown() {
        val now = 1_000_000L
        val picked = TimerNotificationParser.pickBestChronometer(
            listOf(
                com.aether.dynamic.notify.ChronometerCandidate(epochMillis = now + 50L, isCountDown = false, text = "00:00"),
                com.aether.dynamic.notify.ChronometerCandidate(epochMillis = now + 180_000L, isCountDown = true, text = "03:00"),
            ),
            nowMillis = now,
        )
        assertEquals(now + 180_000L, picked?.epochMillis)
        assertTrue(picked?.isCountDown == true)

        assertNull(
            TimerNotificationParser.pickBestChronometer(
                listOf(com.aether.dynamic.notify.ChronometerCandidate(epochMillis = now, isCountDown = false, text = "00:00")),
                nowMillis = now,
            )
        )
    }

    @Test
    fun ignoresPastNotificationWhenOnCountdownAndSynthesizesFromTextSeconds() {
        val now = 1_000_000L
        val info = TimerNotificationParser.resolveTimerInfo(
            category = null,
            title = "計時器",
            text = "04:53",
            subText = "",
            shortCriticalText = "",
            remoteTexts = listOf("00:00", "04:53"),
            actionTitles = listOf("暫停", "取消"),
            usesChronometer = true,
            chronometerCountDown = true,
            notificationWhen = now,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now - 5_000L,
            nowMillis = now,
            channelId = "timer_running",
        )
        assertTrue(info.isCountDown)
        assertTrue(info.usesLiveClock)
        assertEquals(now + 293_000L, info.baseTimeMillis)
    }

    @Test
    fun usesChannelIdAndExtraDeadlineEpoch() {
        val now = 1_000_000L
        val stopwatch = TimerNotificationParser.resolveTimerInfo(
            category = null,
            title = "Clock",
            text = "00:12",
            subText = "",
            shortCriticalText = "",
            remoteTexts = emptyList(),
            actionTitles = emptyList(),
            usesChronometer = false,
            chronometerCountDown = false,
            notificationWhen = 0L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now,
            nowMillis = now,
            channelId = "clock_stopwatch_channel",
        )
        assertFalse(stopwatch.isCountDown)

        val countdown = TimerNotificationParser.resolveTimerInfo(
            category = null,
            title = "Clock",
            text = "Running",
            subText = "",
            shortCriticalText = "",
            remoteTexts = emptyList(),
            actionTitles = emptyList(),
            usesChronometer = false,
            chronometerCountDown = false,
            notificationWhen = 0L,
            rvChronometerBaseEpoch = 0L,
            postedAtMillis = now,
            nowMillis = now,
            channelId = "clock_timer_channel",
            extraDeadlineEpoch = now + 95_000L,
        )
        assertTrue(countdown.isCountDown)
        assertTrue(countdown.usesLiveClock)
        assertEquals(now + 95_000L, countdown.baseTimeMillis)
    }

    @Test
    fun clockStabilizerHoldsMonotonicAcrossJitterButAcceptsResetAndAddMinute() {
        val now = 1_000_000L
        val existing = com.aether.dynamic.island.NotificationActivity(
            key = "sw",
            packageName = "com.sec.android.app.clockpackage",
            appLabel = "Clock",
            kind = com.aether.dynamic.island.ActivityKind.TIMER,
            title = "碼錶",
            text = "00:10",
            usesChronometer = true,
            chronometerCountDown = false,
            baseTimeMillis = now - 10_200L,
        )
        val jittered = existing.copy(baseTimeMillis = now - 11_000L)
        assertEquals(
            existing.baseTimeMillis,
            com.aether.dynamic.notify.TimerClockStabilizer.stabilize(existing, jittered, now).baseTimeMillis,
        )

        val reset = existing.copy(baseTimeMillis = now - 100L)
        assertEquals(
            reset.baseTimeMillis,
            com.aether.dynamic.notify.TimerClockStabilizer.stabilize(existing, reset, now).baseTimeMillis,
        )

        val existingCd = existing.copy(chronometerCountDown = true, baseTimeMillis = now + 60_000L)
        val addedMin = existingCd.copy(baseTimeMillis = now + 120_000L)
        assertEquals(
            addedMin.baseTimeMillis,
            com.aether.dynamic.notify.TimerClockStabilizer.stabilize(existingCd, addedMin, now).baseTimeMillis,
        )
    }
}
