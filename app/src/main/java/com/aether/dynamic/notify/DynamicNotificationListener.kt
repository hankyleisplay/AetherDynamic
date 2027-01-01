package com.aether.dynamic.notify

import android.app.KeyguardManager
import android.app.Notification
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import com.aether.dynamic.island.ActivityKind
import com.aether.dynamic.island.IslandBus
import com.aether.dynamic.island.NotificationActionItem
import com.aether.dynamic.island.NotificationActivity
import com.aether.dynamic.island.Prefs
import com.aether.dynamic.util.AppIconCache
import com.aether.dynamic.util.BitmapUtils
import java.lang.ref.WeakReference

/**
 * 全 App 通知監聽器：
 * 1. 讓所有 App 的通知與持續性 Live Activity（來電、計時器、導航、錄音、下載、外送等）都能喚醒動態島
 * 2. 支援 MessagingStyle / BigText / Inbox / BigPicture / Action 按鈕 / RemoteInput 快速回覆
 * 3. 連線時自動掃描系統現有活躍通知，即時同步狀態
 * 4. 它的 ComponentName 也是 MediaSessionManager 查詢播放狀態的鑰匙
 */
class DynamicNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instanceRef = WeakReference(this)
        syncFromSystem()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        IslandBus.clearSensitiveOnStop()
    }

    override fun onDestroy() {
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val activity = parseStatusBarNotification(sbn, isInitialSync = false) ?: return
        IslandBus.upsertNotification(activity)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        IslandBus.removeNotification(key)
    }

    private fun syncFromSystem() {
        val settings = Prefs.load(this)
        if (!settings.enabled) return
        if (!IslandBus.serviceRunning.value && !IslandBus.accessibilityActive.value) return
        val active = try {
            activeNotifications
        } catch (_: Throwable) {
            null
        } ?: return
        val parsed = active.mapNotNull { parseStatusBarNotification(it, isInitialSync = true) }
        IslandBus.replaceAllNotifications(parsed)
    }

    private fun parseStatusBarNotification(
        sbn: StatusBarNotification?,
        isInitialSync: Boolean,
    ): NotificationActivity? = runCatching {
        val notification = sbn?.notification ?: return@runCatching null
        val packageName = sbn.packageName ?: return@runCatching null

        val settings = Prefs.load(this)
        if (!settings.enabled) return@runCatching null
        if (!IslandBus.serviceRunning.value && !IslandBus.accessibilityActive.value) return@runCatching null

        if (!NotificationClassifier.shouldProcessApp(
                packageName = packageName,
                selfPackage = this.packageName,
                allAppsEnabled = settings.allAppsEnabled,
                allowedPackages = settings.allowedPackages,
                blockedPackages = settings.blockedPackages,
            )
        ) {
            return@runCatching null
        }

        // 隱私與螢幕狀態檢查：熄屏時略過一般彈出通知，但保留持續性前景服務（例如 EQ、計時、下載）；秘密通知永遠跳過
        val isOngoing = (notification.flags and (Notification.FLAG_ONGOING_EVENT or Notification.FLAG_FOREGROUND_SERVICE)) != 0
        val isInteractive = getSystemService(PowerManager::class.java)?.isInteractive == true
        val isLocked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        if (!isInteractive && !isOngoing) return@runCatching null
        if (isLocked && !settings.showOnLockscreen) return@runCatching null
        if (notification.visibility == Notification.VISIBILITY_SECRET) return@runCatching null

        val extras = notification.extras ?: Bundle.EMPTY
        val template = extras.getString(Notification.EXTRA_TEMPLATE)
        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val hasMediaSession = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        val hasActions = !notification.actions.isNullOrEmpty()
        val hasContentIntent = notification.contentIntent != null

        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progressIndeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val hasProgress = progressMax > 0 || progressIndeterminate
        val usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val chronometerCountDown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
        val shortCriticalText = extras.getCharSequence("android.shortCriticalText")?.toString().orEmpty()

        @Suppress("DEPRECATION")
        val hasRemoteViews = notification.contentView != null ||
            notification.bigContentView != null ||
            notification.headsUpContentView != null

        val tickerText = notification.tickerText?.toString().orEmpty()
        val (rawTitle, rawText, subText, messageAvatar) = extractRichContent(extras, tickerText)
        val isClockLike = NotificationClassifier.isClockOrTimerPackage(packageName) ||
            notification.category == Notification.CATEGORY_ALARM ||
            notification.category == "stopwatch"
        val rvData = if (isClockLike || (hasRemoteViews && rawTitle.isBlank() && rawText.isBlank())) {
            extractFromRemoteViews(packageName, notification, isClockLike = isClockLike)
        } else {
            RemoteViewsTimerData()
        }
        val nowForExtras = System.currentTimeMillis()
        val clockExtras = if (isClockLike) {
            extractClockExtras(extras, nowForExtras, SystemClock.elapsedRealtime())
        } else {
            ClockExtrasHint()
        }

        val combinedRvTexts = (rvData.texts + clockExtras.texts).distinct()
        val effectiveTitle = rawTitle.ifBlank { combinedRvTexts.firstOrNull().orEmpty() }
        val effectiveText = rawText.ifBlank {
            combinedRvTexts.firstOrNull { it != effectiveTitle }.orEmpty()
        }
        val effectiveUsesChronometer = usesChronometer ||
            rvData.chronometerBaseEpoch > 0L ||
            clockExtras.deadlineEpoch > 0L
        val effectiveChronometerCountDown = chronometerCountDown ||
            rvData.chronometerCountDown ||
            clockExtras.deadlineEpoch > nowForExtras + 500L

        if (NotificationClassifier.isNoiseNotification(
                packageName = packageName,
                template = template,
                isGroupSummary = isGroupSummary,
                isOngoing = isOngoing,
                title = effectiveTitle,
                text = effectiveText,
                subText = subText,
                hasProgress = hasProgress,
                usesChronometer = effectiveUsesChronometer,
                shortCriticalText = shortCriticalText,
                hasRemoteViews = hasRemoteViews,
                hasActions = hasActions,
                hasContentIntent = hasContentIntent,
            )
        ) {
            return@runCatching null
        }

        val combinedForClassify = if (combinedRvTexts.isNotEmpty()) {
            "$effectiveText ${combinedRvTexts.joinToString(" ")}"
        } else {
            effectiveText
        }
        val kind = NotificationClassifier.classifyKind(
            packageName = packageName,
            category = notification.category,
            title = effectiveTitle,
            text = combinedForClassify,
            isOngoing = isOngoing,
            usesChronometer = effectiveUsesChronometer,
            progressMax = progressMax,
            progressIndeterminate = progressIndeterminate,
            shortCriticalText = shortCriticalText,
            hasMediaSession = hasMediaSession,
        )

        // 過濾使用者已關閉的分類
        val kindAllowed = when (kind) {
            ActivityKind.CALL -> settings.callLiveEnabled
            ActivityKind.TIMER -> settings.timerEnabled && settings.ongoingLiveActivitiesEnabled
            ActivityKind.NAVIGATION -> settings.navigationLiveEnabled && settings.ongoingLiveActivitiesEnabled
            ActivityKind.RECORDING -> settings.ongoingLiveActivitiesEnabled
            ActivityKind.DOWNLOAD -> settings.downloadLiveEnabled && settings.ongoingLiveActivitiesEnabled
            ActivityKind.LIVE_ONGOING -> settings.ongoingLiveActivitiesEnabled
            ActivityKind.NOTIFICATION -> settings.notificationsEnabled
            ActivityKind.MEDIA -> false // 由 MediaWatcher 專責處理
            ActivityKind.SYSTEM_EVENT -> true
        }
        if (!kindAllowed) return@runCatching null

        val appLabel = AppIconCache.getAppLabel(this, packageName)
        val appIcon = AppIconCache.getOrLoad(this, packageName, maxPx = 96)
        val largeIcon = messageAvatar ?: extractLargeIcon(notification)
        val bigPicture = extractBigPicture(extras)

        val fallbackAccent = when (kind) {
            ActivityKind.CALL -> 0xFF30D158.toInt()
            ActivityKind.TIMER -> 0xFFFF9F0A.toInt()
            ActivityKind.NAVIGATION -> 0xFF0A84FF.toInt()
            ActivityKind.RECORDING -> 0xFFFF453A.toInt()
            else -> BitmapUtils.extractVibrantColor(appIcon, 0xFF22D3EE.toInt())
        }
        val accentColor = if (notification.color != Notification.COLOR_DEFAULT && notification.color != 0) {
            val rawArgb = (0xFF shl 24) or (notification.color and 0x00FFFFFF)
            com.aether.dynamic.ui.AetherGlassTokens.ensureDarkSurfaceTextArgb(rawArgb, minLuminance = 0.36f)
        } else {
            fallbackAccent
        }

        val actions = extractActions(notification)
        val now = System.currentTimeMillis()
        val postedAt = sbn.postTime.takeIf { it > 0L } ?: now
        val timerInfo = if (kind == ActivityKind.TIMER) {
            TimerNotificationParser.resolveTimerInfo(
                category = notification.category,
                title = effectiveTitle,
                text = effectiveText,
                subText = subText,
                shortCriticalText = shortCriticalText,
                remoteTexts = combinedRvTexts,
                actionTitles = actions.map { it.title },
                usesChronometer = effectiveUsesChronometer,
                chronometerCountDown = effectiveChronometerCountDown,
                notificationWhen = notification.`when`,
                rvChronometerBaseEpoch = rvData.chronometerBaseEpoch,
                postedAtMillis = if (isInitialSync) postedAt else now,
                nowMillis = now,
                channelId = notification.channelId,
                extraDeadlineEpoch = clockExtras.deadlineEpoch,
            )
        } else {
            null
        }

        val expiresAt = if (kind == ActivityKind.TIMER || isOngoing || settings.keepNotificationsPersistent) {
            Long.MAX_VALUE
        } else {
            now + settings.notificationDurationSec * 1_000L
        }

        val allowAutoExpand = !isInitialSync &&
            !isOngoing &&
            kind == ActivityKind.NOTIFICATION &&
            settings.autoExpandNotifications &&
            !(settings.hideInLandscape && IslandBus.isLandscape.value)

        val autoExpandUntil = if (allowAutoExpand) {
            now + settings.autoExpandSeconds * 1_000L
        } else {
            0L
        }

        NotificationActivity(
            key = sbn.key,
            packageName = packageName,
            appLabel = appLabel,
            kind = kind,
            title = timerInfo?.cleanLabel ?: effectiveTitle.ifBlank { appLabel },
            text = effectiveText,
            subText = subText,
            appIcon = appIcon,
            largeIcon = largeIcon,
            bigPicture = bigPicture,
            accentColor = accentColor,
            contentIntent = notification.contentIntent,
            actions = actions,
            isOngoing = isOngoing,
            usesChronometer = timerInfo?.usesLiveClock ?: effectiveUsesChronometer,
            chronometerCountDown = timerInfo?.isCountDown ?: effectiveChronometerCountDown,
            baseTimeMillis = timerInfo?.baseTimeMillis ?: (notification.`when`.takeIf { it > 0L } ?: now),
            progress = progress,
            progressMax = progressMax,
            progressIndeterminate = progressIndeterminate,
            postedAtMillis = postedAt,
            expiresAtMillis = expiresAt,
            autoExpandUntilMillis = autoExpandUntil,
            isPaused = timerInfo?.isPaused ?: false,
            pausedDurationMs = timerInfo?.pausedDurationMs ?: 0L,
            displayTimeFallback = timerInfo?.displayFallback.orEmpty(),
        )
    }.getOrNull()

    private data class RemoteViewsTimerData(
        val chronometerBaseEpoch: Long = 0L,
        val chronometerCountDown: Boolean = false,
        val texts: List<String> = emptyList(),
    )

    private data class ClockExtrasHint(
        val deadlineEpoch: Long = 0L,
        val texts: List<String> = emptyList(),
    )

    private fun extractFromRemoteViews(
        packageName: String,
        notification: Notification,
        isClockLike: Boolean,
    ): RemoteViewsTimerData = runCatching {
        val pkgCtx = createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
        val texts = mutableListOf<String>()
        val chronoCandidates = mutableListOf<ChronometerCandidate>()
        val now = System.currentTimeMillis()
        val elapsedNow = SystemClock.elapsedRealtime()

        fun walk(view: View?) {
            if (view == null || view.visibility != View.VISIBLE) return
            when (view) {
                is Chronometer -> {
                    val base = view.base
                    val t = view.text?.toString()?.trim().orEmpty()
                    if (base > 0L) {
                        val epoch = now + (base - elapsedNow)
                        chronoCandidates += ChronometerCandidate(
                            epochMillis = epoch,
                            isCountDown = view.isCountDown,
                            text = t,
                        )
                    }
                    if (t.isNotEmpty()) texts += t
                }
                is TextView -> if (view !is Button) {
                    val t = view.text?.toString()?.trim().orEmpty()
                    if (t.isNotEmpty()) texts += t
                }
                is ViewGroup -> {
                    for (i in 0 until view.childCount) {
                        walk(view.getChildAt(i))
                    }
                }
            }
        }

        fun inflateAndWalk(candidates: List<android.widget.RemoteViews>) {
            for (rv in candidates) {
                runCatching {
                    val container = FrameLayout(pkgCtx)
                    val inflated = rv.apply(pkgCtx, container)
                    walk(inflated)
                }
            }
        }

        @Suppress("DEPRECATION")
        val directCandidates = listOfNotNull(
            notification.bigContentView,
            notification.contentView,
            notification.headsUpContentView,
        )
        inflateAndWalk(directCandidates)

        val directBestChrono = TimerNotificationParser.pickBestChronometer(chronoCandidates, now)
        val directHasPositiveDuration = (TimerNotificationParser.parseBestDurationMs(texts) ?: 0L) > 0L

        if (isClockLike && (directBestChrono == null && !directHasPositiveDuration)) {
            runCatching {
                val recovered = Notification.Builder.recoverBuilder(this, notification)
                val recoveredViews = listOfNotNull(
                    runCatching { recovered.createBigContentView() }.getOrNull(),
                    runCatching { recovered.createContentView() }.getOrNull(),
                    runCatching { recovered.createHeadsUpContentView() }.getOrNull(),
                )
                inflateAndWalk(recoveredViews)
            }
        }

        val bestChrono = TimerNotificationParser.pickBestChronometer(chronoCandidates, now)
        RemoteViewsTimerData(
            chronometerBaseEpoch = bestChrono?.epochMillis ?: 0L,
            chronometerCountDown = bestChrono?.isCountDown ?: false,
            texts = texts.distinct(),
        )
    }.getOrDefault(RemoteViewsTimerData())

    @Suppress("DEPRECATION")
    private fun extractClockExtras(
        extras: Bundle,
        nowMillis: Long,
        elapsedRealtimeMs: Long,
    ): ClockExtrasHint {
        val texts = mutableListOf<String>()
        var bestDeadline = 0L
        var fallbackDurationDeadline = 0L
        val maxHorizon = 48L * 3_600_000L
        val keyRegex = Regex("""end|target|expire|finish|deadline|chrono|base|remain|left|duration|countdown|timer""")

        fun considerLong(keyLower: String, value: Long) {
            if (value <= 0L || !keyRegex.containsMatchIn(keyLower)) return
            when {
                value in (nowMillis + 1_500L)..(nowMillis + maxHorizon) -> {
                    if (bestDeadline == 0L || value < bestDeadline) {
                        bestDeadline = value
                    }
                }
                (keyLower.contains("base") || keyLower.contains("chrono")) &&
                    value in (elapsedRealtimeMs + 1_500L)..(elapsedRealtimeMs + maxHorizon) -> {
                    val epoch = nowMillis + (value - elapsedRealtimeMs)
                    if (bestDeadline == 0L || epoch < bestDeadline) {
                        bestDeadline = epoch
                    }
                }
                (keyLower.contains("remain") || keyLower.contains("left") || keyLower.contains("duration")) &&
                    value in 1_000L..maxHorizon -> {
                    val epoch = nowMillis + value
                    if (fallbackDurationDeadline == 0L) {
                        fallbackDurationDeadline = epoch
                    }
                }
            }
        }

        fun scanBundle(bundle: Bundle, depth: Int) {
            if (depth > 1) return
            val keys = runCatching { bundle.keySet().toList() }.getOrDefault(emptyList())
            for (key in keys) {
                val lower = key.lowercase()
                val raw = runCatching { bundle.get(key) }.getOrNull() ?: continue
                when (raw) {
                    is Bundle -> scanBundle(raw, depth + 1)
                    is Long -> considerLong(lower, raw)
                    is Int -> if (lower.contains("remain") || lower.contains("left") || lower.contains("duration")) {
                        considerLong(lower, raw.toLong())
                    }
                    is CharSequence -> {
                        val s = raw.toString().trim()
                        if (s.isNotEmpty() && s.length <= 96 && !s.startsWith("com.") && !s.startsWith("android.")) {
                            texts += s
                        }
                    }
                }
            }
        }

        scanBundle(extras, depth = 0)
        return ClockExtrasHint(
            deadlineEpoch = if (bestDeadline > 0L) bestDeadline else fallbackDurationDeadline,
            texts = texts.distinct(),
        )
    }

    private data class RichTextResult(
        val title: String,
        val text: String,
        val subText: String,
        val avatar: Bitmap?,
    )

    private fun extractRichContent(extras: Bundle, tickerText: String = ""): RichTextResult {
        val baseTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigTitle = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val baseText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val infoText = extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString().orEmpty()
        val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString().orEmpty()
        val fallbackSub = subText.ifBlank { infoText.ifBlank { summaryText } }
        val fallbackBody = bigText.ifBlank {
            baseText.ifBlank {
                summaryText.ifBlank { infoText.ifBlank { tickerText } }
            }
        }

        // 1) 優先解析 MessagingStyle（LINE、WhatsApp、Telegram、IG、簡訊等）
        val messaging = extractMessagingStyle(extras)
        if (messaging != null) {
            return messaging.copy(
                title = messaging.title.ifBlank { bigTitle.ifBlank { baseTitle } },
                subText = fallbackSub,
            )
        }

        // 2) InboxStyle 多行摘要
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
        if (!textLines.isNullOrEmpty()) {
            val latest = textLines.mapNotNull { it?.toString()?.trim() }
                .filter { it.isNotEmpty() }
                .takeLast(3)
                .joinToString("\n")
            if (latest.isNotBlank()) {
                return RichTextResult(
                    title = bigTitle.ifBlank { baseTitle },
                    text = latest,
                    subText = fallbackSub,
                    avatar = null,
                )
            }
        }

        // 3) 一般 / BigTextStyle / info / summary / ticker fallback
        return RichTextResult(
            title = bigTitle.ifBlank { baseTitle },
            text = fallbackBody,
            subText = fallbackSub,
            avatar = null,
        )
    }

    @Suppress("DEPRECATION")
    private fun extractMessagingStyle(extras: Bundle): RichTextResult? {
        val messagesParcelables = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            ?: return null
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString().orEmpty()

        val sender: String
        val body: String
        val avatarIcon: Icon?
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val messages = Notification.MessagingStyle.Message.getMessagesFromBundleArray(messagesParcelables)
            if (messages.isNullOrEmpty()) return null
            val latest = messages.last()
            sender = latest.senderPerson?.name?.toString()
                ?: latest.sender?.toString().orEmpty()
            body = latest.text?.toString().orEmpty()
            avatarIcon = latest.senderPerson?.icon
        } else {
            val latestBundle = messagesParcelables.filterIsInstance<Bundle>().lastOrNull()
                ?: return null
            val senderPerson = latestBundle.getParcelable<android.app.Person>("sender_person")
            sender = senderPerson?.name?.toString()
                ?: latestBundle.getCharSequence("sender")?.toString().orEmpty()
            body = latestBundle.getCharSequence("text")?.toString().orEmpty()
            avatarIcon = senderPerson?.icon
        }
        val title = when {
            conversationTitle.isNotBlank() && sender.isNotBlank() && conversationTitle != sender ->
                "$conversationTitle · $sender"
            conversationTitle.isNotBlank() -> conversationTitle
            sender.isNotBlank() -> sender
            else -> ""
        }
        val avatar = avatarIcon?.let { loadIconBitmap(it, 128) }
        return RichTextResult(
            title = title,
            text = body,
            subText = "",
            avatar = avatar,
        )
    }

    @Suppress("DEPRECATION")
    private fun extractLargeIcon(notification: Notification): Bitmap? {
        val icon: Icon? = notification.getLargeIcon()
        if (icon != null) {
            return loadIconBitmap(icon, 128)
        }
        val bmp = notification.largeIcon
        return BitmapUtils.scaleDown(bmp, 128)
    }

    @Suppress("DEPRECATION")
    private fun extractBigPicture(extras: Bundle): Bitmap? {
        val bmp: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_PICTURE, Bitmap::class.java)
        } else {
            extras.getParcelable(Notification.EXTRA_PICTURE)
        }
        return BitmapUtils.scaleDown(bmp, 480)
    }

    private fun loadIconBitmap(icon: Icon, maxPx: Int): Bitmap? = try {
        val drawable = icon.loadDrawable(this)
        BitmapUtils.drawableToBitmap(drawable, maxPx)
    } catch (_: Throwable) {
        null
    }

    private fun extractActions(notification: Notification): List<NotificationActionItem> {
        val rawActions = notification.actions ?: return emptyList()
        return rawActions.take(3).mapIndexedNotNull { idx, action ->
            val title = action.title?.toString()?.trim().orEmpty()
            if (title.isEmpty() || action.actionIntent == null) return@mapIndexedNotNull null
            val remoteInput = action.remoteInputs?.firstOrNull { it.allowFreeFormInput }
                ?: action.remoteInputs?.firstOrNull()
            NotificationActionItem(
                index = idx,
                title = title,
                pendingIntent = action.actionIntent,
                remoteInputKey = remoteInput?.resultKey,
                remoteInputLabel = remoteInput?.label?.toString(),
                hasRemoteInput = remoteInput != null,
                rawAction = action,
            )
        }
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<DynamicNotificationListener>? = null

        /** 使用者是否已在系統設定授權通知存取 */
        fun isAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            val component = ComponentName(context, DynamicNotificationListener::class.java)
            return enabled.split(":").any {
                ComponentName.unflattenFromString(it) == component
            }
        }

        /** 立即掃描系統現有活躍通知並同步至動態島 */
        fun syncActiveNotifications() {
            instanceRef?.get()?.syncFromSystem()
        }

        /** 同步清除系統通知列上的該筆通知 */
        fun cancelSystemNotification(key: String) {
            runCatching {
                instanceRef?.get()?.cancelNotification(key)
            }
        }

        /** 送出 Direct Quick Reply（透過 Android RemoteInput API） */
        fun sendQuickReply(
            context: Context,
            actionItem: NotificationActionItem,
            replyText: String,
        ): Boolean {
            val trimmed = replyText.trim()
            if (trimmed.isEmpty()) return false
            val rawAction = actionItem.rawAction ?: return false
            val remoteInputs = rawAction.remoteInputs ?: return false
            val pendingIntent = actionItem.pendingIntent ?: return false
            return try {
                val intent = Intent()
                val results = Bundle()
                for (input in remoteInputs) {
                    results.putCharSequence(input.resultKey, trimmed)
                }
                RemoteInput.addResultsToIntent(remoteInputs, intent, results)
                pendingIntent.send(context, 0, intent)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
