package com.aether.dynamic.island

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** 開機後若使用者先前已啟用動態島，自動恢復膠囊 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            IslandService.startIfEnabled(context)
        }
    }
}
