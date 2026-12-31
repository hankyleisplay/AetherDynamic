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

        // 隱私與螢幕狀態檢查：熄屏不顯示；秘密通知永遠跳過；鎖屏依使用者設定決定
        val isInteractive = getSystemService(PowerManager::class.java)?.isInteractive == true
        val isLocked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        if (!isInteractive) return@runCatching null
        if (isLocked && !settings.showOnLockscreen) return@runCatching null
        if (notification.visibility == Notification.VISIBILITY_SECRET) return@runCatching null

        val extras = notification.extras ?: Bundle.EMPTY
        val template = extras.getString(Notification.EXTRA_TEMPLATE)
        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0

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

        val (rawTitle, rawText, subText, messageAvatar) = extractRichContent(extras)
        val isClockLike = NotificationClassifier.isClockOrTimerPackage(packageName) ||
            notification.category == Notification.CATEGORY_ALARM ||
            notification.category == "stopwatch"
        val rvData = if (hasRemoteViews && (isClockLike || (rawTitle.isBlank() && rawText.isBlank()))) {
            extractFromRemoteViews(packageName, notification)
        } else {
            RemoteViewsTimerData()
        }

        val effectiveTitle = rawTitle.ifBlank { rvData.texts.firstOrNull().orEmpty() }
        val effectiveText = rawText.ifBlank {
            rvData.texts.firstOrNull { it != effectiveTitle }.orEmpty()
        }
        val effectiveUsesChronometer = usesChronometer || rvData.chronometerBaseEpoch > 0L
        val effectiveChronometerCountDown = chronometerCountDown || rvData.chronometerCountDown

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
            )
        ) {
            return@runCatching null
        }

        val combinedForClassify = if (rvData.texts.isNotEmpty()) {
            "$effectiveText ${rvData.texts.joinToString(" ")}"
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
            (0xFF shl 24) or (notification.color and 0x00FFFFFF)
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
                remoteTexts = rvData.texts,
                actionTitles = actions.map { it.title },
                usesChronometer = effectiveUsesChronometer,
                chronometerCountDown = effectiveChronometerCountDown,
                notificationWhen = notification.`when`,
                rvChronometerBaseEpoch = rvData.chronometerBaseEpoch,
                postedAtMillis = if (isInitialSync) postedAt else now,
                nowMillis = now,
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

    private fun extractFromRemoteViews(
        packageName: String,
        notification: Notification,
    ): RemoteViewsTimerData = runCatching {
        val pkgCtx = createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
        val texts = mutableListOf<String>()
        var chronoEpoch = 0L
        var chronoCountDown = false

        fun walk(view: View?) {
            if (view == null) return
            when (view) {
                is Chronometer -> {
                    val base = view.base
                    if (base > 0L && chronoEpoch == 0L) {
                        chronoEpoch = System.currentTimeMillis() + (base - SystemClock.elapsedRealtime())
                        chronoCountDown = view.isCountDown
                    }
                    val t = view.text?.toString()?.trim().orEmpty()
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

        @Suppress("DEPRECATION")
        val candidates = listOfNotNull(
            notification.bigContentView,
            notification.contentView,
            notification.headsUpContentView,
        )
        for (rv in candidates) {
            runCatching {
                val container = FrameLayout(pkgCtx)
                val inflated = rv.apply(pkgCtx, container)
                walk(inflated)
            }
        }
        RemoteViewsTimerData(
            chronometerBaseEpoch = chronoEpoch,
            chronometerCountDown = chronoCountDown,
            texts = texts.distinct(),
        )
    }.getOrDefault(RemoteViewsTimerData())

    private data class RichTextResult(
        val title: String,
        val text: String,
        val subText: String,
        val avatar: Bitmap?,
    )

    private fun extractRichContent(extras: Bundle): RichTextResult {
        val baseTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigTitle = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val baseText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        // 1) 優先解析 MessagingStyle（LINE、WhatsApp、Telegram、IG、簡訊等）
        val messaging = extractMessagingStyle(extras)
        if (messaging != null) {
            return messaging.copy(
                title = messaging.title.ifBlank { bigTitle.ifBlank { baseTitle } },
                subText = subText,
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
                    subText = subText,
                    avatar = null,
                )
            }
        }

        // 3) 一般 / BigTextStyle
        return RichTextResult(
            title = bigTitle.ifBlank { baseTitle },
            text = bigText.ifBlank { baseText },
            subText = subText,
            avatar = null,
        )
    }

    @Suppress("DEPRECATION")
    private fun extractMessagingStyle(extras: Bundle): RichTextResult? {
        val messagesParcelables = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            ?: return null
        val messages = Notification.MessagingStyle.Message.getMessagesFromBundleArray(messagesParcelables)
        if (messages.isNullOrEmpty()) return null

        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString().orEmpty()
        val latest = messages.last()
        val sender = latest.senderPerson?.name?.toString()
            ?: latest.sender?.toString().orEmpty()
        val body = latest.text?.toString().orEmpty()
        val title = when {
            conversationTitle.isNotBlank() && sender.isNotBlank() && conversationTitle != sender ->
                "$conversationTitle · $sender"
            conversationTitle.isNotBlank() -> conversationTitle
            sender.isNotBlank() -> sender
            else -> ""
        }
        val avatar = latest.senderPerson?.icon?.let { loadIconBitmap(it, 128) }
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
