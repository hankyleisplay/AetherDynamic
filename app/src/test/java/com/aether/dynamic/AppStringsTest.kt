package com.aether.dynamic

import com.aether.dynamic.island.AppLanguage
import com.aether.dynamic.ui.Strings
import com.aether.dynamic.ui.isEnglishActive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppStringsTest {

    @Test
    fun resolvesEnglishPreferenceAndSystemLocale() {
        assertTrue(isEnglishActive(AppLanguage.EN, Locale.TAIWAN))
        assertFalse(isEnglishActive(AppLanguage.ZH_TW, Locale.US))
        assertTrue(isEnglishActive(AppLanguage.SYSTEM, Locale.US))
        assertFalse(isEnglishActive(AppLanguage.SYSTEM, Locale.TAIWAN))
        assertFalse(isEnglishActive(AppLanguage.SYSTEM, Locale.TRADITIONAL_CHINESE))
    }

    @Test
    fun englishAndChinesePacksProvideDistinctNonBlankLabels() {
        val en = Strings.of(AppLanguage.EN)
        val zh = Strings.of(AppLanguage.ZH_TW)

        assertEquals("Start Dynamic Island", en.startButton)
        assertEquals("啟動動態島", zh.startButton)
        assertEquals("Active", en.statusRunning)
        assertEquals("運作中", zh.statusRunning)
        assertEquals("Stop", en.stopButton)
        assertEquals("停止", zh.stopButton)
        assertEquals("Standby", en.statusStandby)
        assertEquals("待命", zh.statusStandby)
        assertNotEquals(en.sceneStopwatch, zh.sceneStopwatch)
        assertTrue(en.tabHome.isNotBlank())
        assertTrue(zh.tabHome.isNotBlank())
        assertNotEquals(en.audioOutputPhone, zh.audioOutputPhone)
        assertNotEquals(en.audioOutputUsb, zh.audioOutputUsb)
        assertNotEquals(en.audioOutputWired, zh.audioOutputWired)
        assertNotEquals(en.audioOutputCast, zh.audioOutputCast)
        assertNotEquals(en.cdShuffle, zh.cdShuffle)
        assertNotEquals(en.cdFavorite, zh.cdFavorite)
        assertNotEquals(en.cdRepeat, zh.cdRepeat)
        assertNotEquals(en.cdAudioOutput, zh.cdAudioOutput)
    }
}
