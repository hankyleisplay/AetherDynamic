package com.aether.dynamic.notify

import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.island.NotificationActivity
import kotlin.math.abs

/** 解析後的計時器 / 碼錶狀態（純 Kotlin 模型，方便 JVM 單元測試） */
data class ParsedTimerInfo(
    val isCountDown: Boolean,
    val isPaused: Boolean,
    val usesLiveClock: Boolean,
    val baseTimeMillis: Long,
    val pausedDurationMs: Long,
    val displayFallback: String,
    val cleanLabel: String,
)

/** Visible Chronometer node extracted from notification RemoteViews. */
data class ChronometerCandidate(
    val epochMillis: Long,
    val isCountDown: Boolean,
    val text: String = "",
)

/** Prevents per-second OEM whole-second notification updates from jittering running millisecond timers. */
object TimerClockStabilizer {
    fun stabilize(
        existing: NotificationActivity?,
        incoming: NotificationActivity,
        nowMillis: Long,
    ): NotificationActivity {
        if (existing == null || existing.key != incoming.key) return incoming
        if (incoming.kind != ActivityKind.TIMER || existing.kind != ActivityKind.TIMER) return incoming
        if (incoming.isPaused || existing.isPaused) return incoming
        if (!incoming.usesChronometer || !existing.usesChronometer) return incoming
        if (incoming.baseTimeMillis <= 0L || existing.baseTimeMillis <= 0L) return incoming
        if (incoming.chronometerCountDown != existing.chronometerCountDown) return incoming

        // Preserve genuine stopwatch reset (freshly restarted near 0s while previously >= 1.8s)
        if (!incoming.chronometerCountDown &&
            (nowMillis - incoming.baseTimeMillis) in 0L..800L &&
            (nowMillis - existing.baseTimeMillis) >= 1_800L
        ) {
            return incoming
        }

        // Preserve existing baseTimeMillis when incoming drift is purely OEM whole-second jitter
        return if (abs(incoming.baseTimeMillis - existing.baseTimeMillis) <= 2_200L) {
            incoming.copy(baseTimeMillis = existing.baseTimeMillis)
        } else {
            incoming
        }
    }
}

/**
 * 系統計時器 / 碼錶通知解析器：
 * 支援三星時鐘（RemoteViews + 無 Chronometer + 暫停文字）、Google 時鐘、以及其他 OEM 時鐘 App，
 * 自動區分「倒數計時器」與「碼錶（正計時）」，並在 OEM 僅提供文字時間時合成即時跳動基準。
 */
object TimerNotificationParser {

    private val WALL_CLOCK_MARKERS = listOf(
        "am", "pm", "上午", "下午", "鬧鐘", "alarm", "即將響起", "upcoming",
    )

    private val STOPWATCH_HINTS = listOf(
        "碼錶", "碼表", "stopwatch", "計圈", "圈數", "分圈", "lap",
    )

    private val COUNTDOWN_HINTS = listOf(
        "倒數", "計時器", "剩餘", "timer", "countdown", "remaining", "+1", "+ 1",
    )

    private val PAUSED_TEXT_HINTS = listOf(
        "已暫停", "暫停中", "paused", "stopped",
    )

    private val RESUME_ACTION_HINTS = listOf(
        "繼續", "恢復", "resume", "開始", "start",
    )

    private val PAUSE_ACTION_HINTS = listOf(
        "暫停", "pause",
    )

    private val HMS_REGEX = Regex("""(?<!\d)(\d{1,2}):(\d{2}):(\d{2})(?:\.(\d{1,3}))?(?!\d)""")
    private val MS_REGEX = Regex("""(?<!\d)(\d{1,3}):(\d{2})(?:\.(\d{1,3}))?(?!\d)""")
    private val NEGATIVE_TIME_REGEX = Regex("""[-−]\s*\d{1,3}:\d{2}(?::\d{2})?""")
    private val WALL_CLOCK_SUBSTRING_REGEXES = listOf(
        Regex("""(?:結束時間|結束於|ends?\s*at)\s*[:：]?\s*(?:上午|下午|am|pm)?\s*\d{1,2}\s*:\s*\d{2}(?:\s*(?:am|pm))?""", RegexOption.IGNORE_CASE),
        Regex("""(?:上午|下午|am|pm)\s*\d{1,2}\s*:\s*\d{2}""", RegexOption.IGNORE_CASE),
        Regex("""\d{1,2}\s*:\s*\d{2}\s*(?:am|pm)""", RegexOption.IGNORE_CASE),
    )
    private val SPACED_COLON_REGEX = Regex("""(\d)\s*:\s*(\d)""")
    private val VERBAL_DURATION_REGEX = Regex(
        """(?<![a-zA-Z\d])(?:(\d+)\s*(?:小時|時|hours?|hrs?|h)(?![a-zA-Z]))?\s*(?:(\d+)\s*(?:分鐘|分|minutes?|mins?|m)(?![a-zA-Z]))?\s*(?:(\d+)\s*(?:秒鐘|秒|seconds?|secs?|s)(?![a-zA-Z]))?""",
        RegexOption.IGNORE_CASE,
    )
    private val PURE_TIME_REGEX = Regex(
        """^[\d\s:：.,./\-−hms小時分秒鐘hoursminsec]+$""",
        RegexOption.IGNORE_CASE,
    )

    private fun parseFracMillis(frac: String): Long = when (frac.length) {
        1 -> (frac.toLongOrNull() ?: 0L) * 100L
        2 -> (frac.toLongOrNull() ?: 0L) * 10L
        3 -> frac.toLongOrNull() ?: 0L
        else -> 0L
    }

    private fun normalizeColonText(raw: String): String {
        var out = raw.replace('：', ':')
        out = SPACED_COLON_REGEX.replace(out, "$1:$2")
        out = SPACED_COLON_REGEX.replace(out, "$1:$2")
        return out.trim()
    }

    private fun stripWallClockSubstrings(normalized: String): String {
        var out = normalized
        for (regex in WALL_CLOCK_SUBSTRING_REGEXES) {
            out = regex.replace(out, " ")
        }
        return out.trim()
    }

    private fun isIgnoredWallClock(raw: String): Boolean {
        val lower = raw.trim().lowercase()
        val hasExplicitTimerHint = COUNTDOWN_HINTS.any { lower.contains(it) } ||
            STOPWATCH_HINTS.any { lower.contains(it) }
        return !hasExplicitTimerHint && WALL_CLOCK_MARKERS.any { lower.contains(it) }
    }

    private fun parseColonDurationMs(raw: String): Long? {
        val normalized = normalizeColonText(raw)
        if (normalized.isEmpty()) return null
        val cleaned = stripWallClockSubstrings(normalized)
        if (cleaned.isEmpty() || isIgnoredWallClock(cleaned)) return null

        // Clamp negative overtime strings (e.g. "-00:05") safely to 0L instead of misparsing as remaining time
        if (NEGATIVE_TIME_REGEX.containsMatchIn(cleaned)) {
            val positiveRemainder = NEGATIVE_TIME_REGEX.replace(cleaned, " ").trim()
            if (HMS_REGEX.find(positiveRemainder) == null && MS_REGEX.find(positiveRemainder) == null) {
                return 0L
            }
            return parseColonDurationMs(positiveRemainder)
        }

        HMS_REGEX.find(cleaned)?.let { m ->
            val h = m.groupValues[1].toLongOrNull() ?: return@let
            val min = m.groupValues[2].toLongOrNull() ?: return@let
            val s = m.groupValues[3].toLongOrNull() ?: return@let
            if (min in 0..59 && s in 0..59) {
                return ((h * 3600L + min * 60L + s) * 1000L) + parseFracMillis(m.groupValues[4])
            }
        }
        MS_REGEX.find(cleaned)?.let { m ->
            val min = m.groupValues[1].toLongOrNull() ?: return@let
            val s = m.groupValues[2].toLongOrNull() ?: return@let
            if (s in 0..59) {
                return ((min * 60L + s) * 1000L) + parseFracMillis(m.groupValues[3])
            }
        }
        return null
    }

    private fun parseVerbalDurationMs(raw: String, requireSeconds: Boolean): Long? {
        val text = raw.trim()
        if (text.isEmpty() || isIgnoredWallClock(text)) return null
        VERBAL_DURATION_REGEX.findAll(text).forEach { m ->
            val hasH = m.groupValues[1].isNotEmpty()
            val hasM = m.groupValues[2].isNotEmpty()
            val hasS = m.groupValues[3].isNotEmpty()
            if (!hasH && !hasM && !hasS) return@forEach
            if (requireSeconds && !hasS) return@forEach
            val h = m.groupValues[1].toLongOrNull() ?: 0L
            val min = m.groupValues[2].toLongOrNull() ?: 0L
            val s = m.groupValues[3].toLongOrNull() ?: 0L
            val total = (h * 3600L + min * 60L + s) * 1000L
            if (total > 0L || (hasS && s == 0L)) {
                return total
            }
        }
        return null
    }

    /** Picks the best visible Chronometer node while ignoring uninitialized 00:00 placeholders. */
    fun pickBestChronometer(
        candidates: List<ChronometerCandidate>,
        nowMillis: Long,
    ): ChronometerCandidate? {
        val valid = candidates.filter { it.epochMillis > 0L }
        if (valid.isEmpty()) return null
        valid.firstOrNull { it.isCountDown && it.epochMillis > nowMillis + 500L }?.let { return it }
        valid.firstOrNull { it.epochMillis > nowMillis + 1_500L }?.let { return it }
        valid.firstOrNull { c ->
            val parsedText = if (c.text.isNotBlank()) parseDurationMs(c.text) else null
            (parsedText != null && parsedText > 0L) || abs(c.epochMillis - nowMillis) >= 1_500L
        }?.let { return it }
        return null
    }

    /** 從多個候選文字優先挑選正值（> 0）且最精確的時間長度（冒號秒數 > 口語含秒 > 口語僅時/分），無正值時才回傳 0L */
    fun parseBestDurationMs(candidates: List<String>): Long? {
        candidates.firstNotNullOfOrNull { c -> parseColonDurationMs(c)?.takeIf { it > 0L } }?.let { return it }
        candidates.firstNotNullOfOrNull { c -> parseVerbalDurationMs(c, requireSeconds = true)?.takeIf { it > 0L } }?.let { return it }
        candidates.firstNotNullOfOrNull { c -> parseVerbalDurationMs(c, requireSeconds = false)?.takeIf { it > 0L } }?.let { return it }

        candidates.firstNotNullOfOrNull { parseColonDurationMs(it) }?.let { return it }
        candidates.firstNotNullOfOrNull { parseVerbalDurationMs(it, requireSeconds = true) }?.let { return it }
        return candidates.firstNotNullOfOrNull { parseVerbalDurationMs(it, requireSeconds = false) }
    }

    /** 從通知文字解析時間長度（毫秒），排除上午/下午鬧鐘時間 */
    fun parseDurationMs(raw: String): Long? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        parseColonDurationMs(text)?.let { return it }
        if (isIgnoredWallClock(text)) return null
        return parseVerbalDurationMs(text, requireSeconds = true)
            ?: parseVerbalDurationMs(text, requireSeconds = false)
    }

    /** 判斷計時器 / 碼錶是否處於暫停狀態 */
    fun detectPaused(
        title: String,
        text: String,
        subText: String,
        shortCriticalText: String,
        remoteTexts: List<String>,
        actionTitles: List<String>,
    ): Boolean {
        val combinedText = (listOf(title, text, subText, shortCriticalText) + remoteTexts)
            .joinToString(" ")
            .lowercase()
        if (PAUSED_TEXT_HINTS.any { combinedText.contains(it) }) {
            return true
        }
        val lowerActions = actionTitles.map { it.lowercase() }
        val hasPause = lowerActions.any { act -> PAUSE_ACTION_HINTS.any { act.contains(it) } }
        val hasResume = lowerActions.any { act -> RESUME_ACTION_HINTS.any { act.contains(it) } }
        return hasResume && !hasPause
    }

    /** 判斷是否為倒數計時（true）或碼錶正計時（false） */
    fun detectIsCountDown(
        category: String?,
        title: String,
        text: String,
        subText: String,
        shortCriticalText: String,
        remoteTexts: List<String>,
        actionTitles: List<String>,
        chronometerCountDown: Boolean,
        chronometerBaseEpoch: Long,
        nowMillis: Long,
        channelId: String? = null,
    ): Boolean {
        if (chronometerCountDown) return true
        if (chronometerBaseEpoch > nowMillis + 1_500L) return true

        val cat = category?.lowercase().orEmpty()
        val chan = channelId?.lowercase().orEmpty()
        if (chan.contains("stopwatch") || chan.contains("碼錶") || chan.contains("碼表")) {
            return false
        }
        val combined = (listOf(title, text, subText, shortCriticalText) + remoteTexts + actionTitles)
            .joinToString(" ")
            .lowercase()

        if (cat == "stopwatch" || STOPWATCH_HINTS.any { combined.contains(it) }) {
            return false
        }
        if (chan.contains("timer") || chan.contains("countdown") || chan.contains("計時器") || chan.contains("倒數")) {
            return true
        }
        if (COUNTDOWN_HINTS.any { combined.contains(it) }) {
            return true
        }
        if (chronometerBaseEpoch in 1..nowMillis) {
            return false
        }
        return true
    }

    /** 融合 Chronometer、shortCriticalText、一般文字、Extras 與 RemoteViews 內容，產出穩定的計時器 / 碼錶狀態 */
    fun resolveTimerInfo(
        category: String?,
        title: String,
        text: String,
        subText: String,
        shortCriticalText: String,
        remoteTexts: List<String>,
        actionTitles: List<String>,
        usesChronometer: Boolean,
        chronometerCountDown: Boolean,
        notificationWhen: Long,
        rvChronometerBaseEpoch: Long,
        postedAtMillis: Long,
        nowMillis: Long,
        channelId: String? = null,
        extraDeadlineEpoch: Long = 0L,
    ): ParsedTimerInfo {
        val candidates = (listOf(shortCriticalText, text, title, subText) + remoteTexts)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val hintEpoch = maxOf(
            if (rvChronometerBaseEpoch > nowMillis + 500L) rvChronometerBaseEpoch else 0L,
            if (extraDeadlineEpoch > nowMillis + 500L) extraDeadlineEpoch else 0L,
            if (notificationWhen > nowMillis + 1_500L) notificationWhen else 0L,
        )

        val isPaused = detectPaused(
            title = title,
            text = text,
            subText = subText,
            shortCriticalText = shortCriticalText,
            remoteTexts = remoteTexts,
            actionTitles = actionTitles,
        )

        val initialIsCountDown = detectIsCountDown(
            category = category,
            title = title,
            text = text,
            subText = subText,
            shortCriticalText = shortCriticalText,
            remoteTexts = remoteTexts,
            actionTitles = actionTitles,
            chronometerCountDown = chronometerCountDown,
            chronometerBaseEpoch = if (hintEpoch > 0L) hintEpoch else rvChronometerBaseEpoch,
            nowMillis = nowMillis,
            channelId = channelId,
        )

        val effectiveBaseEpoch = when {
            rvChronometerBaseEpoch > 0L && (!initialIsCountDown || rvChronometerBaseEpoch > nowMillis + 500L) ->
                rvChronometerBaseEpoch
            extraDeadlineEpoch > nowMillis + 500L ->
                extraDeadlineEpoch
            notificationWhen > nowMillis + 1_500L ->
                notificationWhen
            usesChronometer && !initialIsCountDown && notificationWhen > 0L ->
                notificationWhen
            else -> 0L
        }

        val parsedDurationMs = parseBestDurationMs(candidates)

        val resolvedIsCountDown: Boolean
        val usesLiveClock: Boolean
        val baseTimeMillis: Long
        val pausedDurationMs: Long
        var displayFallback = ""

        when {
            !isPaused && initialIsCountDown && parsedDurationMs != null && parsedDurationMs > 0L && effectiveBaseEpoch <= nowMillis + 500L -> {
                resolvedIsCountDown = true
                usesLiveClock = true
                baseTimeMillis = nowMillis + parsedDurationMs
                pausedDurationMs = 0L
            }

            !isPaused && effectiveBaseEpoch > 0L -> {
                resolvedIsCountDown = if (effectiveBaseEpoch > nowMillis + 1_500L) true else initialIsCountDown
                usesLiveClock = true
                baseTimeMillis = effectiveBaseEpoch
                pausedDurationMs = 0L
            }

            isPaused && parsedDurationMs != null -> {
                resolvedIsCountDown = initialIsCountDown
                usesLiveClock = false
                baseTimeMillis = 0L
                pausedDurationMs = parsedDurationMs
            }

            !isPaused && parsedDurationMs != null -> {
                resolvedIsCountDown = initialIsCountDown
                val reference = postedAtMillis.takeIf { it > 0L && it <= nowMillis } ?: nowMillis
                baseTimeMillis = if (resolvedIsCountDown) {
                    val candidate = reference + parsedDurationMs
                    if (candidate > nowMillis) candidate else nowMillis + parsedDurationMs
                } else {
                    (reference - parsedDurationMs).coerceAtLeast(1L)
                }
                usesLiveClock = true
                pausedDurationMs = 0L
            }

            isPaused && effectiveBaseEpoch > 0L -> {
                resolvedIsCountDown = initialIsCountDown
                usesLiveClock = false
                baseTimeMillis = 0L
                pausedDurationMs = if (resolvedIsCountDown) {
                    (effectiveBaseEpoch - nowMillis).coerceAtLeast(0L)
                } else {
                    (nowMillis - effectiveBaseEpoch).coerceAtLeast(0L)
                }
            }

            else -> {
                resolvedIsCountDown = initialIsCountDown
                usesLiveClock = false
                baseTimeMillis = 0L
                pausedDurationMs = 0L
                displayFallback = shortCriticalText.ifBlank { text }.ifBlank { title }.trim()
            }
        }

        val cleanLabel = pickCleanLabel(
            isCountDown = resolvedIsCountDown,
            title = title,
            subText = subText,
            remoteTexts = remoteTexts,
        )

        return ParsedTimerInfo(
            isCountDown = resolvedIsCountDown,
            isPaused = isPaused,
            usesLiveClock = usesLiveClock,
            baseTimeMillis = baseTimeMillis,
            pausedDurationMs = pausedDurationMs,
            displayFallback = displayFallback,
            cleanLabel = cleanLabel,
        )
    }

    private fun pickCleanLabel(
        isCountDown: Boolean,
        title: String,
        subText: String,
        remoteTexts: List<String>,
    ): String {
        val defaultLabel = if (isCountDown) "計時器" else "碼錶"
        val labelCandidates = listOf(title, subText) + remoteTexts
        for (raw in labelCandidates) {
            val s = raw.trim()
            if (s.isEmpty()) continue
            if (PURE_TIME_REGEX.matches(s)) continue
            val lower = s.lowercase()
            if (PAUSED_TEXT_HINTS.any { lower == it }) continue
            if (s.length <= 24) return s
        }
        return defaultLabel
    }
}
