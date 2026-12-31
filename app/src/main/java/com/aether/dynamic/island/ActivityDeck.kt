package com.aether.dynamic.island

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.aether.dynamic.island.TransientEvent.Notification as Notice
import com.aether.dynamic.ui.AetherCyan
import com.aether.dynamic.util.Format
import kotlinx.coroutines.delay

@Composable
internal fun Notice.metric(): String {
    val target = clock
    if (target != null) {
        var now by remember(target) { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(target) { while (true) { delay(1000); now = System.currentTimeMillis() } }
        return Format.duration(if (countdown) target - now else now - target)
    }
    return when {
        indefinite -> "•••"
        percent != null -> "$percent%"
        else -> ""
    }
}

@Composable
internal fun Pill(label: String, active: Boolean = false, action: () -> Unit) {
    Surface(onClick = action, shape = CircleShape,
        color = if (active) AetherCyan else Color.White.copy(alpha = .12f)) {
        Text(label, color = if (active) Color.Black else Color.White,
            modifier = Modifier.widthIn(max = 154.dp).padding(horizontal = 14.dp, vertical = 9.dp),
            maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
    }
}

@Composable
internal fun ActivityDeck(s: IslandSettings, activities: List<Pair<String, CapsuleMode>>,
                          notices: List<Notice>, mode: CapsuleMode) {
    val context = LocalContext.current
    val pins by LiveFeed.pinned.collectAsState()
    val current = (mode as? CapsuleMode.Transient)?.event as? Notice
    fun launch(block: () -> Unit) {
        runCatching(block).onFailure { Toast.makeText(context, "來源 App 已無法執行這項操作", Toast.LENGTH_SHORT).show() }
        IslandBus.clearTransient()
        IslandBus.setExpanded(false)
    }
    if (current != null) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            current.contentIntent?.let { pending -> Pill("開啟", true) { launch { pending.send() } } }
            if (!current.ongoing) {
                val pinned = current.key in pins
                Pill(if (pinned) "取消釘選" else "釘選") {
                    LiveFeed.pinned.value = if (pinned) pins - current.key else pins + current.key
                    LiveFeed.chosen.value = if (pinned) null else current.key
                    IslandBus.clearTransient()
                }
            }
            current.actions.forEachIndexed { index, a ->
                val input = a.remoteInputs?.firstOrNull { it.allowFreeFormInput }
                if (input != null) {
                    Pill("回覆") {
                        launch {
                            context.startActivity(Intent(context, ReplyActivity::class.java)
                                .putExtra("key", current.key).putExtra("index", index)
                                .putExtra("posted", notices.firstOrNull { it.key == current.key }?.expiresAtMillis ?: 0L)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }
                } else if (a.remoteInputs.isNullOrEmpty()) {
                    Pill(a.title.toString()) { launch { a.actionIntent.send() } }
                }
            }
        }
    }
    val recent = notices.filter { !it.ongoing && it.key !in pins && it.key != current?.key }
    if (activities.size > 1 || recent.isNotEmpty() || s.favorites.isNotEmpty() ||
        (current != null && activities.isNotEmpty())) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            activities.forEach { (id, item) ->
                val title = when (item) {
                    is CapsuleMode.Music -> "♫ " + item.media.title
                    is CapsuleMode.Timer -> "倒數"
                    is CapsuleMode.Transient -> (item.event as Notice).appLabel
                    else -> "時鐘"
                }
                Pill(title, item == mode) { IslandBus.clearTransient(); LiveFeed.chosen.value = id }
            }
            recent.forEach { n ->
                Pill(n.title) { IslandBus.postTransient(n.copy(expiresAtMillis = System.currentTimeMillis() + 6000)) }
            }
            s.favorites.forEach { pkg ->
                val pm = context.packageManager
                val name = remember(pkg) { runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg) }
                Pill("★ $name") {
                    launch { context.startActivity(requireNotNull(pm.getLaunchIntentForPackage(pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
        }
    }
}

@Composable
internal fun MediaActions(media: MediaState, perform: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        media.custom.forEach { action -> Pill(action.name.toString()) { perform(action.action) } }
    }
}
