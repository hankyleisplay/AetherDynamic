package com.aether.dynamic

import android.Manifest
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.LaunchedEffect
import com.aether.dynamic.island.LiveFeed
import com.aether.dynamic.island.TransientEvent
import com.aether.dynamic.island.Pill
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aether.dynamic.island.CapsuleMode
import com.aether.dynamic.island.IslandBus
import com.aether.dynamic.island.IslandCapsule
import com.aether.dynamic.island.IslandService
import com.aether.dynamic.island.IslandSettings
import com.aether.dynamic.island.MediaState
import com.aether.dynamic.ui.MarkdownText
import com.aether.dynamic.island.Prefs
import com.aether.dynamic.island.TimerState
import com.aether.dynamic.notify.DynamicNotificationListener
import com.aether.dynamic.ui.AetherCyan
import com.aether.dynamic.ui.AetherDynamicTheme
import com.aether.dynamic.ui.AetherNavyBg
import com.aether.dynamic.ui.AetherNavyCard
import com.aether.dynamic.update.AppUpdater
import com.aether.dynamic.update.ReleaseInfo
import com.aether.dynamic.util.Format
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 設定 App：權限引導、功能開關、膠囊外觀、計時器、自動更新。
 * 首次啟動直接顯示設定頁（不跳全屏導覽，避免遮住首頁）。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IslandBus.updateSettings(Prefs.load(this))
        setContent {
            AetherDynamicTheme {
                SettingsScreen()
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by IslandBus.settings.collectAsState()
    val serviceRunning by IslandBus.serviceRunning.collectAsState()
    val timer by IslandBus.timer.collectAsState()

    // 回到前景時重新檢查權限狀態
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val overlayGranted = remember(resumeTick) { Settings.canDrawOverlays(context) }
    val notificationGranted = remember(resumeTick) {
        DynamicNotificationListener.isAccessGranted(context)
    }

    fun updateSettings(transform: (IslandSettings) -> IslandSettings) {
        val next = transform(settings)
        Prefs.save(context, next)
        if (next.privateText != settings.privateText || next.live != settings.live ||
            next.blocked != settings.blocked || next.musicEnabled != settings.musicEnabled ||
            next.notificationsEnabled != settings.notificationsEnabled) {
            LiveFeed.clear()
            LiveFeed.restore?.invoke()
        }
        // 位置 / 大小即時套用到運作中的膠囊
        if (serviceRunning) IslandService.startIfEnabled(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF151B31), Color(0xFF080A10), Color(0xFF08090E))))
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // ---------- 標題與狀態 ----------
        Text(
            "Aether Dynamic",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        DemoStage(settings)

        SectionCard(title = "動態島") {
            Text(
                when {
                    serviceRunning -> "正在顯示"
                    !overlayGranted -> "尚未授權懸浮窗，膠囊無法顯示"
                    else -> "膠囊尚未啟動"
                },
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        updateSettings { it.copy(enabled = true) }
                        IslandService.startIfEnabled(context)
                    },
                    enabled = overlayGranted && !serviceRunning,
                ) { Text("啟動動態島") }
                OutlinedButton(
                    onClick = {
                        updateSettings { it.copy(enabled = false) }
                        IslandService.stop(context)
                    },
                    enabled = serviceRunning,
                ) { Text("停止") }
            }
        }

        // ---------- 權限引導 ----------
        SectionCard(title = "權限引導") {
            PermissionRow(
                step = "步驟 1",
                title = "懸浮窗權限",
                description = "膠囊要浮在其他 App 上方，需要「顯示在其他應用程式上層」",
                granted = overlayGranted,
                onOpenSettings = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        )
                    )
                },
            )
            Spacer(Modifier.height(12.dp))
            PermissionRow(
                step = "步驟 2",
                title = "通知存取權",
                description = "讀取通知與播放中音樂（MediaSession）都需要這個授權",
                granted = notificationGranted,
                onOpenSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    )
                },
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "提示：部分手機會殺背景服務，若膠囊消失，請到系統設定把 Aether Dynamic " +
                    "設為「不受電池最佳化限制 / 允許背景執行」。",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.POST_NOTIFICATIONS,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    val activity = context as? ComponentActivity
                    if (activity != null) {
                        ActivityCompat.requestPermissions(
                            activity,
                            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                            1001,
                        )
                    }
                }
            }) { Text("允許通知（前景服務常駐通知）") }
        }

        // ---------- 功能開關 ----------
        SectionCard(title = "功能開關") {
            ToggleRow("音樂播放", "封面、歌名、波形與播放控制", settings.musicEnabled) {
                updateSettings { s -> s.copy(musicEnabled = it) }
            }
            ToggleRow("充電提示", "插拔、剩餘 15% 與充飽時提醒", settings.chargingEnabled) {
                updateSettings { s -> s.copy(chargingEnabled = it) }
            }
            ToggleRow("通知彈出", "接收已允許的 App 通知", settings.notificationsEnabled) {
                updateSettings { s -> s.copy(notificationsEnabled = it) }
            }
            ToggleRow("持續活動", "導航、通話、下載與其他常駐通知", settings.live) {
                updateSettings { s -> s.copy(live = it) }
            }
            ToggleRow("通知提示燈", "有未查看通知時，在膠囊旁顯示呼吸光點", settings.led) {
                updateSettings { s -> s.copy(led = it) }
            }
            ToggleRow("點按直接開啟", "開啟後，長按通知可展開詳細內容", settings.tapOpen) {
                updateSettings { s -> s.copy(tapOpen = it) }
            }
            ToggleRow("待機顯示", "沒有活動時保留時鐘膠囊", settings.always) {
                updateSettings { s -> s.copy(always = it) }
            }
            ToggleRow("隱藏通知內文", "僅顯示來源與進度，停用通知操作", settings.privateText) {
                updateSettings { s -> s.copy(privateText = it) }
            }
            Text("通知停留時間", color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 6, 12, 30).forEach { sec ->
                    FilterChip(settings.timeout == sec, { updateSettings { it.copy(timeout = sec) } },
                        label = { Text("$sec 秒") })
                }
            }
            ToggleRow("計時器", "倒數計時顯示在膠囊上", settings.timerEnabled) {
                updateSettings { s -> s.copy(timerEnabled = it) }
            }
        }

        AppPicker(settings) { next -> updateSettings { next } }

        // ---------- 外觀 ----------
        SectionCard(title = "膠囊外觀") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("自動", "暮紫", "琥珀").forEachIndexed { i, name ->
                    FilterChip(settings.accent == i, { updateSettings { it.copy(accent = i) } },
                        label = { Text(name) })
                }
            }
            Text("膠囊大小", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.85f to "小", 1.0f to "中", 1.15f to "大").forEach { (value, label) ->
                    FilterChip(
                        selected = settings.scale == value,
                        onClick = { updateSettings { it.copy(scale = value) } },
                        label = { Text(label) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "距頂端距離：${settings.topOffsetDp} dp",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
            Slider(
                value = settings.topOffsetDp.toFloat(),
                onValueChange = { v ->
                    updateSettings { it.copy(topOffsetDp = v.toInt()) }
                },
                valueRange = 0f..96f,
                steps = 23,
            )
            Text("對齊位置", color = Color.White, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0 to "靠左", 1 to "置中", 2 to "靠右").forEach { (value, label) ->
                    FilterChip(
                        selected = settings.alignment == value,
                        onClick = { updateSettings { it.copy(alignment = value) } },
                        label = { Text(label) },
                    )
                }
            }
        }

        // ---------- 計時器 ----------
        SectionCard(title = "倒數計時器") {
            var remainingText by remember { mutableStateOf("") }
            DisposableEffect(timer.endAtMillis) {
                val job = scope.launch {
                    while (true) {
                        val remaining = Format.remaining(
                            timer.endAtMillis, System.currentTimeMillis(),
                        )
                        remainingText = if (remaining > 0) {
                            "剩餘 ${Format.duration(remaining)}"
                        } else ""
                        if (remaining <= 0) break
                        delay(500)
                    }
                }
                onDispose { job.cancel() }
            }
            if (remainingText.isNotBlank()) {
                Text(remainingText, color = AetherCyan, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 5, 10, 15, 30).forEach { minutes ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            val total = minutes * 60_000L
                            IslandBus.setTimer(
                                TimerState(
                                    endAtMillis = System.currentTimeMillis() + total,
                                    totalMs = total,
                                )
                            )
                            if (!settings.enabled) {
                                updateSettings { it.copy(enabled = true) }
                            }
                            IslandService.startIfEnabled(context)
                        },
                        label = { Text("$minutes 分鐘") },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { IslandBus.setTimer(TimerState()) },
                enabled = timer.endAtMillis > System.currentTimeMillis(),
            ) { Text("取消計時") }
        }

        // ---------- 自動更新 ----------
        UpdateSection()

        // ---------- 關於 ----------
        SectionCard(title = "關於") {
            Text(
                "版本 ${BuildConfig.VERSION_NAME}\n" +
                    "Kotlin + Jetpack Compose · 冰藍玻璃 Aether 風格\n" +
                    "網路權限只用於檢查 GitHub Releases 更新；" +
                    "通知與媒體資訊只在本機顯示，不會上傳。",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xCC191D29)),
        border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                title,
                color = AetherCyan,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    step: String,
    title: String,
    description: String,
    granted: Boolean,
    onOpenSettings: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "$title · ${if (granted) "已允許" else "未開啟"}",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                description,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp,
            )
        }
        OutlinedButton(onClick = onOpenSettings, enabled = !granted) {
            Text(if (granted) "已授權" else "前往設定")
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(
                description,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun UpdateSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("目前版本 ${BuildConfig.VERSION_NAME}") }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var busy by remember { mutableStateOf(false) }

    SectionCard(title = "應用程式更新") {
        Text(status, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    busy = true
                    status = "檢查更新中…"
                    scope.launch {
                        try {
                            val latest = AppUpdater.checkLatest()
                            release = latest
                            status = when {
                                latest == null -> "查不到 Release 資訊"
                                AppUpdater.isNewer(latest) ->
                                    "有新版本 ${latest.tagName} 可更新"
                                else -> "已是最新版本（${latest.tagName}）"
                            }
                        } catch (e: Exception) {
                            status = "檢查失敗：${e.message}"
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy,
            ) { Text("檢查更新") }

            val currentRelease = release
            if (currentRelease != null && AppUpdater.isNewer(currentRelease)) {
                Button(
                    onClick = {
                        busy = true
                        status = "下載並驗證中…"
                        scope.launch {
                            try {
                                val file = AppUpdater.downloadAndVerify(
                                    context, currentRelease,
                                ) { progress ->
                                    status = "下載中 ${(progress * 100).toInt()}%"
                                }
                                status = "驗證通過（SHA-256 + 簽章），開啟系統安裝器"
                                AppUpdater.launchInstaller(context, file)
                            } catch (e: Exception) {
                                status = "更新失敗：${e.message}"
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                ) { Text("下載並安裝") }
            }
        }
        val notes = release?.notes
        if (!notes.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            MarkdownText(markdown = notes)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "更新會驗證 SHA-256、套件名稱、版本與簽章指紋，絕不靜默安裝。",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun DemoStage(s: IslandSettings) {
    var sample by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }
    var track by remember { mutableIntStateOf(0) }
    var position by remember { androidx.compose.runtime.mutableLongStateOf(53000L) }
    val tracks = listOf("Aurora", "Tidal Light", "Night Lines")
    val music = CapsuleMode.Music(MediaState(title = tracks[track], artist = "Aether",
        appLabel = "預覽", isPlaying = playing, positionMs = position, durationMs = 205000))
    val download = CapsuleMode.Transient(TransientEvent.Notification(
        key = "preview", pkg = "", ongoing = true, percent = 64, indefinite = false,
        clock = null, countdown = false, actions = emptyList(), appLabel = "下載管理員",
        title = "離線地圖", text = "正在下載地圖資料", icon = null, contentIntent = null, expiresAtMillis = 0))
    val mode = when (sample) {
        0 -> music
        1 -> download
        else -> CapsuleMode.Transient(TransientEvent.Charging(82, true, expiresAtMillis = 0))
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF29495B), Color(0xFF526CA4), Color(0xFF806C9E))))
        .padding(vertical = 16.dp, horizontal = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("互動預覽", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(if (expanded) "輕觸收合" else "輕觸展開", color = Color(0xDBFFFFFF), fontSize = 12.sp)
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 90.dp).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
            IslandCapsule(mode, expanded, s.scale, 82, { expanded = !expanded }, { expanded = !expanded },
                { playing = !playing }, { track = (track + 1) % 3; position = 0 },
                { track = (track + 2) % 3; position = 0 }, {}, accentIndex = s.accent,
                secondary = if (sample == 0) download else music, onSwitch = { sample = if (sample == 0) 1 else 0 },
                onSeek = { position = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("音樂", "下載", "充電").forEachIndexed { i, title ->
                Pill(title, sample == i) { sample = i }
            }
        }
    }
}

@Composable
private fun AppPicker(s: IslandSettings, update: (IslandSettings) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val context = LocalContext.current
    SectionCard("應用程式") {
        Text("預設允許所有 App 的通知 · 已排除 ${s.blocked.size} 個", color = Color.LightGray, fontSize = 13.sp)
        OutlinedButton(onClick = { open = !open }) { Text(if (open) "收合清單" else "管理通知與常用捷徑") }
        if (open) {
            var apps by remember { mutableStateOf<List<Pair<String,String>>>(emptyList()) }
            LaunchedEffect(Unit) {
                apps = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val pm = context.packageManager
                    pm.getInstalledApplications(0).filter { it.packageName != context.packageName }
                        .map { it.packageName to it.loadLabel(pm).toString() }.sortedBy { it.second }
                }
            }
            androidx.compose.material3.OutlinedTextField(query, { query = it }, label = { Text("搜尋 App 或套件") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            val matches = apps.filter { it.first.contains(query, true) || it.second.contains(query, true) }
            androidx.compose.foundation.lazy.LazyColumn(Modifier.height(320.dp)) {
                items(matches.size, key = { matches[it].first }) { index ->
                    val (pkg, label) = matches[index]
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        if (remember(pkg) { context.packageManager.getLaunchIntentForPackage(pkg) != null }) {
                            androidx.compose.material3.TextButton(onClick = {
                                update(s.copy(favorites = if (pkg in s.favorites) s.favorites - pkg else s.favorites + pkg))
                            }) { Text(if (pkg in s.favorites) "★ 捷徑" else "☆ 捷徑") }
                        }
                        Switch(pkg !in s.blocked, { allow ->
                            update(s.copy(blocked = if (allow) s.blocked - pkg else s.blocked + pkg))
                        })
                    }
                }
            }
        }
    }
}
