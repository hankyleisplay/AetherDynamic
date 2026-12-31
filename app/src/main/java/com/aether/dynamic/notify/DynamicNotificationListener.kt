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

import com.aether.dynamic.island.LiveFeed
import com.aether.dynamic.island.IslandService
import com.aether.dynamic.island.progressOf


class DynamicNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        LiveFeed.restore = { restoreActive() }
        restoreActive()
    }

    private fun restoreActive() {
        if (!IslandBus.serviceRunning.value) return
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        active.sortedBy { it.postTime }.forEach { receive(it, true) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { LiveFeed.remove(it.key) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null) receive(sbn, false)
    }

    private fun receive(sbn: StatusBarNotification, silent: Boolean) {
        val n = sbn.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        val s = Prefs.load(this)
        if (!s.enabled || !s.notificationsEnabled || pkg in s.blocked ||
            n.visibility == Notification.VISIBILITY_SECRET ||
            n.flags and Notification.FLAG_GROUP_SUMMARY != 0 ||
            getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != false ||
            getSystemService(PowerManager::class.java)?.isInteractive != true ||
            !Settings.canDrawOverlays(this)) {
            LiveFeed.remove(sbn.key)
            return
        }
        val x = n.extras
        val progress = progressOf(x.getInt(Notification.EXTRA_PROGRESS), x.getInt(Notification.EXTRA_PROGRESS_MAX))
        val indefinite = x.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)
        val clock = n.`when`.takeIf { it > 0 && x.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) }
        val ongoing = sbn.isOngoing || indefinite || (progress != null && progress < 100) ||
            clock != null || n.category == Notification.CATEGORY_NAVIGATION || n.category == Notification.CATEGORY_CALL
        if ((ongoing && !s.live) || (s.musicEnabled && x.containsKey(Notification.EXTRA_MEDIA_SESSION))) {
            LiveFeed.remove(sbn.key)
            return
        }
        if (silent && !ongoing) return
        if (!IslandBus.serviceRunning.value) {
            if (silent || !IslandService.startIfEnabled(this)) return
        }
        val label = appLabel(pkg)
        val title = if (s.privateText) label else x.getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()?.take(140).orEmpty().ifBlank { label }
        val body = if (s.privateText) "" else (x.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: x.getCharSequence(Notification.EXTRA_TEXT) ?: x.getCharSequence(Notification.EXTRA_SUB_TEXT))
            ?.toString()?.take(500).orEmpty()
        LiveFeed.put(TransientEvent.Notification(
            key = sbn.key, pkg = pkg, ongoing = ongoing,
            percent = progress, indefinite = indefinite, clock = clock,
            countdown = x.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN),
            actions = if (s.privateText) emptyList() else n.actions.orEmpty().filter { it.actionIntent != null && !it.isContextual },
            appLabel = label, title = title, text = body,
            icon = appIcon(pkg), contentIntent = n.contentIntent,
            expiresAtMillis = System.currentTimeMillis() + s.timeout * 1000L
        ), silent)
    }

    override fun onListenerDisconnected() {
        LiveFeed.restore = null
        LiveFeed.clear()
        IslandBus.setMedia(null)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        LiveFeed.restore = null
        LiveFeed.clear()
        super.onDestroy()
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
