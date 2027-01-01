package com.aether.dynamic.island

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/** JVM-testable representation of an Android audio output device candidate. */
data class AudioDeviceCandidate(
    val deviceType: Int,
    val productName: String,
)

/** Resolved active audio output device displayed inside the music player card. */
data class AudioOutputInfo(
    val name: String,
    val type: AudioOutputType,
)

/** Flanking slots around Prev / Play-Pause / Next matching One UI 9 media deck layout. */
data class FlankingMediaActions(
    val left: MediaCustomActionItem?,
    val right: MediaCustomActionItem?,
    val useRatingForRight: Boolean,
    val extra: List<MediaCustomActionItem>,
)

/**
 * Resolves the active audio output device and classifies MediaSession custom actions
 * (Shuffle, Favorite/Like, Repeat) for the One UI 9-style expanded music player.
 */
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
        "bookmark", "save", "喜歡", "最愛", "收藏", "愛心", "紅心", "讚",
    )

    private val REPEAT_KEYWORDS = listOf("repeat", "loop", "循環", "重複", "重播")

    private val ACTIVE_HINTS = listOf(
        "shuffle_on", "shuffle_active", "shuffle_enabled",
        "unheart", "unlike", "unfavorite", "remove_from_fav", "remove_favorite",
        "remove_from_collection", "remove_like", "favorited", "liked", "loved",
        "repeat_one", "repeat_all", "repeat_on", "repeat_active", "repeat_enabled",
        "已加入", "已收藏", "已喜歡", "取消最愛", "取消喜歡", "取消收藏", "已開啟", "開啟中",
    )

    private val INACTIVE_HINTS = listOf(
        "shuffle_off", "repeat_off", "not_liked", "not_favorited", "add_to_fav", "add_favorite",
        "未開啟", "關閉",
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

    /** Classifies a MediaSession custom action ID and label into a semantic icon category. */
    fun classifyMediaActionKind(actionId: String, label: String): MediaCustomActionKind {
        val combined = "$actionId $label".lowercase()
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

    /** Heuristically infers whether a toggleable custom action is currently active/enabled. */
    fun inferActionActiveState(actionId: String, label: String): Boolean {
        val combined = "$actionId $label".lowercase()
        if (INACTIVE_HINTS.any { combined.contains(it) }) return false
        return ACTIVE_HINTS.any { combined.contains(it) }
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
