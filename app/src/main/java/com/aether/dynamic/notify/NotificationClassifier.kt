package com.aether.dynamic.notify

import com.aether.dynamic.island.ActivityKind

/**
 * 純 Kotlin 通知過濾與分類器（可直接在 JVM 單元測試驗證）。
 * 負責決定：
 * 1. 哪些 App 可以喚醒動態島（預設所有 App 皆可，支援黑名單 / 白名單）
 * 2. 排除系統雜訊、群組摘要與 MediaStyle（交由 MediaWatcher 處理避免重複）
 * 3. 精準將通知分類為通話、計時器、導航、錄音、下載、即時動態或一般通知
 */
object NotificationClassifier {

    private const val CATEGORY_CALL = "call"
    private const val CATEGORY_ALARM = "alarm"
    private const val CATEGORY_STOPWATCH = "stopwatch"
    private const val CATEGORY_NAVIGATION = "navigation"
    private const val CATEGORY_PROGRESS = "progress"
    private const val CATEGORY_TRANSPORT = "transport"

    private val MEDIA_TEMPLATES = setOf(
        "android.app.Notification\$MediaStyle",
        "android.app.Notification\$DecoratedMediaCustomViewStyle",
        "androidx.media.app.NotificationCompat\$MediaStyle",
        "androidx.media.app.NotificationCompat\$DecoratedMediaCustomViewStyle",
    )

    private val SYSTEM_NOISE_PACKAGES = setOf(
        "android",
        "com.android.systemui",
        "com.android.providers.settings",
    )

    private val SYSTEM_ONLY_NOISE_KEYWORDS = listOf(
        "正在背景執行",
        "running in the background",
        "is using battery",
        "displaying over other apps",
        "在其他應用程式上層顯示",
        "開發人員選項",
        "android 系統",
    )

    private val GLOBAL_OS_NOISE_KEYWORDS = listOf(
        "選擇輸入法",
        "choose input method",
        "select keyboard",
        "usb 偵錯",
        "usb debugging",
        "充電中 via usb",
        "charging this device via usb",
    )

    private val NAVIGATION_KEYWORDS = listOf(
        "maps",
        "navigation",
        "navi",
        "waze",
        "導航",
        "轉彎",
        "左轉",
        "右轉",
        "直行",
        "迴轉",
        "抵達",
        "公尺後",
        "公里後",
        "eta",
    )

    private val TIMER_KEYWORDS = listOf(
        "計時器",
        "倒數",
        "碼錶",
        "碼表",
        "鬧鐘",
        "timer",
        "stopwatch",
        "countdown",
        "alarm",
    )

    private val RECORDING_KEYWORDS = listOf(
        "錄音",
        "錄影",
        "螢幕錄製",
        "正在錄製",
        "recording",
        "screen record",
        "voice recorder",
    )

    private val DOWNLOAD_KEYWORDS = listOf(
        "下載",
        "上傳",
        "安裝中",
        "更新中",
        "downloading",
        "uploading",
        "installing",
    )

    private val CALL_KEYWORDS = listOf(
        "來電",
        "通話中",
        "正在通話",
        "撥號中",
        "incoming call",
        "ongoing call",
        "calling",
    )

    /** 判斷此 App 是否允許喚醒動態島 */
    fun shouldProcessApp(
        packageName: String,
        selfPackage: String,
        allAppsEnabled: Boolean,
        allowedPackages: Set<String>,
        blockedPackages: Set<String>,
    ): Boolean {
        if (packageName.isBlank()) return false
        if (packageName == selfPackage) return false
        return if (allAppsEnabled) {
            packageName !in blockedPackages
        } else {
            packageName in allowedPackages
        }
    }

    /** 判斷是否為時鐘 / 計時器 / 碼錶類套件 */
    fun isClockOrTimerPackage(packageName: String): Boolean {
        val pkg = packageName.lowercase()
        return pkg.contains("clock") || pkg.contains("timer") || pkg.contains("stopwatch")
    }

    /** 判斷是否為應忽略的雜訊通知（媒體通知、群組摘要、無內容、系統背景提醒等） */
    fun isNoiseNotification(
        packageName: String,
        template: String?,
        isGroupSummary: Boolean,
        isOngoing: Boolean,
        title: String,
        text: String,
        subText: String,
        hasProgress: Boolean,
        usesChronometer: Boolean,
        shortCriticalText: String = "",
        hasRemoteViews: Boolean = false,
        hasActions: Boolean = false,
        hasContentIntent: Boolean = false,
    ): Boolean {
        if (isGroupSummary) return true
        // 媒體播放交由 MediaWatcher 專責讀取 MediaSession，避免出現兩張卡
        if (template != null && template in MEDIA_TEMPLATES) return true
        val isSystemNoisePkg = packageName in SYSTEM_NOISE_PACKAGES
        val hasContent = title.isNotBlank() || text.isNotBlank() || subText.isNotBlank() ||
            shortCriticalText.isNotBlank() || hasProgress || usesChronometer ||
            (hasRemoteViews && isClockOrTimerPackage(packageName)) ||
            (isOngoing && !isSystemNoisePkg && (hasRemoteViews || hasActions || hasContentIntent))
        if (!hasContent) return true

        val combined = "$title $text $subText $shortCriticalText".lowercase()
        if (isOngoing && isSystemNoisePkg) {
            // 保留系統中真正有意義的錄影 / 計時 / 進度通知，濾掉輸入法與 USB 雜訊
            if (!hasProgress && !usesChronometer && RECORDING_KEYWORDS.none { combined.contains(it) }) {
                return true
            }
        }
        if (isOngoing && isSystemNoisePkg && SYSTEM_ONLY_NOISE_KEYWORDS.any { combined.contains(it) }) {
            return true
        }
        if (isOngoing && GLOBAL_OS_NOISE_KEYWORDS.any { combined.contains(it) }) {
            return true
        }
        return false
    }

    /** 依據類別、權重與關鍵字判斷此通知屬於哪種 Dynamic Island 活動 */
    fun classifyKind(
        packageName: String,
        category: String?,
        title: String,
        text: String,
        isOngoing: Boolean,
        usesChronometer: Boolean,
        progressMax: Int,
        progressIndeterminate: Boolean,
        shortCriticalText: String = "",
        hasMediaSession: Boolean = false,
    ): ActivityKind {
        val cat = category?.lowercase().orEmpty()
        val pkg = packageName.lowercase()
        val combined = "$title $text $shortCriticalText".lowercase()

        if (cat == CATEGORY_CALL || (isOngoing && CALL_KEYWORDS.any { combined.contains(it) })) {
            return ActivityKind.CALL
        }
        if (cat == CATEGORY_NAVIGATION ||
            ((pkg.contains("maps") || pkg.contains("waze") || pkg.contains("nav")) &&
                (isOngoing || usesChronometer)) ||
            (isOngoing && NAVIGATION_KEYWORDS.any { combined.contains(it) })
        ) {
            return ActivityKind.NAVIGATION
        }
        val isUpcomingAlarmReminder = (combined.contains("即將響起") || combined.contains("upcoming alarm")) &&
            !usesChronometer && !isOngoing
        if (!isUpcomingAlarmReminder && (
                cat == CATEGORY_ALARM || cat == CATEGORY_STOPWATCH ||
                    ((isClockOrTimerPackage(pkg) || pkg.contains("alarm")) && (
                        usesChronometer ||
                            isOngoing ||
                            TIMER_KEYWORDS.any { combined.contains(it) } ||
                            TimerNotificationParser.parseDurationMs(combined) != null
                        )) ||
                    (usesChronometer && TIMER_KEYWORDS.any { combined.contains(it) })
                )
        ) {
            return ActivityKind.TIMER
        }
        if (isOngoing && RECORDING_KEYWORDS.any { combined.contains(it) }) {
            return ActivityKind.RECORDING
        }
        if (cat == CATEGORY_PROGRESS || progressMax > 0 || progressIndeterminate ||
            (isOngoing && DOWNLOAD_KEYWORDS.any { combined.contains(it) })
        ) {
            return ActivityKind.DOWNLOAD
        }
        if (cat == CATEGORY_TRANSPORT && hasMediaSession) {
            return ActivityKind.MEDIA
        }
        return if (isOngoing) ActivityKind.LIVE_ONGOING else ActivityKind.NOTIFICATION
    }
}
