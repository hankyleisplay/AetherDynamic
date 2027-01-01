package com.aether.dynamic.island

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.compose.runtime.Immutable

/** JVM-testable representation of an Android audio output device candidate. */
data class AudioDeviceCandidate(
    val deviceType: Int,
    val productName: String,
)

/** Resolved active audio output device displayed inside the music player card. */
@Immutable
data class AudioOutputInfo(
    val name: String,
    val type: AudioOutputType,
)

/** Flanking slots around Prev / Play-Pause / Next in the expanded media deck layout. */
data class FlankingMediaActions(
    val left: MediaCustomActionItem?,
    val right: MediaCustomActionItem?,
    val useRatingForRight: Boolean,
    val extra: List<MediaCustomActionItem>,
)

/**
 * Resolves the active audio output device and classifies MediaSession custom actions
 * (Shuffle, Favorite/Like, Repeat) for the expanded music player.
 */
@SuppressLint("InlinedApi")
object AudioOutputResolver {

    // Numeric constants mirror android.media.AudioDeviceInfo so unit tests run on the JVM.
    private val BLUETOOTH_TYPES = setOf(
        AudioDeviceInfo.TYPE_BLE_HEADSET,   // 26
        AudioDeviceInfo.TYPE_BLE_SPEAKER,   // 27
        AudioDeviceInfo.TYPE_BLE_BROADCAST, // 30
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,// 8
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO, // 7
        AudioDeviceInfo.TYPE_HEARING_AID,   // 23
    )

    private val USB_TYPES = setOf(
        AudioDeviceInfo.TYPE_USB_HEADSET,   // 22
        AudioDeviceInfo.TYPE_USB_DEVICE,    // 11
        AudioDeviceInfo.TYPE_USB_ACCESSORY, // 12
    )

    private val WIRED_TYPES = setOf(
        AudioDeviceInfo.TYPE_WIRED_HEADSET,   // 3
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,// 4
        AudioDeviceInfo.TYPE_LINE_ANALOG,     // 5
        AudioDeviceInfo.TYPE_LINE_DIGITAL,    // 6
    )

    private val CAST_TYPES = setOf(
        AudioDeviceInfo.TYPE_REMOTE_SUBMIX, // 25
        AudioDeviceInfo.TYPE_HDMI,          // 9
        AudioDeviceInfo.TYPE_HDMI_ARC,      // 10
        AudioDeviceInfo.TYPE_HDMI_EARC,     // 29
    )

    private val SHUFFLE_KEYWORDS = listOf("shuffle", "random", "隨機", "亂序", "乱序")

    private val DISLIKE_EXCLUSIONS = listOf(
        "dislike", "thumbs_down", "thumb_down", "thumbsdown", "unlikedislike", "不喜歡", "踩",
    )

    private val FAVORITE_KEYWORDS = listOf(
        "like", "heart", "fav", "love", "thumb_up", "thumbs_up", "thumbsup",
        "bookmark", "save", "collection", "library", "liked",
        "喜歡", "最愛", "收藏", "愛心", "紅心", "讚", "已按讚",
    )

    private val REPEAT_KEYWORDS = listOf("repeat", "loop", "循環", "重複", "重播")

    private val ICON_INACTIVE_HINTS = listOf(
        "_off", "_disabled", "_inactive", "_default", "_outline", "_empty", "_border",
        "add_to_", "plus_circle", "not_saved", "unselected", "unchecked",
    )

    private val ICON_ACTIVE_HINTS = listOf(
        "smart_shuffle", "shuffle_smart", "shuffle_enhance", "context_enhance",
        "shuffle_on", "shuffle_active", "shuffle_enabled",
        "repeat_one", "repeat_all", "repeat_track", "repeat_on", "repeat_active", "repeat_enabled",
        "heart_filled", "heart_active", "heart_on", "favorite_filled",
        "thumb_up_filled", "thumbs_up_filled", "added_to_", "in_collection",
        "check_circle", "_checked", "_selected", "_filled", "_active", "positive_active",
    )

    private val IMPERATIVE_SMART_SHUFFLE_ON = listOf(
        "turn_smart_shuffle_on", "enable_smart_shuffle", "turn on smart shuffle",
        "開啟智慧隨機", "切換至智慧隨機",
    )

    private val IMPERATIVE_TURN_OFF_HINTS = listOf(
        "turn_shuffle_off", "turn off shuffle", "disable_shuffle", "disable shuffle",
        "deactivate_shuffle", "stop_shuffle", "cancel_shuffle",
        "turn_smart_shuffle_off", "turn off smart shuffle", "disable_smart_shuffle",
        "turn_repeat_off", "turn off repeat", "disable_repeat", "disable repeat",
        "關閉隨機", "停用隨機", "取消隨機", "關閉智慧隨機", "停用智慧隨機",
        "關閉重複", "關閉循環", "取消重複", "關閉單曲循環",
        "unheart", "unlike", "unfavorite", "remove_from_fav", "remove_favorite",
        "remove_from_collection", "remove_from_library", "remove_from_liked", "remove_like",
        "已加入", "已收藏", "已喜歡", "取消最愛", "取消喜歡", "取消收藏",
        "從已按讚", "從「已按讚",
    )

    private val IMPERATIVE_TURN_ON_HINTS = listOf(
        "turn_shuffle_on", "turn on shuffle", "enable_shuffle", "enable shuffle",
        "開啟隨機", "啟用隨機",
        "turn_repeat_on", "turn on repeat", "enable_repeat", "enable repeat",
        "開啟重複", "開啟循環",
        "add_to_fav", "add_favorite", "add_to_collection", "add_to_library", "add_to_liked",
        "加入最愛", "加入收藏", "加入喜歡", "加入已按讚", "儲存至「已按讚",
    )

    private val STATE_ACTIVE_HINTS = listOf(
        "smart_shuffle", "智慧隨機",
        "shuffle_on", "shuffle_active", "shuffle_enabled",
        "repeat_one", "repeat_all", "repeat_on", "repeat_active", "repeat_enabled",
        "favorited", "liked", "loved", "已開啟", "開啟中",
    )

    private val STATE_INACTIVE_HINTS = listOf(
        "shuffle_off", "repeat_off", "not_liked", "not_favorited", "未開啟", "已關閉",
    )

    /** Pure JVM-testable priority selection over output device candidates. */
    fun resolveOutputFromCandidates(candidates: List<AudioDeviceCandidate>): AudioOutputInfo {
        fun cleanName(raw: String): String = raw.trim()
        candidates.firstOrNull { it.deviceType in BLUETOOTH_TYPES }?.let {
            return AudioOutputInfo(name = cleanName(it.productName), type = AudioOutputType.BLUETOOTH)
        }
        candidates.firstOrNull { it.deviceType in USB_TYPES }?.let {
            return AudioOutputInfo(name = cleanName(it.productName), type = AudioOutputType.USB)
        }
        candidates.firstOrNull { it.deviceType in WIRED_TYPES }?.let {
            return AudioOutputInfo(name = cleanName(it.productName), type = AudioOutputType.WIRED)
        }
        candidates.firstOrNull { it.deviceType in CAST_TYPES }?.let {
            return AudioOutputInfo(name = cleanName(it.productName), type = AudioOutputType.SPEAKER_CAST)
        }
        return AudioOutputInfo(name = "", type = AudioOutputType.PHONE)
    }

    /** Detects the currently routed media output device from Android AudioManager. */
    fun detect(context: Context, isRemotePlayback: Boolean = false): AudioOutputInfo {
        if (isRemotePlayback) {
            return AudioOutputInfo(name = "", type = AudioOutputType.SPEAKER_CAST)
        }
        return runCatching {
            val am = context.getSystemService(AudioManager::class.java)
                ?: return@runCatching AudioOutputInfo(name = "", type = AudioOutputType.PHONE)
            val devices: List<AudioDeviceInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                runCatching { am.getAudioDevicesForAttributes(attrs) }
                    .getOrElse { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() }
            } else {
                am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
            }
            val candidates = devices.map { info ->
                AudioDeviceCandidate(
                    deviceType = info.type,
                    productName = info.productName?.toString().orEmpty(),
                )
            }
            resolveOutputFromCandidates(candidates)
        }.getOrDefault(AudioOutputInfo(name = "", type = AudioOutputType.PHONE))
    }

    /** Classifies a MediaSession custom action ID, label, and icon resource name into a semantic category. */
    fun classifyMediaActionKind(
        actionId: String,
        label: String,
        iconResName: String = "",
    ): MediaCustomActionKind {
        val combined = "$actionId $label $iconResName".lowercase()
        if (SHUFFLE_KEYWORDS.any { combined.contains(it) }) {
            return MediaCustomActionKind.SHUFFLE
        }
        if (DISLIKE_EXCLUSIONS.none { combined.contains(it) } &&
            FAVORITE_KEYWORDS.any { combined.contains(it) }
        ) {
            return MediaCustomActionKind.FAVORITE
        }
        if (REPEAT_KEYWORDS.any { combined.contains(it) }) {
            return MediaCustomActionKind.REPEAT
        }
        return MediaCustomActionKind.OTHER
    }

    /**
     * Infers whether a toggleable custom action is currently active/enabled using strict precedence:
     * explicit extras boolean -> icon resource name -> imperative turn-off/on commands ->
     * state-descriptive keywords -> chromatic icon fallback.
     */
    fun inferActionActiveState(
        actionId: String,
        label: String,
        iconResName: String = "",
        extrasActive: Boolean? = null,
        iconIsColorized: Boolean = false,
    ): Boolean {
        if (extrasActive != null) return extrasActive

        val iconLower = iconResName.lowercase()
        if (iconLower.isNotBlank()) {
            if (ICON_INACTIVE_HINTS.any { iconLower.contains(it) }) return false
            if (ICON_ACTIVE_HINTS.any { iconLower.contains(it) }) return true
        }

        val combined = "$actionId $label".lowercase()
        // 3-state shuffle cycle: next action "turn smart shuffle on" means plain shuffle is currently active.
        if (IMPERATIVE_SMART_SHUFFLE_ON.any { combined.contains(it) }) return true
        if (IMPERATIVE_TURN_OFF_HINTS.any { combined.contains(it) }) return true
        if (IMPERATIVE_TURN_ON_HINTS.any { combined.contains(it) }) return false

        if (STATE_INACTIVE_HINTS.any { combined.contains(it) }) return false
        if (STATE_ACTIVE_HINTS.any { combined.contains(it) }) return true

        if (iconIsColorized) return true
        return false
    }

    /** Selects left/right flanking actions around the Prev / Play-Pause / Next trio. */
    fun selectFlankingActions(
        customActions: List<MediaCustomActionItem>,
        supportsRating: Boolean,
    ): FlankingMediaActions {
        val filtered = customActions.filter {
            val combined = "${it.action} ${it.name}".lowercase()
            DISLIKE_EXCLUSIONS.none { bad -> combined.contains(bad) }
        }
        val rightCustom = filtered.firstOrNull { it.kind == MediaCustomActionKind.FAVORITE }
        val useRatingForRight = rightCustom == null && supportsRating

        val leftCandidate = filtered.firstOrNull {
            it !== rightCustom && it.kind == MediaCustomActionKind.SHUFFLE
        } ?: filtered.firstOrNull {
            it !== rightCustom && it.kind == MediaCustomActionKind.REPEAT
        } ?: filtered.firstOrNull { it !== rightCustom }

        val finalRight = rightCustom ?: if (!useRatingForRight) {
            filtered.firstOrNull {
                it !== leftCandidate && it.kind == MediaCustomActionKind.REPEAT
            } ?: filtered.firstOrNull { it !== leftCandidate }
        } else {
            null
        }

        val extras = filtered.filter { it !== leftCandidate && it !== finalRight }.take(2)
        return FlankingMediaActions(
            left = leftCandidate,
            right = finalRight,
            useRatingForRight = useRatingForRight,
            extra = extras,
        )
    }
}
