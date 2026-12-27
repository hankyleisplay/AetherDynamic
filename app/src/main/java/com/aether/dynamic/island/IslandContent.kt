package com.aether.dynamic.island

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.dynamic.ui.AetherCyan
import com.aether.dynamic.util.Format
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 膠囊所有可顯示狀態（由服務依優先序決定） */
sealed interface CapsuleMode {
    data object Idle : CapsuleMode
    data class Music(val media: MediaState) : CapsuleMode
    data class Timer(val remainingMs: Long, val totalMs: Long) : CapsuleMode
    data class Transient(val event: TransientEvent) : CapsuleMode
}

/**
 * 動態島膠囊本體。懸浮窗與設定頁預覽共用同一份 UI。
 * 點膠囊展開 / 收合；通知事件點下去開啟來源 App（由呼叫端處理）。
 */
@Composable
fun IslandCapsule(
    mode: CapsuleMode,
    expanded: Boolean,
    scale: Float,
    batteryPercent: Int,
    onToggleExpand: () -> Unit,
    onNotificationClick: (TransientEvent.Notification) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onCancelTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(if (expanded) 28.dp else 50.dp)
    // 注意：不要用 animateContentSize。懸浮窗是 WRAP_CONTENT，尺寸動畫每幀
    // resize 視窗會與波形/每秒媒體更新互相打架，實機表現為展開後一直閃爍、
    // 右緣被裁切。展開/收合改為即時切換，視窗只 resize 一次。
    Box(
        modifier = modifier
            .widthIn(max = 372.dp)
            .clip(shape)
            .background(Color(0xF20B1220))
            .border(1.dp, AetherCyan.copy(alpha = 0.55f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                val event = (mode as? CapsuleMode.Transient)?.event
                if (event is TransientEvent.Notification && !expanded) {
                    onNotificationClick(event)
                } else {
                    onToggleExpand()
                }
            }
            .padding(
                horizontal = (16 * scale).dp,
                vertical = (if (expanded) 14f else 9 * scale).dp,
            )
    ) {
        if (expanded) {
            ExpandedContent(
                mode = mode,
                batteryPercent = batteryPercent,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onCancelTimer = onCancelTimer,
            )
        } else {
            CompactContent(mode = mode, scale = scale)
        }
    }
}

@Composable
private fun CompactContent(mode: CapsuleMode, scale: Float) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.widthIn(max = 320.dp),
    ) {
        when (mode) {
            is CapsuleMode.Idle -> {
                Box(
                    Modifier
                        .size((8 * scale).dp)
                        .clip(CircleShape)
                        .background(AetherCyan)
                )
                Text(
                    text = SimpleDateFormat("HH:mm", Locale.TAIWAN).format(Date()),
                    color = Color.White,
                    fontSize = (13 * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            is CapsuleMode.Music -> {
                AlbumArt(media = mode.media, sizeDp = (26 * scale).toInt())
                Text(
                    text = mode.media.title,
                    color = Color.White,
                    fontSize = (13 * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 150.dp),
                )
                Waveform(playing = mode.media.isPlaying, scale = scale)
            }

            is CapsuleMode.Timer -> {
                Icon(
                    Icons.Filled.Timer,
                    contentDescription = "計時器",
                    tint = AetherCyan,
                    modifier = Modifier.size((18 * scale).dp),
                )
                Text(
                    text = Format.duration(mode.remainingMs),
                    color = Color.White,
                    fontSize = (14 * scale).sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            is CapsuleMode.Transient -> TransientCompact(event = mode.event, scale = scale)
        }
    }
}

@Composable
private fun TransientCompact(event: TransientEvent, scale: Float) {
    when (event) {
        is TransientEvent.Notification -> {
            if (event.icon != null) {
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { ctx ->
                        android.widget.ImageView(ctx).apply {
                            setImageDrawable(event.icon)
                        }
                    },
                    modifier = Modifier.size((22 * scale).dp),
                )
            } else {
                Icon(
                    Icons.Filled.Notifications,
                    contentDescription = "通知",
                    tint = AetherCyan,
                    modifier = Modifier.size((18 * scale).dp),
                )
            }
            Column(Modifier.widthIn(max = 220.dp)) {
                Text(
                    text = event.title.ifBlank { event.appLabel },
                    color = Color.White,
                    fontSize = (13 * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (event.text.isNotBlank()) {
                    Text(
                        text = event.text,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = (11 * scale).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        is TransientEvent.Charging -> {
            Icon(
                Icons.Filled.BatteryChargingFull,
                contentDescription = "充電",
                tint = Color(0xFF4ADE80),
                modifier = Modifier.size((20 * scale).dp),
            )
            Text(
                text = if (event.plugged) "充電中 ${event.percent}%" else "已拔除 ${event.percent}%",
                color = Color.White,
                fontSize = (13 * scale).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        is TransientEvent.TimerDone -> {
            Icon(
                Icons.Filled.Timer,
                contentDescription = "計時結束",
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size((18 * scale).dp),
            )
            Text(
                text = "時間到！",
                color = Color.White,
                fontSize = (13 * scale).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ExpandedContent(
    mode: CapsuleMode,
    batteryPercent: Int,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onCancelTimer: () -> Unit,
) {
    Column(
        modifier = Modifier.widthIn(min = 260.dp, max = 324.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (mode) {
            is CapsuleMode.Music -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AlbumArt(media = mode.media, sizeDp = 52)
                    Column(Modifier.weight(1f)) {
                        Text(
                            mode.media.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOf(mode.media.artist, mode.media.appLabel)
                                .filter { it.isNotBlank() }.joinToString(" · "),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Waveform(playing = mode.media.isPlaying, scale = 1.2f)
                }
                if (mode.media.durationMs > 0) {
                    LinearProgressIndicator(
                        progress = {
                            (mode.media.positionMs.toFloat() / mode.media.durationMs)
                                .coerceIn(0f, 1f)
                        },
                        color = AetherCyan,
                        trackColor = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            Format.duration(mode.media.positionMs),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            Format.duration(mode.media.durationMs),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Filled.SkipPrevious, "上一首", tint = Color.White)
                    }
                    IconButton(onClick = onPlayPause) {
                        Icon(
                            if (mode.media.isPlaying) Icons.Filled.Pause
                            else Icons.Filled.PlayArrow,
                            contentDescription = if (mode.media.isPlaying) "暫停" else "播放",
                            tint = AetherCyan,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Filled.SkipNext, "下一首", tint = Color.White)
                    }
                }
            }

            is CapsuleMode.Timer -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.Timer, "計時器", tint = AetherCyan)
                    Column(Modifier.weight(1f)) {
                        Text(
                            Format.duration(mode.remainingMs),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                        )
                        Text(
                            "倒數計時中",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                        )
                    }
                    Text(
                        "取消",
                        color = Color(0xFFF87171),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onCancelTimer() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                if (mode.totalMs > 0) {
                    LinearProgressIndicator(
                        progress = {
                            (mode.remainingMs.toFloat() / mode.totalMs).coerceIn(0f, 1f)
                        },
                        color = AetherCyan,
                        trackColor = Color.White.copy(alpha = 0.15f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    )
                }
            }

            is CapsuleMode.Transient -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) { TransientCompact(event = mode.event, scale = 1.1f) }

            is CapsuleMode.Idle -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(AetherCyan)
                    )
                    Column {
                        Text(
                            SimpleDateFormat("HH:mm", Locale.TAIWAN).format(Date()),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                        Text(
                            if (batteryPercent >= 0) "電量 $batteryPercent% · Aether Dynamic"
                            else "Aether Dynamic",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumArt(media: MediaState, sizeDp: Int) {
    val shape = RoundedCornerShape(8.dp)
    if (media.art != null) {
        Image(
            painter = BitmapPainter(media.art.asImageBitmap()),
            contentDescription = "專輯封面",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(shape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(shape)
                .background(Color(0xFF12303F)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.MusicNote,
                contentDescription = "音樂",
                tint = AetherCyan,
                modifier = Modifier.size((sizeDp * 0.6f).dp),
            )
        }
    }
}

/** 播放波形動畫：4 根柱子跳動，暫停時靜止 */
@Composable
private fun Waveform(playing: Boolean, scale: Float) {
    val transition = rememberInfiniteTransition(label = "waveform")
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height((18 * scale).dp),
    ) {
        val phases = listOf(0, 150, 300, 450)
        phases.forEachIndexed { index, delay ->
            val fraction by transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 500, delayMillis = delay),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "bar$index",
            )
            val heightFraction = if (playing) fraction else 0.3f
            // 固定尺寸 + graphicsLayer scaleY：只重繪不重新 layout，
            // 避免波形每幀改變高度觸發膠囊/視窗尺寸抖動
            Box(
                Modifier
                    .width((3 * scale).dp)
                    .height((18 * scale).dp)
                    .graphicsLayer {
                        scaleY = heightFraction
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .clip(RoundedCornerShape(2.dp))
                    .background(AetherCyan)
            )
        }
    }
}
