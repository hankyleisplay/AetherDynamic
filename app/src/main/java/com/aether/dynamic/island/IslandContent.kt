package com.aether.dynamic.island

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.*
import androidx.compose.material3.Slider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ripple
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
 * 輕觸展開，長按開啟通知，副膠囊切換活動。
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
    accentIndex: Int = 0,
    led: Boolean = false,
    tapOpen: Boolean = false,
    secondary: CapsuleMode? = null,
    onSwitch: () -> Unit = {},
    onSeek: (Long) -> Unit = {},
    deck: @Composable () -> Unit = {},
) {
    val accent = when (accentIndex) {
        1 -> Color(0xFFC2A7FF)
        2 -> Color(0xFFFFB780)
        else -> when (mode) {
            is CapsuleMode.Timer -> Color(0xFFFFC37B)
            is CapsuleMode.Music -> Color(0xFFA9A0FF)
            is CapsuleMode.Transient -> if (mode.event is TransientEvent.Charging) Color(0xFF58ECC0) else AetherCyan
            else -> AetherCyan
        }
    }
    val tint by androidx.compose.animation.animateColorAsState(accent, tween(350), label = "glassTint")
    val interaction = remember { MutableInteractionSource() }
    val down by interaction.collectIsPressedAsState()
    val squeeze by animateFloatAsState(if (down) .93f else 1f, spring(.54f, 520f), label = "press")
    val maxHeight = (LocalConfiguration.current.screenHeightDp * .65f).dp
    val cornerRadius by animateDpAsState(
        targetValue = if (expanded) 34.dp else 50.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
        label = "cornerRadius",
    )
    val shape = RoundedCornerShape(cornerRadius)
    val verticalPadding by animateDpAsState(
        targetValue = (if (expanded) 16f else 6f * scale).dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
        label = "verticalPadding",
    )
    // 通知/充電/計時結束彈入：膠囊整體 spring 彈一下（只動 graphicsLayer）
    val transientKey = (mode as? CapsuleMode.Transient)?.event?.let { e ->
        when (e) {
            is TransientEvent.Notification -> "n:${e.key}"
            is TransientEvent.Charging -> "c:${e.plugged}:${e.percent}:${e.expiresAtMillis}"
            is TransientEvent.TimerDone -> "t:${e.expiresAtMillis}"
        }
    }
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(transientKey) {
        if (transientKey == null) popScale.snapTo(1f) else {
            popScale.snapTo(0.82f)
            popScale.animateTo(
                1f,
                spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
            )
        }
    }
    // 展開/收合與模式切換時內容淡入（key 只看類型，不受每秒進度更新影響）
    val contentKey = "$expanded:${mode::class.simpleName}:$transientKey"
    val contentAlpha = remember { Animatable(1f) }
    LaunchedEffect(contentKey) {
        contentAlpha.snapTo(0.35f)
        contentAlpha.animateTo(1f, tween(durationMillis = 200))
    }
    val shine = remember { Animatable(0f) }
    LaunchedEffect(contentKey) {
        shine.snapTo(0f)
        shine.animateTo(1f, tween(680))
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(
        modifier = Modifier
            .widthIn(max = if (!expanded && secondary != null) 247.dp else 372.dp)
            .graphicsLayer {
                scaleX = squeeze * (1f + (popScale.value - 1f) * 1.14f)
                scaleY = (2f - squeeze) * (1f + (popScale.value - 1f) * .65f)
                transformOrigin = TransformOrigin(.5f, 0f)
            }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xF31D2029), Color(0xFC06070B), Color(0xF70D101A))))
            .border(1.dp, Brush.linearGradient(listOf(Color(0x99FFFFFF), tint.copy(alpha = .2f),
                Color(0x14FFFFFF), tint.copy(alpha = .62f))), shape)
            .animateContentSize(spring(dampingRatio = .74f, stiffness = 400f), alignment = Alignment.TopCenter)
            .combinedClickable(interactionSource = interaction, indication = null,
                onLongClick = {
                    val n = (mode as? CapsuleMode.Transient)?.event as? TransientEvent.Notification
                    if (!tapOpen && n?.contentIntent != null) onNotificationClick(n) else onToggleExpand()
                }, onClick = {
                    val n = (mode as? CapsuleMode.Transient)?.event as? TransientEvent.Notification
                    if (tapOpen && !expanded && n?.contentIntent != null) onNotificationClick(n) else onToggleExpand()
                })
    ) {
      if (led && !expanded) {
          val pulse = rememberInfiniteTransition(label = "unread")
          val strength by pulse.animateFloat(.38f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glow")
          Box(Modifier.align(Alignment.CenterEnd).padding(end = 5.dp).size(6.dp)
              .graphicsLayer { alpha = strength }.background(tint, CircleShape))
      }
      // 展開卡背景：歌曲封面放大模糊 + 深色遮罩，文字保持可讀
      val coverArt = (mode as? CapsuleMode.Music)?.media?.art
      if (expanded && coverArt != null) {
          Image(
              painter = BitmapPainter(coverArt.asImageBitmap()),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                  .matchParentSize()
                  .graphicsLayer {
                      scaleX = 1.25f
                      scaleY = 1.25f
                  }
                  .blur(28.dp),
          )
          Box(
              Modifier
                  .matchParentSize()
                  .background(Color.Black.copy(alpha = 0.58f))
          )
      }
      Box(Modifier.matchParentSize().drawWithCache {
          val glaze = Brush.radialGradient(listOf(tint.copy(alpha = .25f), Color.Transparent),
              center = Offset(size.width * .16f, 0f), radius = size.width * .78f)
          val edge = Brush.verticalGradient(listOf(Color.White.copy(alpha = .14f), Color.Transparent),
              endY = size.height * .53f)
          onDrawBehind {
              drawRect(glaze)
              drawRect(edge)
              val f = shine.value
              if (f < 1f) drawLine(Color.White.copy(alpha = .10f * (1f - f)),
                  Offset(size.width * f * 1.3f, 0f), Offset(size.width * (1.3f * f - .25f), size.height),
                  size.width * .13f)
          }
      })
      Column(
          Modifier
              .heightIn(max = maxHeight)
              .then(if (expanded) Modifier.verticalScroll(rememberScrollState()) else Modifier)
              .graphicsLayer { alpha = contentAlpha.value }
              .padding(
                  horizontal = (if (expanded) 18f else 14f * scale).dp,
                  vertical = verticalPadding,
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
                onSeek = onSeek,
            )
            deck()
        } else {
            CompactContent(mode = mode, scale = scale)
        }
      }
    }
    if (!expanded && secondary != null) {
        val spawn = remember { Animatable(.4f) }
        LaunchedEffect(Unit) { spawn.animateTo(1f, spring(.48f, 370f)) }
        Box(Modifier.size(38.dp).graphicsLayer {
            scaleX = spawn.value; scaleY = spawn.value
            translationX = (spawn.value - 1f) * size.width
        }.clip(CircleShape).background(Color(0xFA090B12))
            .border(1.dp, tint.copy(alpha = .56f), CircleShape)
            .clickable(onClickLabel = "切換活動", onClick = onSwitch), contentAlignment = Alignment.Center) {
            when (secondary) {
                is CapsuleMode.Music -> AlbumArt(secondary.media, 26)
                is CapsuleMode.Timer -> Icon(Icons.Filled.Timer, "倒數", tint = tint)
                else -> {
                    val n = (secondary as? CapsuleMode.Transient)?.event as? TransientEvent.Notification
                    if (n?.icon != null) androidx.compose.ui.viewinterop.AndroidView(
                        factory = { android.widget.ImageView(it) }, update = { it.setImageDrawable(n.icon) },
                        modifier = Modifier.size(23.dp))
                    else Icon(Icons.Filled.Notifications, "通知", tint = tint)
                }
            }
        }
    }
    }
}

@Composable
private fun CompactContent(mode: CapsuleMode, scale: Float) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.widthIn(max = 300.dp),
    ) {
        when (mode) {
            is CapsuleMode.Idle -> {
                Box(
                    Modifier
                        .size((7 * scale).dp)
                        .clip(CircleShape)
                        .background(AetherCyan)
                )
                Text(
                    text = SimpleDateFormat("HH:mm", Locale.TAIWAN).format(Date()),
                    color = Color.White,
                    fontSize = (12.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            is CapsuleMode.Music -> {
                AlbumArt(media = mode.media, sizeDp = (24 * scale).toInt())
                Text(
                    text = mode.media.title,
                    color = Color.White,
                    fontSize = (12.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 132.dp),
                )
                Waveform(playing = mode.media.isPlaying, scale = scale)
            }

            is CapsuleMode.Timer -> {
                Icon(
                    Icons.Filled.Timer,
                    contentDescription = "計時器",
                    tint = AetherCyan,
                    modifier = Modifier.size((16 * scale).dp),
                )
                Text(
                    text = Format.duration(mode.remainingMs),
                    color = Color.White,
                    fontSize = (13 * scale).sp,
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
                    update = { it.setImageDrawable(event.icon) },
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
            val metric = event.metric()
            Column(Modifier.widthIn(max = if (metric.isNotEmpty()) 124.dp else 174.dp)) {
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
            if (metric.isNotEmpty()) Text(metric, color = AetherCyan, fontSize = 12.sp, maxLines = 1)
        }

        is TransientEvent.Charging -> {
            val pulse = rememberInfiniteTransition(label = "chargingPulse")
            val pulseScale by pulse.animateFloat(
                initialValue = 1f,
                targetValue = 1.22f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 550),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "chargingIconScale",
            )
            Icon(
                Icons.Filled.BatteryChargingFull,
                contentDescription = if (event.plugged) "充電" else "已拔除",
                tint = if (event.plugged) Color(0xFF4ADE80) else Color(0xFFA5B8C9),
                modifier = Modifier
                    .size((20 * scale).dp)
                    .graphicsLayer {
                        scaleX = if (event.plugged) pulseScale else 1f
                        scaleY = if (event.plugged) pulseScale else 1f
                    },
            )
            Text(
                text = (event.alert ?: if (event.plugged) "充電中" else "已拔除") + " ${event.percent}%",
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
    onSeek: (Long) -> Unit,
) {
    Column(
        modifier = Modifier.widthIn(min = 292.dp, max = 336.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (mode) {
            is CapsuleMode.Music -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AlbumArt(media = mode.media, sizeDp = 56)
                    Column(Modifier.weight(1f)) {
                        Text(
                            mode.media.title,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOf(mode.media.artist, mode.media.appLabel)
                                .filter { it.isNotBlank() }.joinToString(" · "),
                            color = Color.White.copy(alpha = 0.60f),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Waveform(playing = mode.media.isPlaying, scale = 1.2f)
                }
                if (mode.media.durationMs > 0) {
                    var drag by remember(mode.media.title) { mutableStateOf<Float?>(null) }
                    Slider(
                        enabled = mode.media.canSeek,
                        value = drag ?: (mode.media.positionMs.toFloat() / mode.media.durationMs).coerceIn(0f, 1f),
                        onValueChange = { drag = it },
                        onValueChangeFinished = {
                            drag?.let { onSeek((it * mode.media.durationMs).toLong()) }
                            drag = null
                        },
                        modifier = Modifier.fillMaxWidth().height(24.dp)
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            Format.duration(mode.media.positionMs),
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 11.sp,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            Format.duration(mode.media.durationMs),
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 11.sp,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ControlButton(
                        icon = Icons.Filled.SkipPrevious,
                        contentDescription = "上一首",
                        sizeDp = 48,
                        iconSizeDp = 24,
                        background = Color.White.copy(alpha = 0.10f),
                        tint = Color.White,
                        onClick = onPrevious,
                    )
                    ControlButton(
                        icon = if (mode.media.isPlaying) Icons.Filled.Pause
                        else Icons.Filled.PlayArrow,
                        contentDescription = if (mode.media.isPlaying) "暫停" else "播放",
                        sizeDp = 58,
                        iconSizeDp = 30,
                        background = AetherCyan,
                        tint = Color(0xFF04222E),
                        onClick = onPlayPause,
                    )
                    ControlButton(
                        icon = Icons.Filled.SkipNext,
                        contentDescription = "下一首",
                        sizeDp = 48,
                        iconSizeDp = 24,
                        background = Color.White.copy(alpha = 0.10f),
                        tint = Color.White,
                        onClick = onNext,
                    )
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
                            .clip(CircleShape)
                            .background(Color(0xFFF87171).copy(alpha = 0.14f))
                            .clickable { onCancelTimer() }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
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
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }
            }

            is CapsuleMode.Transient -> {
                val n = mode.event as? TransientEvent.Notification
                if (n == null) Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TransientCompact(event = mode.event, scale = 1.1f)
                } else {
                    Row(Modifier.fillMaxWidth()) {
                        Text(n.appLabel, color = AetherCyan, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(n.metric(), color = Color.White, fontSize = 13.sp)
                    }
                    Text(n.title, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (n.text.isNotBlank()) Text(n.text, color = Color(0xFFCED5E3), fontSize = 14.sp,
                        maxLines = 5, overflow = TextOverflow.Ellipsis)
                    if (n.indefinite) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else n.percent?.let { percent -> LinearProgressIndicator(
                        progress = { percent / 100f }, modifier = Modifier.fillMaxWidth()) }
                }
            }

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


/** 圓形播放控制按鈕：獨立圓鈕背景 + ripple + 按下縮放回饋，圖示置中 */
@Composable
private fun ControlButton(
    icon: ImageVector,
    contentDescription: String,
    sizeDp: Int,
    iconSizeDp: Int,
    background: Color,
    tint: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "controlPressScale",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(CircleShape)
            .background(background)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = tint),
                onClick = onClick,
            ),
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSizeDp.dp),
        )
    }
}

@Composable
private fun AlbumArt(media: MediaState, sizeDp: Int) {
    val shape = RoundedCornerShape((sizeDp / 4).dp)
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
    // 播放/暫停切換時波形高度平滑收放，不瞬間跳
    val playAmount by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "waveformPlayAmount",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height((14 * scale).dp),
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
            val heightFraction = 0.3f + (fraction - 0.3f) * playAmount
            // 固定尺寸 + graphicsLayer scaleY：只重繪不重新 layout，
            // 避免波形每幀改變高度觸發膠囊/視窗尺寸抖動
            Box(
                Modifier
                    .width((3 * scale).dp)
                    .height((14 * scale).dp)
                    .graphicsLayer {
                        scaleY = heightFraction
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .clip(RoundedCornerShape(2.dp))
                    .background(listOf(AetherCyan, Color(0xFF8EACFF), Color(0xFFC3A2FF), Color(0xFFFAACDF))[index])
            )
        }
    }
}
