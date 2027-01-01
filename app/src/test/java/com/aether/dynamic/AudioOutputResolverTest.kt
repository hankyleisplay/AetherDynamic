package com.aether.dynamic

import android.media.AudioDeviceInfo
import com.aether.dynamic.island.AudioDeviceCandidate
import com.aether.dynamic.island.AudioOutputResolver
import com.aether.dynamic.island.AudioOutputType
import com.aether.dynamic.island.MediaCustomActionItem
import com.aether.dynamic.island.MediaCustomActionKind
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
            MediaCustomActionKind.FAVORITE,
            AudioOutputResolver.classifyMediaActionKind("THUMBS_UP", "Like song"),
        )
        assertEquals(
            MediaCustomActionKind.FAVORITE,
            AudioOutputResolver.classifyMediaActionKind("fav_toggle", "加入最愛"),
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
