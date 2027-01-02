package com.aether.dynamic.island

import android.os.SystemClock
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.aether.dynamic.util.Format
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Isolated leaf clock Composables for Power Engine 2.0.
 * High-frequency or periodic text updates stay confined strictly to these leaf nodes so
 * `IslandCapsule`, album art, and optical shaders never recompose for clock or progress ticks.
 */

@Composable
internal fun LiveClockText(
    locale: Locale,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fixedNowMillis: Long? = null,
) {
    val formatter = remember(locale) { SimpleDateFormat("HH:mm", locale) }
    var wallNow by remember(fixedNowMillis) {
        mutableLongStateOf(fixedNowMillis ?: System.currentTimeMillis())
    }
    LaunchedEffect(fixedNowMillis) {
        if (fixedNowMillis != null) {
            wallNow = fixedNowMillis
            return@LaunchedEffect
        }
        while (true) {
            val now = System.currentTimeMillis()
            wallNow = now
            val nextMinuteDelay = (60_000L - (now % 60_000L)).coerceIn(250L, 60_000L)
            delay(nextMinuteDelay + 50L)
        }
    }
    val text = remember(wallNow / 60_000L, formatter) {
        formatter.format(Date(wallNow))
    }
    Text(
        text = text,
        maxLines = 1,
        softWrap = false,
        style = style,
        modifier = modifier,
    )
}

@Composable
internal fun LiveDateText(
    pattern: String,
    locale: Locale,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fixedNowMillis: Long? = null,
) {
    val formatter = remember(pattern, locale) { SimpleDateFormat(pattern, locale) }
    var wallNow by remember(fixedNowMillis) {
        mutableLongStateOf(fixedNowMillis ?: System.currentTimeMillis())
    }
    LaunchedEffect(fixedNowMillis) {
        if (fixedNowMillis != null) {
            wallNow = fixedNowMillis
            return@LaunchedEffect
        }
        while (true) {
            val now = System.currentTimeMillis()
            wallNow = now
            val nextMinuteDelay = (60_000L - (now % 60_000L)).coerceIn(1_000L, 60_000L)
            delay(nextMinuteDelay + 100L)
        }
    }
    val text = remember(wallNow / 60_000L, formatter) {
        formatter.format(Date(wallNow))
    }
    Text(
        text = text,
        maxLines = 1,
        softWrap = false,
        style = style,
        modifier = modifier,
    )
}

@Composable
internal fun LiveRelativeTimeText(
    postedAtMillis: Long,
    isEnglish: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fixedNowMillis: Long? = null,
) {
    var wallNow by remember(postedAtMillis, fixedNowMillis) {
        mutableLongStateOf(fixedNowMillis ?: System.currentTimeMillis())
    }
    LaunchedEffect(postedAtMillis, fixedNowMillis) {
        if (fixedNowMillis != null) {
            wallNow = fixedNowMillis
            return@LaunchedEffect
        }
        while (true) {
            val now = System.currentTimeMillis()
            wallNow = now
            val ageMs = (now - postedAtMillis).coerceAtLeast(0L)
            val sleepMs = when {
                ageMs < 60_000L -> 30_000L
                ageMs < 3_600_000L -> 60_000L
                else -> 300_000L
            }
            delay(sleepMs)
        }
    }
    Text(
        text = Format.relativeTime(postedAtMillis, wallNow, isEnglish = isEnglish),
        maxLines = 1,
        softWrap = false,
        style = style,
        modifier = modifier,
    )
}

@Composable
internal fun LiveElapsedText(
    baseTimeMillis: Long,
    isPaused: Boolean,
    pausedDurationMs: Long,
    style: TextStyle,
    modifier: Modifier = Modifier,
    prefix: String = "",
    fallbackText: String = "",
    showWhenZero: Boolean = true,
    fixedNowMillis: Long? = null,
) {
    var wallNow by remember(baseTimeMillis, isPaused, fixedNowMillis) {
        mutableLongStateOf(fixedNowMillis ?: System.currentTimeMillis())
    }
    LaunchedEffect(baseTimeMillis, isPaused, fixedNowMillis) {
        if (fixedNowMillis != null || isPaused || baseTimeMillis <= 0L) {
            if (fixedNowMillis != null) wallNow = fixedNowMillis
            return@LaunchedEffect
        }
        while (true) {
            wallNow = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val elapsedMs = when {
        isPaused -> pausedDurationMs.coerceAtLeast(0L)
        baseTimeMillis > 0L -> (wallNow - baseTimeMillis).coerceAtLeast(0L)
        else -> 0L
    }
    val formatted = when {
        elapsedMs > 0L || (showWhenZero && baseTimeMillis > 0L) -> "$prefix${Format.durationWithHours(elapsedMs)}"
        else -> fallbackText
    }
    if (formatted.isNotEmpty()) {
        Text(
            text = formatted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            style = style,
            modifier = modifier,
        )
    }
}

@Composable
internal fun LiveCountdownLeafText(
    id: String,
    remainingMs: Long,
    isPaused: Boolean,
    isCountDown: Boolean,
    anchorWallBaseMillis: Long,
    displayFallback: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    endAtElapsedRealtimeMs: Long = 0L,
    fixedNowMillis: Long? = null,
) {
    var liveMs by remember(id, isPaused, isCountDown, anchorWallBaseMillis, endAtElapsedRealtimeMs, fixedNowMillis) {
        mutableLongStateOf(
            when {
                isPaused -> remainingMs.coerceAtLeast(0L)
                fixedNowMillis != null && anchorWallBaseMillis > 0L && isCountDown ->
                    (anchorWallBaseMillis - fixedNowMillis).coerceAtLeast(0L)
                fixedNowMillis != null && anchorWallBaseMillis > 0L ->
                    (fixedNowMillis - anchorWallBaseMillis).coerceAtLeast(0L)
                endAtElapsedRealtimeMs > 0L && isCountDown ->
                    (endAtElapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                anchorWallBaseMillis > 0L && isCountDown ->
                    (anchorWallBaseMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                anchorWallBaseMillis > 0L ->
                    (System.currentTimeMillis() - anchorWallBaseMillis).coerceAtLeast(0L)
                else -> remainingMs.coerceAtLeast(0L)
            }
        )
    }
    LaunchedEffect(id, isPaused, isCountDown, anchorWallBaseMillis, endAtElapsedRealtimeMs, fixedNowMillis) {
        if (fixedNowMillis != null || isPaused || (anchorWallBaseMillis <= 0L && endAtElapsedRealtimeMs <= 0L)) {
            return@LaunchedEffect
        }
        while (true) {
            val next = when {
                endAtElapsedRealtimeMs > 0L && isCountDown ->
                    (endAtElapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                isCountDown ->
                    (anchorWallBaseMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                else ->
                    (System.currentTimeMillis() - anchorWallBaseMillis).coerceAtLeast(0L)
            }
            liveMs = next
            if (isCountDown && next <= 0L) break
            delay(250L)
        }
    }
    val hasAnchor = anchorWallBaseMillis > 0L || endAtElapsedRealtimeMs > 0L
    val effectiveMs = if (isPaused || !hasAnchor) remainingMs.coerceAtLeast(0L) else liveMs
    val label = if (effectiveMs == 0L && displayFallback.isNotBlank() && isCountDown && !hasAnchor) {
        displayFallback
    } else {
        Format.durationWithHours(effectiveMs)
    }
    Text(
        text = label,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        style = style,
        modifier = modifier,
    )
}

@Composable
internal fun LiveTimerProgressRing(
    item: IslandItem.TimerItem,
    color: Color,
    size: Dp,
    strokeWidth: Dp,
    modifier: Modifier = Modifier,
    endAtElapsedRealtimeMs: Long = 0L,
    fixedNowMillis: Long? = null,
) {
    val anchorBase = item.liveBaseTimeMillis
    var liveRemaining by remember(item.id, item.isPaused, item.isCountDown, anchorBase, endAtElapsedRealtimeMs, fixedNowMillis) {
        mutableLongStateOf(item.remainingMs.coerceAtLeast(0L))
    }
    LaunchedEffect(item.id, item.isPaused, item.isCountDown, anchorBase, endAtElapsedRealtimeMs, fixedNowMillis) {
        if (fixedNowMillis != null || item.isPaused || (anchorBase <= 0L && endAtElapsedRealtimeMs <= 0L)) {
            liveRemaining = item.remainingMs.coerceAtLeast(0L)
            return@LaunchedEffect
        }
        while (true) {
            val next = when {
                endAtElapsedRealtimeMs > 0L && item.isCountDown ->
                    (endAtElapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                item.isCountDown ->
                    (anchorBase - System.currentTimeMillis()).coerceAtLeast(0L)
                else ->
                    (System.currentTimeMillis() - anchorBase).coerceAtLeast(0L)
            }
            liveRemaining = next
            if (item.isCountDown && next <= 0L) break
            delay(500L)
        }
    }
    val progress = when {
        item.totalMs > 0L -> (liveRemaining.toFloat() / item.totalMs.toFloat()).coerceIn(0f, 1f)
        !item.isCountDown -> ((liveRemaining % 60_000L) / 60_000f).coerceIn(0.04f, 1f)
        else -> 0.72f
    }
    CircularProgressRing(
        progress = progress,
        color = color,
        size = size,
        strokeWidth = strokeWidth,
        modifier = modifier,
    )
}

/**
 * Isolated monotonic playback position extrapolator for the expanded music progress row.
 * Advances smoothly while playing without polling `MediaController` or recomposing `IslandCapsule`.
 */
@Composable
internal fun rememberLiveMusicPositionMs(
    media: MediaState,
    active: Boolean,
): State<Long> {
    val state = remember(media.packageName, media.title, media.positionMs, media.durationMs, media.isPlaying, media.lastUpdatedElapsedMs) {
        mutableLongStateOf(media.positionMs.coerceAtLeast(0L))
    }
    LaunchedEffect(active, media.packageName, media.title, media.positionMs, media.durationMs, media.isPlaying, media.lastUpdatedElapsedMs) {
        val basePos = media.positionMs.coerceAtLeast(0L)
        val anchorElapsed = if (media.lastUpdatedElapsedMs > 0L) {
            media.lastUpdatedElapsedMs
        } else {
            SystemClock.elapsedRealtime()
        }
        state.longValue = if (media.durationMs > 0L) basePos.coerceIn(0L, media.durationMs) else basePos
        if (!active || !media.isPlaying || media.durationMs <= 0L) return@LaunchedEffect
        while (true) {
            delay(500L)
            val delta = (SystemClock.elapsedRealtime() - anchorElapsed).coerceAtLeast(0L)
            val extrapolated = (basePos + delta).coerceIn(0L, media.durationMs)
            state.longValue = extrapolated
            if (extrapolated >= media.durationMs) break
        }
    }
    return state
}
