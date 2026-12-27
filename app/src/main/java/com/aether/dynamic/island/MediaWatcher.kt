package com.aether.dynamic.island

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import com.aether.dynamic.notify.DynamicNotificationListener

/**
 * 透過 MediaSessionManager 讀取播放中媒體。
 * getActiveSessions 需要通知存取權（以通知監聽器的 ComponentName 查詢）。
 */
class MediaWatcher(private val context: Context) {

    private val sessionManager: MediaSessionManager? =
        context.getSystemService(MediaSessionManager::class.java)

    private val listenerComponent =
        ComponentName(context, DynamicNotificationListener::class.java)

    @Volatile
    private var activeController: MediaController? = null

    /** 輪詢一次目前媒體狀態並寫入 IslandBus；回傳是否有媒體 */
    fun poll(): Boolean {
        val manager = sessionManager ?: return false
        val controllers = try {
            manager.getActiveSessions(listenerComponent)
        } catch (e: SecurityException) {
            // 尚未授權通知存取
            activeController = null
            IslandBus.setMedia(null)
            return false
        } catch (e: Exception) {
            return false
        }

        // 優先選正在播放的，其次暫停中的
        val controller = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PAUSED
        } ?: controllers.firstOrNull()

        if (controller == null) {
            activeController = null
            IslandBus.setMedia(null)
            return false
        }

        activeController = controller
        val metadata = controller.metadata
        val state = controller.playbackState
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING

        val position = if (state != null) {
            val elapsed = if (isPlaying) {
                (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime) *
                    state.playbackSpeed
            } else 0f
            (state.position + elapsed).toLong().coerceAtLeast(0)
        } else 0L

        val pkg = controller.packageName ?: ""
        IslandBus.setMedia(
            MediaState(
                packageName = pkg,
                appLabel = appLabel(pkg),
                title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                    ?: "未知歌曲",
                artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                    ?: "",
                art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART),
                isPlaying = isPlaying,
                positionMs = position,
                durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            )
        )
        return true
    }

    fun playPause() {
        val controller = activeController ?: return
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) controller.transportControls.pause()
        else controller.transportControls.play()
        poll()
    }

    fun next() {
        activeController?.transportControls?.skipToNext()
    }

    fun previous() {
        activeController?.transportControls?.skipToPrevious()
    }

    private fun appLabel(packageName: String): String {
        if (packageName.isBlank()) return ""
        return try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (e: Exception) {
            packageName
        }
    }
}
