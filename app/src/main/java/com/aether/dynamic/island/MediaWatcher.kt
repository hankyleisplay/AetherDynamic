package com.aether.dynamic.island

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.aether.dynamic.notify.DynamicNotificationListener
import com.aether.dynamic.util.AppIconCache
import com.aether.dynamic.util.BitmapUtils

/**
 * 即時媒體監控：
 * 1. 註冊 OnActiveSessionsChangedListener 與 MediaController.Callback 即時回呼（切歌/播放/暫停零延遲）
 * 2. 保留 poll() 作為安全輪詢備援（驅動進度條更新與權限恢復）
 * 3. 快取專輯封面與從封面萃取的鮮明主色
 */
class MediaWatcher(private val context: Context) {

    private val sessionManager: MediaSessionManager? =
        context.getSystemService(MediaSessionManager::class.java)

    private val listenerComponent =
        ComponentName(context, DynamicNotificationListener::class.java)

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var activeController: MediaController? = null

    @Volatile
    private var isListenerRegistered = false

    private var cachedTrackKey: String = ""
    private var cachedArt: Bitmap? = null
    private var cachedAccent: Int = DEFAULT_ACCENT

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateActiveController(controllers)
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushFromController(activeController, forceUpdate = true)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushFromController(activeController, forceUpdate = true)
        }

        override fun onSessionDestroyed() {
            poll()
        }
    }

    fun start() {
        if (isListenerRegistered) return
        val manager = sessionManager ?: return
        try {
            manager.addOnActiveSessionsChangedListener(
                sessionsChangedListener,
                listenerComponent,
                mainHandler,
            )
            isListenerRegistered = true
        } catch (_: SecurityException) {
            isListenerRegistered = false
        } catch (_: Throwable) {
            isListenerRegistered = false
        }
        poll()
    }

    fun stop() {
        if (isListenerRegistered) {
            runCatching {
                sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            }
            isListenerRegistered = false
        }
        runCatching {
            activeController?.unregisterCallback(controllerCallback)
        }
        activeController = null
    }

    /** 輪詢一次目前媒體狀態並寫入 IslandBus；回傳是否有媒體 */
    fun poll(): Boolean {
        val manager = sessionManager ?: return false
        if (!isListenerRegistered) {
            try {
                manager.addOnActiveSessionsChangedListener(
                    sessionsChangedListener,
                    listenerComponent,
                    mainHandler,
                )
                isListenerRegistered = true
            } catch (_: Throwable) {
                // 尚未授權通知存取時維持靜默
            }
        }
        val controllers = try {
            manager.getActiveSessions(listenerComponent)
        } catch (_: SecurityException) {
            detachCurrentController()
            IslandBus.setMedia(null)
            return false
        } catch (_: Throwable) {
            return false
        }
        return updateActiveController(controllers)
    }

    private fun updateActiveController(controllers: List<MediaController>?): Boolean {
        val list = controllers.orEmpty()
        // 優先選正在播放的，其次緩衝中，再其次暫停中的
        val chosen = list.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: list.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_BUFFERING
        } ?: list.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PAUSED
        } ?: list.firstOrNull()

        if (chosen == null) {
            detachCurrentController()
            IslandBus.setMedia(null)
            return false
        }

        val current = activeController
        if (current?.sessionToken != chosen.sessionToken) {
            runCatching { current?.unregisterCallback(controllerCallback) }
            activeController = chosen
            runCatching { chosen.registerCallback(controllerCallback, mainHandler) }
        }
        pushFromController(chosen, forceUpdate = false)
        return true
    }

    private fun detachCurrentController() {
        runCatching { activeController?.unregisterCallback(controllerCallback) }
        activeController = null
    }

    private fun pushFromController(controller: MediaController?, forceUpdate: Boolean) {
        if (controller == null) {
            IslandBus.setMedia(null)
            return
        }
        val metadata = controller.metadata
        val state = controller.playbackState
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING ||
            state?.state == PlaybackState.STATE_BUFFERING
        val durationMs = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)

        val position = if (state != null) {
            val elapsed = if (state.state == PlaybackState.STATE_PLAYING) {
                (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime) *
                    state.playbackSpeed
            } else 0f
            (state.position + elapsed).toLong().coerceAtLeast(0L).let { pos ->
                if (durationMs > 0L) pos.coerceAtMost(durationMs) else pos
            }
        } else 0L

        val pkg = controller.packageName ?: ""
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "未知歌曲"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""

        val previous = IslandBus.media.value
        val trackKey = "$pkg|$title|$artist"

        // 收合時進度看不到：非強制更新且僅進度變動時略過，減少不必要重組
        if (!forceUpdate && previous != null && !IslandBus.expanded.value &&
            previous.packageName == pkg &&
            previous.title == title &&
            previous.artist == artist &&
            previous.isPlaying == isPlaying &&
            previous.durationMs == durationMs
        ) {
            return
        }

        val rawArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val art: Bitmap?
        val accent: Int
        if (trackKey == cachedTrackKey && cachedArt != null && !cachedArt!!.isRecycled) {
            art = cachedArt
            accent = cachedAccent
        } else {
            val scaledArt = BitmapUtils.scaleDown(rawArt, 320)
            val appIconFallback = if (scaledArt == null) AppIconCache.getOrLoad(context, pkg, 96) else null
            art = scaledArt
            accent = BitmapUtils.extractVibrantColor(scaledArt ?: appIconFallback, DEFAULT_ACCENT)
            cachedTrackKey = trackKey
            cachedArt = scaledArt
            cachedAccent = accent
        }

        IslandBus.setMedia(
            MediaState(
                packageName = pkg,
                appLabel = AppIconCache.getAppLabel(context, pkg),
                title = title,
                artist = artist,
                art = art,
                appIcon = AppIconCache.getOrLoad(context, pkg, 96),
                isPlaying = isPlaying,
                positionMs = position,
                durationMs = durationMs,
                accentColor = accent,
            )
        )
    }

    fun playPause() {
        val controller = activeController ?: return
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        runCatching {
            if (playing) controller.transportControls.pause()
            else controller.transportControls.play()
        }
        mainHandler.postDelayed({ pushFromController(activeController, forceUpdate = true) }, 120)
    }

    fun next() {
        runCatching { activeController?.transportControls?.skipToNext() }
    }

    fun previous() {
        runCatching { activeController?.transportControls?.skipToPrevious() }
    }

    fun seekTo(positionMs: Long) {
        val controller = activeController ?: return
        runCatching { controller.transportControls.seekTo(positionMs.coerceAtLeast(0L)) }
        mainHandler.postDelayed({ pushFromController(activeController, forceUpdate = true) }, 80)
    }

    fun openMediaApp() {
        val controller = activeController ?: return
        try {
            val sessionActivity = controller.sessionActivity
            if (sessionActivity != null) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = android.app.ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                        .toBundle()
                    sessionActivity.send(context, 0, null, null, null, null, opts)
                } else {
                    sessionActivity.send()
                }
                return
            }
        } catch (_: Throwable) {
            // 降級改用啟動 Intent
        }
        val pkg = controller.packageName ?: return
        runCatching {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null) context.startActivity(launch)
        }
    }

    companion object {
        private const val DEFAULT_ACCENT: Int = 0xFF22D3EE.toInt()
    }
}
