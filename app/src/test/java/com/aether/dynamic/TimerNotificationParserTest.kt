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
}
