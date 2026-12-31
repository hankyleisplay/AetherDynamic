package com.aether.dynamic.island

import android.app.*
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.*

/** Visible, explicit confirmation. Drafts never leave this screen until Send. */
class ReplyActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val key = intent.getStringExtra("key")
        val stamp = intent.getLongExtra("posted", 0L)
        fun current() = LiveFeed.items.value.firstOrNull { it.key == key && it.expiresAtMillis == stamp }
        val notice = current() ?: return finish()
        val action = notice.actions.getOrNull(intent.getIntExtra("index", -1)) ?: return finish()
        val input = action.remoteInputs?.firstOrNull { it.allowFreeFormInput } ?: return finish()
        val field = EditText(this).apply { hint = "輸入回覆"; isSaveEnabled = false }
        AlertDialog.Builder(this).setTitle(notice.appLabel)
            .setMessage(notice.title).setView(field)
            .setNegativeButton("取消", null)
            .setPositiveButton("送出") { _, _ ->
                val message = field.text.toString().trim()
                if (message.isNotEmpty()) {
                    runCatching {
                        check(current() === notice && IslandBus.serviceRunning.value &&
                            getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false)
                        val data = Intent()
                        RemoteInput.addResultsToIntent(arrayOf(input), data, Bundle().apply {
                            putCharSequence(input.resultKey, message)
                        })
                        action.actionIntent.send(this, 0, data)
                    }.onFailure { Toast.makeText(this, "通知已更新或失效，請至原 App 回覆", Toast.LENGTH_LONG).show() }
                }
            }.setOnDismissListener { finish() }.show().window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    override fun onStop() { super.onStop(); finish() }
}
