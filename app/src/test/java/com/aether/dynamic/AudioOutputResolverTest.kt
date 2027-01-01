package com.aether.dynamic

import android.media.AudioDeviceInfo
import com.aether.dynamic.island.AudioDeviceCandidate
import com.aether.dynamic.island.AudioOutputResolver
import com.aether.dynamic.island.AudioOutputType
import com.aether.dynamic.island.MediaCustomActionItem
import com.aether.dynamic.island.MediaCustomActionKind
import com.aether.dynamic.util.BitmapUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioOutputResolverTest {

    @Test
    fun prioritizesBluetoothOverUsbWiredCastAndPhone() {
        val bt = AudioOutputResolver.resolveOutputFromCandidates(
            listOf(
                AudioDeviceCandidate(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Speaker"),
                AudioDeviceCandidate(AudioDeviceInfo.TYPE_WIRED_HEADSET, "Wired"),
                AudioDeviceCandidate(AudioDeviceInfo.TYPE_USB_HEADSET, "USB DAC"),
                AudioDeviceCandidate(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, "  Galaxy Buds3 Pro  "),
            )
        )
        assertEquals(AudioOutputType.BLUETOOTH, bt.type)
        assertEquals("Galaxy Buds3 Pro", bt.name)

        val usb = AudioOutputResolver.resolveOutputFromCandidates(
            listOf(
                AudioDeviceCandidate(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, "Wired"),
                AudioDeviceCandidate(AudioDeviceInfo.TYPE_USB_DEVICE, "FiiO KA11"),
            )
        )
        assertEquals(AudioOutputType.USB, usb.type)
        assertEquals("FiiO KA11", usb.name)

        val wired = AudioOutputResolver.resolveOutputFromCandidates(
            listOf(AudioDeviceCandidate(AudioDeviceInfo.TYPE_WIRED_HEADSET, ""))
        )
        assertEquals(AudioOutputType.WIRED, wired.type)

        val cast = AudioOutputResolver.resolveOutputFromCandidates(
            listOf(AudioDeviceCandidate(AudioDeviceInfo.TYPE_HDMI, "Living Room TV"))
        )
        assertEquals(AudioOutputType.SPEAKER_CAST, cast.type)
        assertEquals("Living Room TV", cast.name)

        val phone = AudioOutputResolver.resolveOutputFromCandidates(
            listOf(AudioDeviceCandidate(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Speaker"))
        )
        assertEquals(AudioOutputType.PHONE, phone.type)
        assertEquals("", phone.name)
    }

    @Test
    fun classifiesBilingualMediaCustomActionsAndExcludesDislike() {
        assertEquals(
            MediaCustomActionKind.SHUFFLE,
            AudioOutputResolver.classifyMediaActionKind("com.spotify.SHUFFLE", "Toggle shuffle"),
        )
        assertEquals(
            MediaCustomActionKind.SHUFFLE,
            AudioOutputResolver.classifyMediaActionKind("action_1", "隨機播放"),
        )
        assertEquals(
            MediaCustomActionKind.SHUFFLE,
            AudioOutputResolver.classifyMediaActionKind("custom_slot_1", "", iconResName = "ic_shuffle_on"),
        )
        assertEquals(
            MediaCustomActionKind.FAVORITE,
            AudioOutputResolver.classifyMediaActionKind("THUMBS_UP", "Like song"),
        )
        assertEquals(
            MediaCustomActionKind.FAVORITE,
            AudioOutputResolver.classifyMediaActionKind("fav_toggle", "加入最愛"),
        )
        assertEquals(
            MediaCustomActionKind.FAVORITE,
            AudioOutputResolver.classifyMediaActionKind("ADD_TO_COLLECTION", "儲存至「已按讚的歌曲」"),
        )
        assertEquals(
            MediaCustomActionKind.OTHER,
            AudioOutputResolver.classifyMediaActionKind("THUMBS_DOWN", "Dislike"),
        )
        assertEquals(
            MediaCustomActionKind.OTHER,
            AudioOutputResolver.classifyMediaActionKind("down", "不喜歡"),
        )
        assertEquals(
            MediaCustomActionKind.REPEAT,
            AudioOutputResolver.classifyMediaActionKind("REPEAT_MODE", "重複播放"),
        )
    }

    @Test
    fun infersActiveStatesProperly() {
        assertTrue(AudioOutputResolver.inferActionActiveState("SHUFFLE_ON", "Shuffle"))
        assertFalse(AudioOutputResolver.inferActionActiveState("SHUFFLE_OFF", "Shuffle"))
        assertTrue(AudioOutputResolver.inferActionActiveState("REMOVE_FROM_FAV", "取消最愛"))
        assertFalse(AudioOutputResolver.inferActionActiveState("ADD_TO_FAV", "Like"))
        assertTrue(AudioOutputResolver.inferActionActiveState("REPEAT_ONE", "Repeat"))
    }

    @Test
    fun infersSpotifyImperativeActionsSmartShuffleAndPrecedence() {
        // Imperative labels describe the NEXT action, so TURN_OFF means currently ON.
        assertFalse(AudioOutputResolver.inferActionActiveState("TURN_SHUFFLE_ON", "開啟隨機播放"))
        assertTrue(AudioOutputResolver.inferActionActiveState("TURN_SHUFFLE_OFF", "關閉隨機播放"))
        assertTrue(AudioOutputResolver.inferActionActiveState("TURN_SMART_SHUFFLE_ON", "開啟智慧隨機播放"))
        assertTrue(AudioOutputResolver.inferActionActiveState("TURN_SHUFFLE_OFF", "關閉智慧隨機播放"))
        assertFalse(AudioOutputResolver.inferActionActiveState("ADD_TO_COLLECTION", "儲存至「已按讚的歌曲」"))
        assertTrue(AudioOutputResolver.inferActionActiveState("REMOVE_FROM_COLLECTION", "從「已按讚的歌曲」移除"))

        // Icon resource name overrides ambiguous action ID/label.
        assertTrue(AudioOutputResolver.inferActionActiveState("TOGGLE_SHUFFLE", "隨機播放", iconResName = "ic_shuffle_on"))
        assertFalse(AudioOutputResolver.inferActionActiveState("TOGGLE_SHUFFLE", "隨機播放", iconResName = "ic_shuffle_off"))
        assertTrue(AudioOutputResolver.inferActionActiveState("TOGGLE_SHUFFLE", "隨機播放", iconResName = "ic_smart_shuffle"))

        // Colorized icon fallback catches Spotify active green highlight when text/name is generic.
        assertTrue(AudioOutputResolver.inferActionActiveState("TOGGLE_SHUFFLE", "Shuffle", iconIsColorized = true))
        assertFalse(AudioOutputResolver.inferActionActiveState("TOGGLE_SHUFFLE", "Shuffle", iconIsColorized = false))

        // Explicit extras boolean wins over everything else.
        assertTrue(
            AudioOutputResolver.inferActionActiveState(
                actionId = "TURN_SHUFFLE_ON",
                label = "Turn on shuffle",
                iconResName = "ic_shuffle_off",
                extrasActive = true,
            )
        )
        assertFalse(
            AudioOutputResolver.inferActionActiveState(
                actionId = "TURN_SHUFFLE_OFF",
                label = "Turn off shuffle",
                iconResName = "ic_shuffle_on",
                extrasActive = false,
            )
        )
    }

    @Test
    fun detectsColorizedVsMonochromeActionIcons() {
        val white = IntArray(100) { 0xFFFFFFFF.toInt() }
        val black = IntArray(100) { 0xFF000000.toInt() }
        val gray = IntArray(100) { 0xFF888888.toInt() }
        assertFalse(BitmapUtils.isColorizedIcon(white))
        assertFalse(BitmapUtils.isColorizedIcon(black))
        assertFalse(BitmapUtils.isColorizedIcon(gray))

        val mostlyTransparentWithGreen = IntArray(100) { idx ->
            if (idx < 80) 0x00000000
            else if (idx < 98) 0xFFCCCCCC.toInt()
            else 0xFF1ED760.toInt() // 2/20 visible = 10% colorful
        }
        assertTrue(BitmapUtils.isColorizedIcon(mostlyTransparentWithGreen))
    }

    @Test
    fun selectsShuffleLeftFavoriteRightAndRepeatExtraOrRatingFallback() {
        val shuffle = MediaCustomActionItem("shuf", "Shuffle", kind = MediaCustomActionKind.SHUFFLE, isActive = true)
        val fav = MediaCustomActionItem("fav", "Favorite", kind = MediaCustomActionKind.FAVORITE, isActive = true)
        val repeat = MediaCustomActionItem("rep", "Repeat", kind = MediaCustomActionKind.REPEAT)
        val dislike = MediaCustomActionItem("thumbs_down", "Dislike", kind = MediaCustomActionKind.OTHER)

        val full = AudioOutputResolver.selectFlankingActions(
            customActions = listOf(dislike, repeat, fav, shuffle),
            supportsRating = true,
        )
        assertEquals(shuffle, full.left)
        assertEquals(fav, full.right)
        assertFalse(full.useRatingForRight)
        assertEquals(listOf(repeat), full.extra)

        val ratingFallback = AudioOutputResolver.selectFlankingActions(
            customActions = listOf(shuffle),
            supportsRating = true,
        )
        assertEquals(shuffle, ratingFallback.left)
        assertNull(ratingFallback.right)
        assertTrue(ratingFallback.useRatingForRight)
        assertTrue(ratingFallback.extra.isEmpty())
    }
}
