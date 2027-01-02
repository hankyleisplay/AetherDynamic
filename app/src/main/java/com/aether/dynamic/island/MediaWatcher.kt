package com.aether.dynamic.island

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.Rating
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.aether.dynamic.notify.DynamicNotificationListener
import com.aether.dynamic.util.AppIconCache
import com.aether.dynamic.util.BitmapUtils

/**
 * 即時媒體監控：
 * 1. 註冊 OnActiveSessionsChangedListener、MediaController.Callback 與 AudioDeviceCallback（零延遲更新切歌/裝置切換）
 * 2. 解析 PlaybackState.CustomAction（隨機播放、最愛、重複播放等）與 Rating 喜歡狀態，並保留原生圖示與色彩資訊
 * 3. 偵測目前音訊輸出裝置（藍牙耳機、USB、有線耳機、投影裝置、本機喇叭）
 * 4. 保留 poll() 作為安全輪詢備援（驅動進度條更新與權限恢復）
 */
class MediaWatcher(private val context: Context) {

    private data class CustomActionIconMeta(
        val bitmap: Bitmap?,
        val resName: String,
        val isColorized: Boolean,
    )

    private val sessionManager: MediaSessionManager? =
        context.getSystemService(MediaSessionManager::class.java)

    private val audioManager: AudioManager? =
        context.getSystemService(AudioManager::class.java)

    private val listenerComponent =
        ComponentName(context, DynamicNotificationListener::class.java)

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingSyncRunnables = mutableListOf<Runnable>()

    @Volatile
    private var activeController: MediaController? = null

    @Volatile
    private var isListenerRegistered = false

    @Volatile
    private var isAudioCallbackRegistered = false

    private var cachedTrackKey: String = ""
    private var cachedArt: Bitmap? = null
    private var cachedAccent: Int = DEFAULT_ACCENT
    private val customActionIconCache = HashMap<String, CustomActionIconMeta>()

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateActiveController(controllers)
        }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            pushFromController(activeController, forceUpdate = true)
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            pushFromController(activeController, forceUpdate = true)
        }
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushFromController(activeController, forceUpdate = true, overrideState = state)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushFromController(activeController, forceUpdate = true, overrideMetadata = metadata)
        }

        override fun onAudioInfoChanged(info: MediaController.PlaybackInfo) {
            pushFromController(activeController, forceUpdate = true)
        }

        override fun onExtrasChanged(extras: Bundle?) {
            pushFromController(activeController, forceUpdate = true)
        }

        override fun onQueueChanged(queue: MutableList<MediaSession.QueueItem>?) {
            pushFromController(activeController, forceUpdate = true)
        }

        override fun onSessionDestroyed() {
            poll()
        }
    }

    fun start() {
        if (!isAudioCallbackRegistered) {
            runCatching {
                audioManager?.registerAudioDeviceCallback(audioDeviceCallback, mainHandler)
                isAudioCallbackRegistered = true
            }
        }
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
        clearPendingSyncRunnables()
        if (isAudioCallbackRegistered) {
            runCatching {
                audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback)
            }
            isAudioCallbackRegistered = false
        }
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

    private fun clearPendingSyncRunnables() {
        for (r in pendingSyncRunnables) {
            mainHandler.removeCallbacks(r)
        }
        pendingSyncRunnables.clear()
    }

    fun refreshNow() {
        val controller = activeController
        if (controller == null) {
            poll()
        } else {
            pushFromController(controller, forceUpdate = true)
        }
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

    private fun pushFromController(
        controller: MediaController?,
        forceUpdate: Boolean,
        overrideState: PlaybackState? = null,
        overrideMetadata: MediaMetadata? = null,
    ) {
        if (controller == null) {
            IslandBus.setMedia(null)
            return
        }
        val metadata = overrideMetadata ?: controller.metadata
        val state = overrideState ?: controller.playbackState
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

        val customActions = state?.customActions.orEmpty().mapNotNull { ca ->
            val actionId = ca.action.orEmpty()
            if (actionId.isBlank()) return@mapNotNull null
            val label = ca.name?.toString()?.trim().orEmpty()
            val iconMeta = loadCustomActionIcon(pkg, ca.icon)
            val extrasActive = extractCustomActionActiveExtra(ca.extras)
            MediaCustomActionItem(
                action = actionId,
                name = label,
                icon = iconMeta.bitmap,
                kind = AudioOutputResolver.classifyMediaActionKind(actionId, label, iconMeta.resName),
                isActive = AudioOutputResolver.inferActionActiveState(
                    actionId = actionId,
                    label = label,
                    iconResName = iconMeta.resName,
                    extrasActive = extrasActive,
                    iconIsColorized = iconMeta.isColorized,
                ),
                rawAction = ca,
                iconResId = ca.icon,
                iconIsColorized = iconMeta.isColorized,
            )
        }

        val supportsRating = ((state?.actions ?: 0L) and PlaybackState.ACTION_SET_RATING) != 0L
        val rating = metadata?.getRating(MediaMetadata.METADATA_KEY_USER_RATING)
            ?: metadata?.getRating(MediaMetadata.METADATA_KEY_RATING)
        val isLiked = rating != null && rating.isRated && (
            rating.hasHeart() ||
                rating.isThumbUp() ||
                (rating.ratingStyle in listOf(
                    Rating.RATING_3_STARS,
                    Rating.RATING_4_STARS,
                    Rating.RATING_5_STARS,
                ) && rating.starRating > 0f)
            )

        val isRemote = controller.playbackInfo?.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE
        val output = AudioOutputResolver.detect(context, isRemotePlayback = isRemote)

        val actionsSignature = customActions.joinToString(";") {
            "${it.action}|${it.name}|${it.kind}|${it.isActive}|${it.iconResId}|${it.iconIsColorized}"
        }
        val previous = IslandBus.media.value
        val previousActionsSig = previous?.customActions?.joinToString(";") {
            "${it.action}|${it.name}|${it.kind}|${it.isActive}|${it.iconResId}|${it.iconIsColorized}"
        }.orEmpty()
        val trackKey = "$pkg|$title|$artist"

        // 收合時進度看不到：非強制更新且僅進度變動時略過，但若裝置/喜歡/動作變更仍立即更新
        if (!forceUpdate && previous != null && !IslandBus.expanded.value &&
            previous.packageName == pkg &&
            previous.title == title &&
            previous.artist == artist &&
            previous.isPlaying == isPlaying &&
            previous.durationMs == durationMs &&
            previous.isLiked == isLiked &&
            previous.supportsRating == supportsRating &&
            previous.outputDeviceName == output.name &&
            previous.outputDeviceType == output.type &&
            previousActionsSig == actionsSignature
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
                customActions = customActions,
                supportsRating = supportsRating,
                isLiked = isLiked,
                outputDeviceName = output.name,
                outputDeviceType = output.type,
                lastUpdatedElapsedMs = android.os.SystemClock.elapsedRealtime(),
            )
        )
    }

    private fun extractCustomActionActiveExtra(extras: Bundle?): Boolean? {
        if (extras == null || extras.isEmpty) return null
        val keys = listOf(
            "is_active", "active", "enabled", "is_enabled",
            "selected", "is_selected", "checked", "is_checked",
            "is_shuffled", "shuffle_enabled", "smart_shuffle",
        )
        for (k in keys) {
            if (extras.containsKey(k)) {
                val value = runCatching { @Suppress("DEPRECATION") extras.get(k) }.getOrNull()
                if (value is Boolean) return value
            }
        }
        return null
    }

    private fun loadCustomActionIcon(pkg: String, resId: Int): CustomActionIconMeta {
        if (pkg.isBlank() || resId == 0) {
            return CustomActionIconMeta(bitmap = null, resName = "", isColorized = false)
        }
        val key = "$pkg:$resId"
        customActionIconCache[key]?.let { cached ->
            if (cached.bitmap == null || !cached.bitmap.isRecycled) {
                return cached
            }
        }
        val meta = runCatching {
            val pkgCtx = context.createPackageContext(pkg, Context.CONTEXT_IGNORE_SECURITY)
            val resName = runCatching { pkgCtx.resources.getResourceEntryName(resId) }.getOrDefault("")
            val drawable = runCatching { pkgCtx.resources.getDrawable(resId, pkgCtx.theme) }
                .getOrElse { pkgCtx.resources.getDrawable(resId, null) }
            val bmp = BitmapUtils.drawableToBitmap(drawable, 64)
            CustomActionIconMeta(
                bitmap = bmp,
                resName = resName,
                isColorized = BitmapUtils.isColorizedBitmap(bmp),
            )
        }.getOrDefault(CustomActionIconMeta(bitmap = null, resName = "", isColorized = false))
        if (customActionIconCache.size >= 48) {
            customActionIconCache.clear()
        }
        customActionIconCache[key] = meta
        return meta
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

    fun sendCustomAction(item: MediaCustomActionItem) {
        val controller = activeController ?: return
        val freshActions = controller.playbackState?.customActions.orEmpty()
        val target = freshActions.firstOrNull { it.action == item.action }
            ?: if (item.kind != MediaCustomActionKind.OTHER) {
                freshActions.firstOrNull { ca ->
                    val id = ca.action.orEmpty()
                    val label = ca.name?.toString()?.trim().orEmpty()
                    AudioOutputResolver.classifyMediaActionKind(id, label) == item.kind
                }
            } else {
                null
            }
            ?: item.rawAction

        runCatching {
            if (target != null) {
                controller.transportControls.sendCustomAction(target, target.extras)
            } else {
                controller.transportControls.sendCustomAction(item.action, null)
            }
        }
        clearPendingSyncRunnables()
        listOf(120L, 350L, 750L).forEach { delayMs ->
            val r = Runnable {
                pushFromController(activeController, forceUpdate = true)
            }
            pendingSyncRunnables += r
            mainHandler.postDelayed(r, delayMs)
        }
    }

    fun toggleFavorite() {
        val controller = activeController ?: return
        val metadata = controller.metadata
        val existing = metadata?.getRating(MediaMetadata.METADATA_KEY_USER_RATING)
            ?: metadata?.getRating(MediaMetadata.METADATA_KEY_RATING)
        val currentlyLiked = existing != null && existing.isRated && (
            existing.hasHeart() ||
                existing.isThumbUp() ||
                (existing.ratingStyle in listOf(
                    Rating.RATING_3_STARS,
                    Rating.RATING_4_STARS,
                    Rating.RATING_5_STARS,
                ) && existing.starRating > 0f)
            )
        val targetLiked = !currentlyLiked
        val newRating: Rating = when (controller.ratingType) {
            Rating.RATING_THUMB_UP_DOWN -> Rating.newThumbRating(targetLiked)
            Rating.RATING_3_STARS -> Rating.newStarRating(Rating.RATING_3_STARS, if (targetLiked) 3f else 0f)
            Rating.RATING_4_STARS -> Rating.newStarRating(Rating.RATING_4_STARS, if (targetLiked) 4f else 0f)
            Rating.RATING_5_STARS -> Rating.newStarRating(Rating.RATING_5_STARS, if (targetLiked) 5f else 0f)
            else -> Rating.newHeartRating(targetLiked)
        }
        runCatching { controller.transportControls.setRating(newRating) }
        mainHandler.postDelayed({ pushFromController(activeController, forceUpdate = true) }, 140)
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
