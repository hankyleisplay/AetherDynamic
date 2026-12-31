package com.aether.dynamic.notify

import android.app.Notification
import android.app.KeyguardManager
import android.os.PowerManager
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.aether.dynamic.island.IslandBus
import com.aether.dynamic.island.Prefs
import com.aether.dynamic.island.TransientEvent

/**
 * 通知監聽器：
 * 1. 收到通知時把標題 / 內容彈到動態島膠囊，點膠囊開啟來源 App
 * 2. 它的 ComponentName 也是 MediaSessionManager 查詢播放狀態的鑰匙
 */
class DynamicNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val packageName = sbn.packageName ?: return

        // 自己 App 的常駐通知不要彈
        if (packageName == this.packageName) return
        // 持續性通知（播放器、前景服務等）不彈，避免洗版
        if (notification.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val settings = Prefs.load(this)
        if (!settings.enabled || !settings.notificationsEnabled) return

        // 不接收鎖定畫面、關閉螢幕或來源 App 標記為秘密的通知。
        if (getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false) return
        if (getSystemService(PowerManager::class.java)?.isInteractive != true) return
        if (notification.visibility == Notification.VISIBILITY_SECRET) return
        if (!IslandBus.serviceRunning.value) return

        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        IslandBus.postTransient(
            TransientEvent.Notification(
                appLabel = appLabel(packageName),
                title = title,
                text = text,
                icon = appIcon(packageName),
                contentIntent = notification.contentIntent,
                expiresAtMillis = System.currentTimeMillis() + 5_000,
            )
        )
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        IslandBus.clearTransient()
        IslandBus.setMedia(null)
    }

    private fun appLabel(packageName: String): String = try {
        val pm = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (e: Exception) {
        packageName
    }

    private fun appIcon(packageName: String) = try {
        packageManager.getApplicationIcon(packageName)
    } catch (e: Exception) {
        null
    }

    companion object {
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
    }
}
